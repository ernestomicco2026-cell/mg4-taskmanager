// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 1.5.4: allarme alla scadenza dell'officina comune: il Task Manager torna com'era senza riavvio dell'auto. */
public class OfficinaReceiver extends BroadcastReceiver {
    static final String AZIONE = "it.mg4.taskmanager.OFFICINA_FINE";

    @Override
    public void onReceive(Context c, Intent i) {
        if (i == null || !AZIONE.equals(i.getAction())) return;
        Officina.applica(c, "scadenza");
    }
}
