#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Prova del ponte dei log (1.5.2) SENZA sporcare la cartella vera del Task Manager.

Uso: python3 tools/prova-ponte.py [percorso-di-prova]

- Scrive un file di prova in un percorso separato, di serie PROVA-TASKMANAGER/<data>/<ora>-prova-ponte.txt,
  MAI in TASKMANAGER-<modello>/… (quella è la cartella dei log veri delle auto).
- Rifiuta qualunque percorso che cominci con "TASKMANAGER-".
- Chiave e indirizzo da tools/log-token.txt e tools/log-relay.txt (o MG4_LOG_TOKEN / MG4_LOG_RELAY):
  non li stampa mai.
- Se il ponte risponde «percorso non ammesso», il prefisso di prova non è ancora tra quelli accettati dal Worker:
  va aggiunto da Ernesto. Non cancella niente nel repository dei log.
"""
import base64
import datetime
import json
import os
import sys
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPO = "ernestomicco2026-cell/mg4-launcher-logs"


def secret(env, name):
    v = os.environ.get(env, "").strip()
    if v:
        return v
    p = os.path.join(ROOT, "tools", name)
    return open(p).read().strip() if os.path.exists(p) else ""


def main():
    now = datetime.datetime.now(datetime.timezone.utc)
    path = sys.argv[1] if len(sys.argv) > 1 else "PROVA-TASKMANAGER/%s/%s-prova-ponte.txt" % (
        now.strftime("%Y-%m-%d"), now.strftime("%H-%M-%S"))
    if path.startswith("TASKMANAGER-"):
        sys.exit("NO: le prove non vanno nella cartella vera dei log (TASKMANAGER-…). Usa un percorso di prova.")
    tok, relay = secret("MG4_LOG_TOKEN", "log-token.txt"), secret("MG4_LOG_RELAY", "log-relay.txt")
    if not tok or not relay:
        sys.exit("Mancano chiave o indirizzo del ponte (tools/log-token.txt, tools/log-relay.txt).")
    body = json.dumps({"message": "prova " + path, "content": base64.b64encode(
        b"Prova del ponte dalla chat di sviluppo del Task Manager (nessun dato dell'auto).\n").decode()}).encode()
    req = urllib.request.Request(relay.rstrip("/") + "/repos/" + REPO + "/contents/" + path, data=body, method="PUT",
                                 headers={"Authorization": "Bearer " + tok, "Accept": "application/vnd.github+json",
                                          "User-Agent": "MG4TaskManager-prova",
                                          "Content-Type": "application/json; charset=utf-8"})
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            print("ponte: HTTP %d, scritto %s" % (r.status, path))
    except urllib.error.HTTPError as e:
        reply = e.read()[:200].decode("utf-8", "replace")
        print("ponte: HTTP %d per %s · %s" % (e.code, path, reply))
        sys.exit(1)


if __name__ == "__main__":
    main()
