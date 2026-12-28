// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Application;
import android.util.Log;

/** 1.5: lingua pronta in ogni punto d'ingresso e crash scritti nella diagnostica (si inviano con il log successivo). */
public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        L.init(this);
        Officina.osserva(this);   // 1.5.4: officina comune letta all'avvio e seguita dal vivo
        Pal.osservaTema(this);    // 1.5.4: tema da MG4 Launcher («mg4_tema»), log del cambio
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringBuilder sb = new StringBuilder("crash: ").append(e.getClass().getName());
                    StackTraceElement[] st = e.getStackTrace();
                    for (int i = 0; i < st.length && i < 6; i++) sb.append(i == 0 ? " a " : " < ").append(st[i]);
                    Diag.eventQuiet(App.this, sb.toString());
                } catch (Throwable ignored) {
                    Log.e(Diag.TAG, "crash", e);
                }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }
}
