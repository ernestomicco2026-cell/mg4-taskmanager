#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
# Screenshot Robolectric della 1.5.3: prima ./build.sh (serve MG4-TaskManager.apk con le risorse), poi questo.
# Uso: ANDROID_JAR=/percorso/android.jar GRADLE=/percorso/gradle sh prove/screenshot/esegui.sh
set -e
cd "$(dirname "$0")"
: "${ANDROID_JAR:?imposta ANDROID_JAR (android.jar API 28)}"
[ -f ../../MG4-TaskManager.apk ] || { echo "Manca MG4-TaskManager.apk: compila prima con ./build.sh" >&2; exit 1; }
"${GRADLE:-gradle}" --no-daemon -q test
ls -1 out/*.png
