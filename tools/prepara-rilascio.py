#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Mette gli APK appena compilati in releases/ e scrive releases/latest.json (1.5.3, come le altre app MG4).

Uso (dopo ./build.sh con REQUIRE_LOG_KEY=1, e solo dopo l'ok di Ernesto):
  python3 tools/prepara-rilascio.py

- copia MG4-TaskManager-system.apk e MG4-TaskManager.apk in releases/ con il numero di versione
  (MG4-TaskManager-system-<versione>.apk, MG4-TaskManager-<versione>.apk);
- non sovrascrive mai un APK di una versione che c'è già: gli APK vecchi non si toccano;
- scrive releases/latest.json: version, apk, size, sha256, notes dell'edizione di sistema e, nel campo "normale",
  apk, size, sha256 dell'edizione normale. Le note sono la sezione italiana di RELEASE_NOTES.md, in una riga.
Il push di releases/latest.json fa partire «Release automatica» su GitHub.
"""
import hashlib
import json
import os
import re
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def sha256(p):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for b in iter(lambda: f.read(65536), b""):
            h.update(b)
    return h.hexdigest()


def note_it():
    t = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
    m = re.search(r"<!-- lang:it -->(.*?)(?:<!-- lang:|\Z)", t, re.S)
    righe = [r.strip().lstrip("-").strip() for r in (m.group(1) if m else t).split("\n")]
    righe = [re.sub(r"\*\*", "", r) for r in righe if r and not r.startswith(("#", "---"))]
    return " ".join(r if r.endswith(".") else r + "." for r in righe)


def main():
    ver = open(os.path.join(ROOT, "VERSION")).read().strip()
    rel = os.path.join(ROOT, "releases")
    os.makedirs(rel, exist_ok=True)
    out = {}
    for ed, src, dst in (("system", "MG4-TaskManager-system.apk", "MG4-TaskManager-system-%s.apk" % ver),
                         ("normale", "MG4-TaskManager.apk", "MG4-TaskManager-%s.apk" % ver)):
        s, d = os.path.join(ROOT, src), os.path.join(rel, dst)
        if not os.path.isfile(s):
            sys.exit("Manca %s: compila prima con ./build.sh" % src)
        if os.path.exists(d) and sha256(d) != sha256(s):
            sys.exit("releases/%s c'è già ed è diverso: gli APK pubblicati non si toccano" % dst)
        shutil.copyfile(s, d)
        out[ed] = {"apk": "releases/" + dst, "size": os.path.getsize(d), "sha256": sha256(d)}
        print("%s → releases/%s (%d byte, sha256 %s)" % (src, dst, out[ed]["size"], out[ed]["sha256"]))
    latest = {"version": ver, "apk": out["system"]["apk"], "size": out["system"]["size"],
              "sha256": out["system"]["sha256"], "notes": note_it(), "normale": out["normale"]}
    with open(os.path.join(rel, "latest.json"), "w", encoding="utf-8") as f:
        json.dump(latest, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print("scritto releases/latest.json (versione %s)" % ver)


if __name__ == "__main__":
    main()
