// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

/** 1.5.4: prove senza Android delle regole (officina comune, tema dal launcher, versione saltata, invio dei log). */
public final class ProveLogica {
    private static int ok, ko;

    private static void si(boolean cond, String nome) {
        if (cond) ok++;
        else {
            ko++;
            System.out.println("✗ " + nome);
        }
    }

    public static void main(String[] a) {
        long ora = 1_800_000_000_000L;
        long g = Regole.GIORNO_MS;

        // ---- officina: lettura della chiave
        si(!Regole.officinaAttiva(null, ora), "officina: chiave assente = spenta");
        si(!Regole.officinaAttiva("", ora), "officina: vuota = spenta");
        si(!Regole.officinaAttiva("0", ora), "officina: «0» = spenta");
        si(!Regole.officinaAttiva("domani", ora), "officina: testo = spenta");
        si(!Regole.officinaAttiva("-5", ora), "officina: negativa = spenta");
        si(!Regole.officinaAttiva(String.valueOf(ora - 1), ora), "officina: passata = spenta");
        si(!Regole.officinaAttiva(String.valueOf(ora), ora), "officina: proprio adesso = spenta");
        si(Regole.officinaAttiva(String.valueOf(ora + 1), ora), "officina: futura = attiva");
        si(Regole.officinaAttiva(" " + (ora + g) + " ", ora), "officina: spazi intorno = letta");
        si(Regole.officinaFine("12x") == 0, "officina: numero sporco = 0");
        // scelte e scadenza
        si(Regole.officinaFineDopo(ora, 1) == ora + g, "officina: 1 giorno");
        si(Regole.officinaFineDopo(ora, 3) == ora + 3 * g, "officina: 3 giorni");
        si(Regole.officinaFineDopo(ora, 7) == ora + 7 * g, "officina: 7 giorni");
        boolean err = false;
        try {
            Regole.officinaFineDopo(ora, 2);
        } catch (IllegalArgumentException e) {
            err = true;
        }
        si(err, "officina: 2 giorni non ammessi");
        long fine = Regole.officinaFineDopo(ora, 1);
        si(Regole.officinaAttiva(String.valueOf(fine), fine - 1), "officina: un attimo prima della scadenza = attiva");
        si(!Regole.officinaAttiva(String.valueOf(fine), fine + 1), "officina: dopo la scadenza = spenta");
        si("Termina".equals(Regole.officinaPercheSpenta("0", ora)), "officina: «0» = Termina");
        si("scaduta".equals(Regole.officinaPercheSpenta(String.valueOf(ora - g), ora)), "officina: passata = scaduta");
        si("mai accesa".equals(Regole.officinaPercheSpenta("", ora)), "officina: vuota = mai accesa");
        // passaggio dalla vecchia officina
        si(Regole.officinaDaPassare(0, "", ora) == null, "passaggio: nessuna vecchia officina");
        si(Regole.officinaDaPassare(ora - 1, "", ora) == null, "passaggio: vecchia già scaduta");
        si(String.valueOf(ora + g).equals(Regole.officinaDaPassare(ora + g, "", ora)), "passaggio: chiave vuota → si scrive");
        si(String.valueOf(ora + 3 * g).equals(Regole.officinaDaPassare(ora + 3 * g, String.valueOf(ora + g), ora)), "passaggio: vecchia più lontana → si scrive");
        si(Regole.officinaDaPassare(ora + g, String.valueOf(ora + 3 * g), ora) == null, "passaggio: comune più lontana → non si tocca");

        // ---- tema dal launcher
        int[] t = Regole.tema("giorno", "night", 1, true);
        si(t[0] == 1 && t[1] == Regole.FONTE_LAUNCHER, "tema: launcher giorno vince su scelta e sistema");
        t = Regole.tema("notte", "day", 0, false);
        si(t[0] == 0 && t[1] == Regole.FONTE_LAUNCHER, "tema: launcher notte");
        t = Regole.tema("", "auto", 1, false);
        si(t[0] == 0 && t[1] == Regole.FONTE_SISTEMA, "tema: vuota → sistema (notte)");
        t = Regole.tema(null, "auto", -1, false);
        si(t[0] == 1 && t[1] == Regole.FONTE_SISTEMA, "tema: launcher assente → uiMode giorno");
        t = Regole.tema("sera", "night", 0, false);
        si(t[0] == 0 && t[1] == Regole.FONTE_APP, "tema: valore strano → scelta dell'app");
        t = Regole.tema("GIORNO", "auto", 1, false);
        si(t[1] == Regole.FONTE_SISTEMA, "tema: maiuscole non valgono (contratto: giorno/notte)");
        t = Regole.tema(" notte ", "auto", 0, false);
        si(t[0] == 0 && t[1] == Regole.FONTE_LAUNCHER, "tema: spazi intorno letti");
        si(Regole.temaDalLauncher("giorno") && Regole.temaDalLauncher("notte") && !Regole.temaDalLauncher(""), "tema: launcher presente/assente");

        // ---- versione saltata in MG4 Store
        si(Regole.saltata("1.5.5", "v1.5.5", false), "salta: stessa versione");
        si(Regole.saltata("1.5.5", "v1.5.4", false), "salta: più vecchia");
        si(!Regole.saltata("1.5.5", "v1.5.6", false), "salta: la successiva sì");
        si(!Regole.saltata("1.5.5", "v1.5.5", true), "salta: obbligatoria non si salta");
        si(!Regole.saltata("", "v1.5.5", false), "salta: chiave vuota");
        si(!Regole.saltata("boh", "v1.5.5", false), "salta: valore non leggibile");
        si(Regole.saltata("v1.6", "1.6.0", false), "salta: formati diversi");
        si(Regole.codice("v1.5.4") == 10504 && Regole.codice("1.5.4-beta") == 10504, "versioni: codice");

        // ---- invio dei log
        long m10 = 10 * 60_000L;
        si(Regole.attesaInvio(0, ora, m10) == 0, "log: mai inviato → subito");
        si(Regole.attesaInvio(ora - m10 - 1, ora, m10) == 0, "log: 10 minuti passati → subito");
        si(Regole.attesaInvio(ora - 60_000, ora, m10) == 9 * 60_000L, "log: 1 minuto fa → 9 minuti");
        si(Regole.attesaInvio(ora + 5 * g, ora, m10) == 0, "log: ultimo invio nel futuro (orologio indietro) → subito");
        si(Regole.inPausa(ora + 3600_000L, ora), "log: pausa di un'ora valida");
        si(!Regole.inPausa(ora + 30 * g, ora), "log: pausa di un mese (orologio indietro) non valida");
        si(!Regole.inPausa(ora - 1, ora), "log: pausa finita");

        System.out.println((ko == 0 ? "tutto a posto" : "CI SONO ERRORI") + " · " + ok + " prove riuscite, " + ko + " non riuscite");
        if (ko > 0) System.exit(1);
    }
}
