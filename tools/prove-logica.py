#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""1.5.4: prove senza Android delle regole (src/.../Regole.java) con il solo JDK: officina comune, tema dal launcher,
versione saltata in MG4 Store, attese dell'invio dei log. Uso: python3 tools/prove-logica.py"""
import os
import subprocess
import sys
import tempfile

root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src = [os.path.join(root, "src", "it", "mg4", "taskmanager", "Regole.java"),
       os.path.join(root, "prove", "logica", "ProveLogica.java")]
# regola comune: niente lettura della memoria normale prima dello sblocco (crash della MG4 Radio 0.1.7). Il Task
# Manager non parte prima dello sblocco: il manifest non deve avere directBootAware né LOCKED_BOOT_COMPLETED.
man = open(os.path.join(root, "build_apk.py"), encoding="utf-8").read()
for vietato in ("directBootAware", "LOCKED_BOOT_COMPLETED"):
    if vietato in man:
        sys.exit("✗ build_apk.py contiene " + vietato + ": il Task Manager partirebbe prima dello sblocco")
print("✓ avvio solo dopo lo sblocco (niente directBootAware né LOCKED_BOOT_COMPLETED)")
with tempfile.TemporaryDirectory() as out:
    r = subprocess.run(["javac", "-encoding", "UTF-8", "-d", out] + src)
    if r.returncode:
        sys.exit("compilazione non riuscita")
    sys.exit(subprocess.run(["java", "-cp", out, "it.mg4.taskmanager.ProveLogica"]).returncode)
