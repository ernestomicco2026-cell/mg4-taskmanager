#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Prepara la Release di GitHub da releases/latest.json (1.5.3, come le altre app MG4).

La usa .github/workflows/release-automatica.yml; si può lanciare anche a mano per provarla senza creare niente.

Uso:
  python3 tools/release-automatica.py [--versione X.Y.Z] [--cartella DIR] [--radice REPO] [--github-output]

Cosa fa:
1. legge releases/latest.json (edizione di sistema in cima, edizione normale nel campo "normale");
2. controlla che i due APK ci siano e che dimensione e sha256 siano quelli di latest.json;
3. li copia in DIR con i nomi che MG4 Store e l'aggiornamento dell'app cercano già:
   MG4-TaskManager-system.apk e MG4-TaskManager.apk;
4. scrive DIR/note.md: RELEASE_NOTES.md (una sezione per lingua, l'app mostra quella giusta) se si pubblica
   l'ultima versione, altrimenti un rimando al changelog;
5. stampa tag, file e se è l'ultima versione (con --github-output li scrive anche in $GITHUB_OUTPUT).
Non crea Release e non chiama GitHub: lo fa il workflow dopo, solo se la Release non esiste già.
"""
import argparse
import hashlib
import json
import os
import shutil
import sys

NOMI = {"system": "MG4-TaskManager-system.apk", "normale": "MG4-TaskManager.apk"}


def sha256(p):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for b in iter(lambda: f.read(65536), b""):
            h.update(b)
    return h.hexdigest()


def errore(msg):
    print("::error::" + msg)
    sys.exit(1)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--versione", default="")
    ap.add_argument("--cartella", default="release-da-pubblicare")
    ap.add_argument("--radice", default=os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    ap.add_argument("--github-output", action="store_true")
    a = ap.parse_args()

    root = a.radice
    d = json.load(open(os.path.join(root, "releases", "latest.json"), encoding="utf-8"))
    ultima = d["version"]
    ver = a.versione.strip().lstrip("vV") or ultima
    edizioni = {"system": d, "normale": d.get("normale") or {}}
    if not edizioni["normale"].get("apk"):
        errore("latest.json senza il campo \"normale\" con l'APK dell'edizione normale")

    os.makedirs(a.cartella, exist_ok=True)
    copiati = []
    for ed, info in edizioni.items():
        if ver == ultima:
            apk = os.path.join(root, info["apk"])
            if not os.path.isfile(apk):
                errore("Non trovo %s nel repository" % info["apk"])
            if int(info.get("size", -1)) != os.path.getsize(apk):
                errore("La dimensione di %s non corrisponde a latest.json" % info["apk"])
            if (info.get("sha256") or "").lower() != sha256(apk):
                errore("Lo sha256 di %s non corrisponde a latest.json" % info["apk"])
        else:
            # versione vecchia rilanciata a mano: stesso schema di nome, senza i controlli di latest.json
            apk = os.path.join(root, os.path.dirname(info["apk"]), os.path.basename(info["apk"]).replace(ultima, ver))
            if not os.path.isfile(apk):
                errore("Non trovo %s nel repository" % os.path.relpath(apk, root))
        dest = os.path.join(a.cartella, NOMI[ed])
        shutil.copyfile(apk, dest)
        copiati.append(dest)
        print("%s: %s → %s (%d byte, sha256 %s)" % (ed, os.path.relpath(apk, root), NOMI[ed],
                                                   os.path.getsize(dest), sha256(dest)[:12] + "…"))

    note_src = os.path.join(root, "RELEASE_NOTES.md")
    if ver == ultima and os.path.isfile(note_src):
        corpo = open(note_src, encoding="utf-8").read().strip() + "\n"
    else:
        corpo = "Vedi il changelog nel README (versione %s). / See the changelog in the README (version %s).\n" % (ver, ver)
    corpo += "\nInstallazione / Installation: MG4 Store, oppure / or `adb install -r <file>.apk`\n"
    note = os.path.join(a.cartella, "note.md")
    open(note, "w", encoding="utf-8").write(corpo)

    tag = "v" + ver
    print("tag: %s · ultima: %s · note: %d caratteri" % (tag, "sì" if ver == ultima else "no", len(corpo)))
    if a.github_output:
        with open(os.environ["GITHUB_OUTPUT"], "a") as o:
            o.write("tag=%s\nultima=%s\nnote=%s\nfiles=%s\n" % (tag, "true" if ver == ultima else "false", note,
                                                                 " ".join(copiati)))


if __name__ == "__main__":
    main()
