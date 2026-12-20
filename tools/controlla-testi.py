#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Controlla i testi di MG4 Task Manager (come controlla-testi.py di MG4 Energia).
Uso: python3 tools/controlla-testi.py   (dalla cartella del repository)

1. ogni chiave di tools/i18n.py ha 8 traduzioni non vuote;
2. ogni S.chiave usata nel codice esiste in i18n.py (e segnala le chiavi mai usate);
3. i segnaposti (%1$d, %1$s, %%) sono gli stessi in tutte le lingue;
4. nessun testo per l'utente scritto direttamente nel codice (toast, setText, finestre, elementi della palette) e
   nessun resto del vecchio Lang.tr(...);
5. testi rimasti uguali all'inglese in un'altra lingua (da guardare: possono essere nomi propri o sigle).
Esce con errore se trova problemi dei punti 1-4.
"""
import glob
import importlib.util
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
spec = importlib.util.spec_from_file_location("i18n", os.path.join(ROOT, "tools", "i18n.py"))
i18n = importlib.util.module_from_spec(spec)
spec.loader.exec_module(i18n)
S, LANGS = i18n.S, i18n.LANGS

errors, notes = [], []

# 1. traduzioni complete
for k, v in S.items():
    if len(v) != len(LANGS):
        errors.append("%s: %d traduzioni invece di %d" % (k, len(v), len(LANGS)))
        continue
    for lang, t in zip(LANGS, v):
        if not t or not t.strip():
            errors.append("%s: testo vuoto in %s" % (k, lang))

# 2. chiavi usate nel codice
src = {}
for p in glob.glob(os.path.join(ROOT, "src", "**", "*.java"), recursive=True):
    if p.endswith(os.sep + "S.java"):
        continue
    with open(p, encoding="utf-8") as f:
        src[p] = f.read()
used = set()
for text in src.values():
    code = "\n".join(l for l in text.split("\n") if not l.strip().startswith(("*", "//", "/*")))
    used |= set(re.findall(r"\bS\.([a-z0-9_]+)", code))
with open(os.path.join(ROOT, "build_apk.py"), encoding="utf-8") as f:
    used |= set(re.findall(r'sid\("([a-z0-9_]+)"\)', f.read()))
for k in sorted(used):
    if k not in S:
        errors.append("S.%s usato nel codice ma assente in i18n.py" % k)
unused = sorted(set(S) - used)
if unused:
    notes.append("chiavi mai usate nel codice (%d): %s" % (len(unused), ", ".join(unused)))

# 3. segnaposti uguali in tutte le lingue
ph = re.compile(r"%(?:\d+\$)?[sdf]|%%")
for k, v in S.items():
    if len(v) != len(LANGS):
        continue
    ref = sorted(ph.findall(v[1]))
    for lang, t in zip(LANGS, v):
        if sorted(ph.findall(t)) != ref:
            errors.append("%s: segnaposti diversi in %s (%s invece di %s)" % (k, lang, ph.findall(t), ref))

# 4. testi per l'utente scritti nel codice
ui_call = re.compile(
    r'(?:toast|setText|makeText|setTitle|setMessage|setContentTitle|setContentText|Dlg\.ask|Dlg\.info|'
    r'\bp\.(?:text|line|plain|filled|danger|choice|closeX)|\bx\.toast|new NotificationChannel)'
    r'\s*\((?:[^()"]*,\s*)?"([^"]*[A-Za-zÀ-ÿ][^"]*)"')
allowed = {"Task Manager", "OK", "updates", "keys", "MG4TaskManager"}
for p, text in src.items():
    for n, line in enumerate(text.split("\n"), 1):
        s = line.strip()
        if s.startswith("//") or s.startswith("*") or "Diag." in line or "Log." in line:
            continue
        if "Lang.tr(" in line or re.search(r"\btr\(\"", line):
            errors.append("%s:%d resto del vecchio Lang.tr" % (os.path.relpath(p, ROOT), n))
        for m in ui_call.finditer(line):
            lit = m.group(1).strip()
            if lit in allowed or not lit:
                continue
            errors.append("%s:%d testo scritto nel codice: \"%s\"" % (os.path.relpath(p, ROOT), n, lit))

# 5. uguali all'inglese
same = []
for k, v in S.items():
    if len(v) != len(LANGS):
        continue
    for lang, t in zip(LANGS, v):
        if lang != "en" and t == v[1] and re.search(r"[a-z]{4,}", t):
            same.append("%s[%s]" % (k, lang))
if same:
    notes.append("uguali all'inglese (%d, da guardare): %s" % (len(same), ", ".join(same)))

print("%d testi × %d lingue · %d chiavi usate nel codice" % (len(S), len(LANGS), len(used)))
for n in notes:
    print("NOTA:", n)
for e in errors:
    print("ERRORE:", e)
if errors:
    sys.exit("%d problemi" % len(errors))
print("tutto a posto")
