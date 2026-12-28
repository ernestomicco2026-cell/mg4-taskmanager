// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * All'accensione dell'auto (e dopo un aggiornamento dell'app):
 * riattiva l'ascolto del tasto al volante e programma il controllo aggiornamenti.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Officina.applica(c, "accensione");   // 1.5.4: scadenza passata a auto spenta, allarme riprogrammato
        if (KeyMonitorService.needed(c) && !Officina.on) {
            try {
                KeyMonitorService.start(c);
            } catch (Exception ignored) {
            }
        }
        UpdateJobService.schedule(c);
        LogSend.maybeAuto(c);   // 1.5.4: le righe rimaste da inviare partono anche senza nuovi eventi
    }
}
