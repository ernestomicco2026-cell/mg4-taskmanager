// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/** Riceve l'esito dell'installer di sistema e, se serve, mostra la schermata di conferma. */
public class InstallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        L.init(c);
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    c.startActivity(confirm);
                } catch (Exception e) {
                    Toast.makeText(c, L.s(S.up_err_installer), Toast.LENGTH_LONG).show();
                    Diag.event(c, "aggiornamento: installer di Android non aperto (" + e.getClass().getSimpleName() + ")");
                }
            }
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            Toast.makeText(c, L.s(S.up_not_installed) + (msg != null ? ": " + msg : ""), Toast.LENGTH_LONG).show();
            Diag.event(c, "aggiornamento: non installato (stato " + status + (msg != null ? ", " + msg : "") + ")");
        }
    }
}
