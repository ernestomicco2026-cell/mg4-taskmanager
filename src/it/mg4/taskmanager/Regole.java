// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

/**
 * 1.5.4: regole senza Android, provate da tools/prove-logica.py (prove/logica/ProveLogica.java).
 * Officina comune, tema dal launcher, versione saltata in MG4 Store, attese dell'invio dei log.
 * Nessun import di Android: deve compilare con il solo JDK.
 */
final class Regole {
    private Regole() {
    }

    // ============================================================================================ officina comune

    /** Settings.Global: ora di fine in millisecondi UTC, scritta come testo (contratto uguale in tutte le app MG4). */
    static final String OFFICINA_FINO = "mg4_officina_fino";
    /** Settings.Global: pacchetto dell'app che l'ha accesa o spenta (solo per i log, facoltativa). */
    static final String OFFICINA_DA = "mg4_officina_da";
    /** Scelte offerte, in giorni. */
    static final int[] OFFICINA_GIORNI = {1, 3, 7};
    static final long GIORNO_MS = 24L * 3600_000L;

    /** Ora di fine scritta nella chiave; 0 se vuota, «0», negativa o non numerica. */
    static long officinaFine(String valore) {
        if (valore == null) return 0;
        String v = valore.trim();
        if (v.isEmpty()) return 0;
        try {
            long n = Long.parseLong(v);
            return n > 0 ? n : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** true se l'officina comune è attiva adesso (ora di fine nel futuro). */
    static boolean officinaAttiva(String valore, long adesso) {
        return officinaFine(valore) > adesso;
    }

    /** Ora di fine per 1, 3 o 7 giorni da adesso; altri valori non ammessi. */
    static long officinaFineDopo(long adesso, int giorni) {
        for (int g : OFFICINA_GIORNI) if (g == giorni) return adesso + giorni * GIORNO_MS;
        throw new IllegalArgumentException("giorni non ammessi: " + giorni);
    }

    /**
     * Perché è spenta, per il log: «Termina» se la chiave vale «0», «scaduta» se c'è un'ora già passata, «mai accesa»
     * se è vuota o non leggibile.
     */
    static String officinaPercheSpenta(String valore, long adesso) {
        String v = valore == null ? "" : valore.trim();
        if (v.equals("0")) return "Termina";
        long f = officinaFine(v);
        if (f > 0 && f <= adesso) return "scaduta";
        return "mai accesa";
    }

    /**
     * Passaggio dalla vecchia officina propria dell'app: valore da scrivere nella chiave comune, oppure null se non
     * c'è niente da scrivere (vecchia officina spenta o già scaduta, o chiave comune che finisce più tardi).
     */
    static String officinaDaPassare(long vecchiaFine, String chiaveComune, long adesso) {
        if (vecchiaFine <= adesso) return null;
        if (officinaFine(chiaveComune) >= vecchiaFine) return null;
        return String.valueOf(vecchiaFine);
    }

    // ============================================================================================ tema

    static final String TEMA_CHIAVE = "mg4_tema";
    static final int FONTE_LAUNCHER = 1, FONTE_APP = 2, FONTE_SISTEMA = 3;

    /**
     * Tema da usare. Risultato: [0] = 1 giorno / 0 notte, [1] = fonte.
     * Il launcher decide se «mg4_tema» vale «giorno» o «notte»; altrimenti vale la scelta dell'app («day»/«night»);
     * altrimenti il tema del sistema (sistemaNotte: 1 notte, 0 giorno, -1 sconosciuto → uiNotte).
     */
    static int[] tema(String chiave, String sceltaApp, int sistemaNotte, boolean uiNotte) {
        String k = chiave == null ? "" : chiave.trim();
        if (k.equals("giorno")) return new int[]{1, FONTE_LAUNCHER};
        if (k.equals("notte")) return new int[]{0, FONTE_LAUNCHER};
        if ("day".equals(sceltaApp)) return new int[]{1, FONTE_APP};
        if ("night".equals(sceltaApp)) return new int[]{0, FONTE_APP};
        if (sistemaNotte == 1) return new int[]{0, FONTE_SISTEMA};
        if (sistemaNotte == 0) return new int[]{1, FONTE_SISTEMA};
        return new int[]{uiNotte ? 0 : 1, FONTE_SISTEMA};
    }

    /** true se MG4 Launcher sta decidendo il tema («mg4_tema» = giorno o notte). */
    static boolean temaDalLauncher(String chiave) {
        return tema(chiave, null, -1, false)[1] == FONTE_LAUNCHER;
    }

    static String nomeFonte(int f) {
        return f == FONTE_LAUNCHER ? "launcher" : f == FONTE_APP ? "scelta dell'app" : "sistema";
    }

    // ============================================================================================ versioni

    /** "v1.5.4" / "1.5.4-beta" → 10504 (stessa formula di Updater.codeFromTag e build_apk.py). */
    static long codice(String tag) {
        if (tag == null) return 0;
        String t = tag.trim();
        if (t.startsWith("v") || t.startsWith("V")) t = t.substring(1);
        String[] p = t.split("-")[0].split("\\.");
        long code = 0;
        for (int i = 0; i < 3; i++) {
            long n = 0;
            if (i < p.length) {
                String d = p[i].replaceAll("[^0-9]", "");
                if (!d.isEmpty()) {
                    try {
                        n = Long.parseLong(d);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            code = code * 100 + Math.min(n, 99);
        }
        return code;
    }

    /**
     * Versione saltata in MG4 Store (Settings.Global «mg4_salta_<pacchetto>»): quella versione e le più vecchie non si
     * propongono né si installano da sole; una più nuova sì. Gli aggiornamenti obbligatori non si saltano.
     */
    static boolean saltata(String valoreSalto, String tagNuova, boolean obbligatoria) {
        if (obbligatoria || valoreSalto == null || valoreSalto.trim().isEmpty()) return false;
        long s = codice(valoreSalto), n = codice(tagNuova);
        return s > 0 && n > 0 && n <= s;
    }

    // ============================================================================================ invio dei log

    /**
     * Attesa prima del prossimo invio automatico (ms, 0 = subito). 1.5.4: un ultimo invio «nel futuro» (orologio
     * dell'auto tornato indietro dopo l'accensione) non blocca più l'invio per giorni: vale come mai fatto.
     */
    static long attesaInvio(long ultimo, long adesso, long ogni) {
        if (ultimo <= 0 || ultimo > adesso + 60_000L) return 0;
        long w = ultimo + ogni - adesso;
        return w > 0 ? Math.min(w, ogni) : 0;
    }

    /** Pausa dell'invio (ponte che rifiuta il percorso): valida solo se finisce entro un giorno da adesso. */
    static boolean inPausa(long pausaFino, long adesso) {
        return pausaFino > adesso && pausaFino <= adesso + GIORNO_MS + 60_000L;
    }
}
