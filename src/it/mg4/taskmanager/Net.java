// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/**
 * Tipo di connessione (1.5, regola di tutte le app MG4): in Wi-Fi gli aggiornamenti si scaricano da soli, con la
 * connessione dati dell'auto (pochi MB) prima si chiede. Si guarda il mezzo (Wi-Fi / rete mobile), non il segno
 * "a consumo": l'hotspot del telefono è Wi-Fi per l'auto.
 */
final class Net {
    static final String WIFI = "wifi", DATA = "dati", NONE = "nessuna";

    private Net() {
    }

    static String kind(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            if (n == null) return NONE;
            NetworkCapabilities nc = cm.getNetworkCapabilities(n);
            if (nc == null) return NONE;
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                return WIFI;
            return DATA;   // rete mobile dell'auto (o altro mezzo a consumo)
        } catch (Throwable e) {
            return NONE;
        }
    }

    static boolean wifi(Context c) {
        return WIFI.equals(kind(c));
    }

    /** Peso dell'APK da mostrare: "4,2 MB". */
    static String size(long bytes) {
        if (bytes <= 0) return L.s(S.up_size_unknown);
        return L.f(S.up_size_mb, String.format(L.locale(), "%.1f", bytes / 1048576.0));
    }
}
