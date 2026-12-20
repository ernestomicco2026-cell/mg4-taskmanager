#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Prova della licenza (1.5.3, regola comune MG4 del 19/12).

Uso: python3 tools/controlla-licenza.py   (dalla cartella del repository)

1. ogni file di codice del progetto (.java, .kt, .py, .sh) ha in cima, dopo l'eventuale riga #!, la riga
   SPDX-License-Identifier: GPL-3.0-or-later e la riga di copyright;
2. il file LICENSE c'è ed è la GNU GPL versione 3;
3. il README cita «GPL-3.0 o successive»;
4. nel codice e nei testi dell'app e del repository non compare il nome e cognome di Ernesto (regola del 20/12:
   al massimo l'account GitHub «ernestomicco2026-cell»). Esclusi CLAUDE.md, che lo nomina come chi decide, e il testo
   originale della GPL (LICENSE).
Esclusi: i file generati e i file di terzi, elencati qui sotto. Esce con errore se trova problemi.
"""
import glob
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPDX = "SPDX-License-Identifier: GPL-3.0-or-later"
COPY = "Copyright © 2026"
# file da non controllare: generati dalla build (S.java da tools/i18n.py) o di terzi (oggi nessuno nel codice)
ESCLUSI = {
    "src/it/mg4/taskmanager/S.java",   # generato da tools/i18n.py
}
ESTENSIONI = (".java", ".kt", ".py", ".sh")

errori = []
controllati = 0
for p in sorted(glob.glob(os.path.join(ROOT, "**", "*"), recursive=True)):
    rel = os.path.relpath(p, ROOT).replace(os.sep, "/")
    if not os.path.isfile(p) or not rel.endswith(ESTENSIONI):
        continue
    if "/build/" in "/" + rel or "/.gradle/" in "/" + rel or rel.startswith(".git/") or rel in ESCLUSI:   # file generati
        continue
    with open(p, encoding="utf-8") as f:
        righe = f.read().split("\n")[:4]
    if righe and righe[0].startswith("#!"):
        righe = righe[1:]
    controllati += 1
    if len(righe) < 2 or SPDX not in righe[0] or COPY not in righe[1]:
        errori.append("%s: manca la riga SPDX o di copyright in cima" % rel)

lic = os.path.join(ROOT, "LICENSE")
if not os.path.isfile(lic):
    errori.append("manca il file LICENSE")
else:
    t = open(lic, encoding="utf-8").read()
    if "GNU GENERAL PUBLIC LICENSE" not in t or "Version 3" not in t:
        errori.append("LICENSE non è la GNU GPL versione 3")
readme = open(os.path.join(ROOT, "README.md"), encoding="utf-8").read()
if "GPL-3.0 o successive" not in readme or "GPL-3.0 or later" not in readme:
    errori.append("README senza «GPL-3.0 o successive» / «GPL-3.0 or later»")

# 4. nome e cognome: mai, in nessun file di codice, testo dell'app o documento del repository
import re
NOME = re.compile(r"ernesto[\s_.\-]*micco(?!2026)", re.I)
NOME_ESCLUSI = {"CLAUDE.md", "LICENSE"}
# indirizzi che non si possono cambiare senza romperli (es. il conto PayPal per le donazioni): solo con l'ok di Ernesto
NOME_PERMESSI = ["paypal.me/ErnestoMicco"]   # deciso da Ernesto il 20/12: il link PayPal resta
nomi = 0
for p in sorted(glob.glob(os.path.join(ROOT, "**", "*"), recursive=True)):
    rel = os.path.relpath(p, ROOT).replace(os.sep, "/")
    if not os.path.isfile(p) or rel in NOME_ESCLUSI or "/build/" in "/" + rel or rel.startswith((".git/", "releases/")):
        continue
    if not rel.endswith((".java", ".kt", ".py", ".sh", ".gradle", ".json", ".md", ".txt", ".yml", ".xml")):
        continue
    nomi += 1
    for n, riga in enumerate(open(p, encoding="utf-8", errors="replace").read().split("\n"), 1):
        for m in NOME.finditer(riga):
            if any(x in riga for x in NOME_PERMESSI):
                continue
            errori.append("%s:%d nome e cognome di Ernesto («%s»): usare ernestomicco2026-cell" % (rel, n, m.group(0)))

print("%d file di codice controllati, %d esclusi · %d file controllati per il nome" % (controllati, len(ESCLUSI), nomi))
for e in errori:
    print("ERRORE:", e)
if errori:
    sys.exit("%d problemi" % len(errori))
print("tutto a posto")
