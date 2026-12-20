// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 1.5.3, regola comune MG4 del 19/12: licenza GNU GPL-3.0 o successive. Il testo completo è una copia del file
 * LICENSE del repository dentro l'APK (assets/LICENSE, messo da build_apk.py): si legge senza internet.
 */
final class License {
    /** Indirizzo del codice sorgente, mostrato solo come testo. */
    static final String SOURCE = "https://github.com/ernestomicco2026-cell/mg4-taskmanager";

    private License() {
    }

    static String read(Context c) throws IOException {
        InputStream in = c.getAssets().open("LICENSE");
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream(40000);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
