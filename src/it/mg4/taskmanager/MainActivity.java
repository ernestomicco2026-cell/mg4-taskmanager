// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Schermata principale: app aperte, chiusura (singola e «Chiudi tutto»), apertura, esclusione con pressione lunga,
 * disinstallazione delle app installate dall'utente. 1.5: palette MG4, misure della schermata 1920×720, testi in 8
 * lingue (L/S), log delle chiusure, app dell'auto protette (Protect). Le impostazioni sono in SettingsActivity.
 */
public class MainActivity extends Activity {

    static final String EXTRA_INSTALL_UPDATE = "install_update";

    static volatile boolean visible;
    private static MainActivity instance;
    private boolean adbMode; // true in modalità sistema o ADB (chiusura istantanea)
    private int mode = Tasks.Result.BASE;
    private boolean grantedViaAdb;

    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private Pal p;
    private Flows.Ctx x;
    private String langAtCreate;
    private boolean dayAtCreate;
    /** 1.5.3: tasti grandi della regola comune, per verifica.tasti. */
    private View gearBtn, closeBtn, pageRoot;

    private TextView status;
    private LinearLayout list;
    private List<Tasks.Entry> current = new ArrayList<Tasks.Entry>();
    private boolean loading;
    /** Sottotitolo di ogni scheda, per aggiornare la RAM senza ridisegnare la lista. */
    private final Map<String, TextView> subtitles = new HashMap<String, TextView>();
    /** Chiusura appena fatta: alla lista successiva si controlla che le app siano sparite davvero. */
    private List<String> verifyClosed;

    /** Ultima lista caricata: alla riapertura la mostriamo subito, poi la aggiorniamo. */
    private static List<Tasks.Entry> lastEntries;
    private static int lastMode = Tasks.Result.BASE;

    private final AdbClient.AuthListener auth = new AdbClient.AuthListener() {
        @Override
        public void onWaitingForApproval() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    setStatus(L.s(S.st_adb_approve));
                }
            });
        }
    };

    /** Chiamato dal tasto al volante: apre il Task Manager o, se è già aperto, lo chiude. */
    static void toggle(Context c) {
        if (visible && instance != null) {
            instance.finish();
            return;
        }
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        c.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle b) {
        setTheme(android.R.style.Theme_DeviceDefault_NoActionBar);
        super.onCreate(b);
        L.init(this);
        langAtCreate = L.code();
        instance = this;
        p = new Pal(this);
        dayAtCreate = p.day;
        x = new Flows.Ctx(this, p, bg, auth);
        p.applyWindow(this);
        setContentView(buildUi());
        themeObs = Pal.watchTheme(this, new Runnable() {
            @Override
            public void run() {
                themeMaybeChanged();
            }
        });
        pageRoot.post(new Runnable() {   // dopo il primo disegno: posizioni vere dei tasti
            @Override
            public void run() {
                Verifiche.tasti = keysCheck();
                android.util.Log.i(Diag.TAG, "verifica.tasti: " + Verifiche.tasti);
            }
        });
        if (lastEntries != null) { // lista della volta precedente, subito a schermo
            current = lastEntries;
            mode = lastMode;
            adbMode = mode != Tasks.Result.BASE;
            render();
        }
        Flows.ensureKeyListeners(x);
        final Context app = getApplicationContext();
        bg.execute(new Runnable() {
            @Override
            public void run() {
                UpdateJobService.schedule(app); // chiamate a JobScheduler: fuori dal thread principale
                final Boolean a11y = SelfSetup.runAtStartup(app); // edizione di sistema: permessi da sola
                if (a11y != null) {
                    Diag.event(app, "accessibilità: all'avvio " + (a11y ? "attivata da sola (firma di sistema)" : "non attivata"));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            toast(a11y ? L.s(S.a11y_on) : L.s(S.a11y_fail));
                            render();
                        }
                    });
                }
                Verifiche.toLog(app);   // righe verifica.* nel log di Android (MG4 Collaudo)
            }
        });
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        handleIntent(i);
    }

    private void handleIntent(Intent i) {
        if (i == null) return;
        if (i.getBooleanExtra(EXTRA_INSTALL_UPDATE, false)) {
            i.removeExtra(EXTRA_INSTALL_UPDATE);
            final Updater.Release r = Updater.pending(this);
            if (r != null) runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Flows.installDownloaded(x, r);
                }
            });
        }
        if (i.getBooleanExtra(UpdateJobService.EXTRA_DATA_OFFER, false)) {
            i.removeExtra(UpdateJobService.EXTRA_DATA_OFFER);
            Flows.checkUpdates(x, false);   // ricontrolla (pochi byte) e chiede l'ok con il peso
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        L.init(this);
        if (!L.code().equals(langAtCreate)) {
            recreate();   // lingua cambiata nelle impostazioni
            return;
        }
        if (new Pal(this).day != dayAtCreate) applyTheme();   // 1.5.4: tema cambiato, ridisegno sul posto
        visible = true;
        Flows.listener = new Flows.UninstallListener() {
            @Override
            public void onUninstalled(String pkg, boolean ok) {
                if (ok) removeFromList(java.util.Collections.singletonList(pkg));
                refresh();
            }
        };
        refresh();
        if (maybeNews()) return;   // 1.5.4: la finestra Novità non si somma a quella di un aggiornamento
        Updater.Release pend = Updater.pending(this);
        if (pend != null && !Adb.prefs(this).getString("pending_offered", "").equals(pend.tag)) {
            Adb.prefs(this).edit().putString("pending_offered", pend.tag).apply();
            Flows.offerUpdate(x, pend);
        } else if (Updater.dueForAutoCheck(this)) {
            Flows.checkUpdates(x, false);
        }
    }

    @Override
    protected void onPause() {
        visible = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (instance == this) instance = null;
        if (themeObs != null) Pal.unwatchTheme(this, themeObs);
        bg.shutdown();
        super.onDestroy();
    }

    /** 1.5.3: giorno/notte cambiati mentre la schermata è aperta (uiMode del launcher): si ridisegna subito. */
    @Override
    public void onConfigurationChanged(android.content.res.Configuration nc) {
        super.onConfigurationChanged(nc);
        themeMaybeChanged();
    }

    private android.database.ContentObserver themeObs;

    private void themeMaybeChanged() {
        if (!isFinishing() && new Pal(this).day != dayAtCreate) applyTheme();
    }

    /**
     * 1.5.4, regola «Tema dal launcher»: nuovo tema ridisegnato sul posto, senza riaprire la schermata (niente lampi
     * bianchi o neri). La riga tema.cambio dice quanti ms dopo il cambio della chiave «mg4_tema».
     */
    private void applyTheme() {
        long ms = Pal.msSinceKey();
        p = new Pal(this);
        dayAtCreate = p.day;
        x = new Flows.Ctx(this, p, bg, auth);
        p.applyWindow(this);
        subtitles.clear();
        setContentView(buildUi());
        render();
        Pal.noteTheme(this, ms);
    }

    /** Elenco delle novità per versione (2-5 voci, testi brevi in tools/i18n.py). Vuoto = nessuna finestra. */
    static int[] newsFor(String version) {
        if ("1.5.4".equals(version)) return new int[]{S.news_154_1, S.news_154_2};
        return new int[0];
    }

    /**
     * 1.5.4, regola «Novità»: dopo un aggiornamento (non alla prima installazione), una volta per versione, solo
     * quando l'utente apre il Task Manager (quindi mai sopra telecamera o chiamata) e mai in officina. true se
     * mostrata.
     */
    private boolean maybeNews() {
        String v = Updater.currentName(this);
        android.content.SharedPreferences d = Diag.sp(this);
        if (v.equals(d.getString("novita_vista", ""))) return false;
        if (Officina.attiva(this)) return false;   // si mostra alla fine dell'officina
        boolean updated;
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            updated = pi.lastUpdateTime > pi.firstInstallTime + 1000;
        } catch (Exception e) {
            updated = false;
        }
        int[] items = newsFor(v);
        d.edit().putString("novita_vista", v).apply();
        if (!updated || items.length == 0) {
            d.edit().putString("novita_esito", updated ? "nessuna voce per " + v : "prima installazione di " + v + ": nessuna finestra").apply();
            return false;
        }
        StringBuilder sb = new StringBuilder();
        for (int id : items) sb.append(sb.length() > 0 ? "\n" : "").append("•  ").append(L.s(id));
        Dlg.news(this, p, L.f(S.news_title, v), sb.toString(), L.s(S.b_ok));
        d.edit().putString("novita_esito", "mostrata per " + v + " (" + items.length + " voci)").apply();
        Diag.event(this, "novita: finestra mostrata per " + v + " (" + items.length + " voci)");
        return true;
    }

    /**
     * 1.5.3, verifica.tasti: X e ingranaggio della schermata principale con misura, posizione, disegno e colore della
     * regola comune (riquadro 72, X a 40 dall'alto e da destra, ingranaggio 16 a sinistra, colore «sub»).
     */
    private String keysCheck() {
        List<String> bad = new ArrayList<String>();
        int big = p.px(Pal.BIG), m = p.px(40), gap = p.px(16);
        if (!(closeBtn instanceof Pal.Glyph) || ((Pal.Glyph) closeBtn).kind != Pal.Glyph.BIG_CLOSE) bad.add("X non è il tasto grande");
        if (!(gearBtn instanceof Pal.Glyph) || ((Pal.Glyph) gearBtn).kind != Pal.Glyph.BIG_GEAR) bad.add("ingranaggio non è il tasto grande");
        if (bad.isEmpty()) {
            int[] r = new int[2], cx = new int[2], gx = new int[2];
            pageRoot.getLocationInWindow(r);
            closeBtn.getLocationInWindow(cx);
            gearBtn.getLocationInWindow(gx);
            int cRight = r[0] + pageRoot.getWidth() - (cx[0] + closeBtn.getWidth());
            int cTop = cx[1] - r[1];
            if (Math.abs(closeBtn.getWidth() - big) > 1 || Math.abs(closeBtn.getHeight() - big) > 1)
                bad.add("X " + closeBtn.getWidth() + "×" + closeBtn.getHeight() + " invece di " + big);
            if (Math.abs(gearBtn.getWidth() - big) > 1 || Math.abs(gearBtn.getHeight() - big) > 1)
                bad.add("ingranaggio " + gearBtn.getWidth() + "×" + gearBtn.getHeight() + " invece di " + big);
            if (Math.abs(cRight - m) > 1 || Math.abs(cTop - m) > 1)
                bad.add("X a " + cTop + " dall'alto e " + cRight + " da destra invece di " + m);
            if (Math.abs(cx[0] - (gx[0] + gearBtn.getWidth()) - gap) > 1 || Math.abs(gx[1] - cx[1]) > 1)
                bad.add("ingranaggio non a " + gap + " a sinistra della X");
            if (((Pal.Glyph) closeBtn).ink != p.sub || ((Pal.Glyph) gearBtn).ink != p.sub) bad.add("colore non «sub»");
        }
        return bad.isEmpty() ? "✓ X e ingranaggio " + big + "×" + big + ", X a " + m + " dall'alto e da destra, ingranaggio "
                + gap + " a sinistra, disegni ic_close di Clima e ic_gear del launcher, colore sub"
                : "✗ " + android.text.TextUtils.join("; ", bad);
    }

    /**
     * 1.5.3, verifica.icone: tema in uso, app MG4 mostrate con la variante giusta, quelle ancora senza icona chiara
     * (con il pacchetto: sono app MG4, il nome si può scrivere) e misura delle icone nelle schede.
     */
    private void iconCheck(List<Tasks.Entry> vis) {
        int ok = 0;
        List<String> noMeta = new ArrayList<String>();
        for (Tasks.Entry e : vis) {
            if (e.iconDay != null) ok++;   // la scheda sceglie la variante dal tema: giusta per costruzione
            else if (Tasks.isMg4(e.pkg) && !e.pkg.equals(getPackageName())) noMeta.add(e.pkg);
        }
        String v = "✓ tema " + (p.day ? "giorno" : "notte") + " · " + ok + " app MG4 con la variante "
                + (p.day ? "chiara" : "scura") + " · " + noMeta.size() + " app MG4 senza meta-data"
                + (noMeta.isEmpty() ? "" : " (" + android.text.TextUtils.join(", ", noMeta) + ")")
                + " · icone delle schede tutte " + p.px(72) + "×" + p.px(72);
        if (!v.equals(Verifiche.icone)) android.util.Log.i(Diag.TAG, "verifica.icone: " + v);   // solo se cambia
        Verifiche.icone = v;
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        Flows.onActivityResult(this, req);
    }

    // ================================================================== UI

    private void toast(CharSequence s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private LinearLayout.LayoutParams ml(int left) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = left;
        return lp;
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        // 1.5.3: la barra di sistema la tiene fuori la cornice esterna: con fitsSystemWindows sulla pagina, Android
        // sostituiva i margini (40/28) con quelli della barra e X e ingranaggio non stavano più a 40 dal bordo
        pageRoot = root;
        root.setBackgroundColor(p.bg);
        root.setPadding(p.px(40), p.px(28), p.px(40), p.px(16));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        // 1.5.3: allineati in alto, così X e ingranaggio stanno a 40 dal bordo (28 di margine + 12)
        header.setGravity(Gravity.TOP);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(p.line(L.s(S.app_name), 40, p.text, Pal.REG));
        status = p.line("", 22, p.sub, Pal.REG);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.topMargin = p.px(6);
        titles.addView(status, sp);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        // «Aggiorna» e «Chiudi tutto» restano a sinistra dell'ingranaggio, centrati sulla riga dei tasti da 72
        LinearLayout.LayoutParams rp = ml(p.px(16));
        rp.topMargin = p.px(12);
        rp.height = p.px(Pal.BIG);
        header.addView(p.plain(L.s(S.b_refresh), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refresh();
            }
        }), rp);
        LinearLayout.LayoutParams ap = ml(p.px(16));
        ap.topMargin = p.px(12);
        ap.height = p.px(Pal.BIG);
        header.addView(p.filled(L.s(S.b_close_all), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeAll();
            }
        }), ap);
        // 1.5.3: TASTO GRANDE della regola comune MG4: ingranaggio a sinistra della X, 16 di spazio
        gearBtn = p.gearBig(L.s(S.b_settings), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(p.px(Pal.BIG), p.px(Pal.BIG));
        gp.leftMargin = p.px(16);
        gp.topMargin = p.px(12);
        header.addView(gearBtn, gp);
        // X nell'angolo: 40 dal bordo in alto (28 + 12) e 40 da destra (margine destro della pagina)
        closeBtn = p.closeBig(L.s(S.b_close_window), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(p.px(Pal.BIG), p.px(Pal.BIG));
        cp.leftMargin = p.px(16);
        cp.topMargin = p.px(12);
        header.addView(closeBtn, cp);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, p.px(24), 0, p.px(16));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView hint = p.line(L.s(S.l_hint), 20, p.sub, Pal.REG);
        hint.setGravity(Gravity.CENTER);
        root.addView(hint, new LinearLayout.LayoutParams(-1, -2));
        FrameLayout frame = new FrameLayout(this);
        frame.setFitsSystemWindows(true);   // niente sotto la barra di sistema
        frame.setBackgroundColor(p.bg);
        frame.addView(root, new FrameLayout.LayoutParams(-1, -1));
        return frame;
    }

    private void setStatus(String s) {
        status.setText(s);
    }

    private boolean skipSystem() {
        return Adb.prefs(this).getBoolean("skip_system", true);
    }

    private boolean sortByName() {
        return "name".equals(Adb.prefs(this).getString("sort", "ram"));
    }

    /** App da mostrare: con «Escludi app di sistema» attivo quelle di sistema spariscono dalla lista. */
    private List<Tasks.Entry> shown() {
        List<Tasks.Entry> r = new ArrayList<Tasks.Entry>();
        for (Tasks.Entry e : current) if (!skipSystem() || !e.system) r.add(e);
        if (sortByName()) {
            Collections.sort(r, new Comparator<Tasks.Entry>() {
                @Override
                public int compare(Tasks.Entry a, Tasks.Entry b) {
                    if (a.launchable != b.launchable) return a.launchable ? -1 : 1;
                    return String.valueOf(a.label).compareToIgnoreCase(String.valueOf(b.label));
                }
            });
        }
        return r;
    }

    private void updateStatus(List<Tasks.Entry> vis) {
        int apps = 0;
        long kb = 0;
        for (Tasks.Entry e : vis) {
            if (e.launchable) apps++;
            if (e.rssKb > 0) kb += e.rssKb;
        }
        String st = apps == 1 ? L.s(S.st_apps_one) : L.f(S.st_apps, apps);
        if (mode == Tasks.Result.SYSTEM) st += " · " + L.f(S.st_mode_system, kb / 1024);
        else if (mode == Tasks.Result.ADB) st += " · " + L.f(S.st_mode_adb, kb / 1024);
        else st += " · " + L.s(S.st_mode_base);
        int hidden = current.size() - vis.size();
        if (hidden > 0) st += " · " + L.f(S.st_hidden, hidden);
        setStatus(st);
    }

    private void render() {
        list.removeAllViews();
        iconCheck(shown());
        subtitles.clear();
        List<Tasks.Entry> vis = shown();
        updateStatus(vis);
        if (!adbMode) addSetupCard();
        if (vis.isEmpty()) {
            TextView t = p.text(L.s(S.l_empty), 30, p.sub, Pal.REG);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, p.px(120), 0, 0);
            list.addView(t, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        final int cols = 3;   // schermata di progetto 1920×720: tre colonne da circa 600 px
        LinearLayout row = null;
        boolean bgHeaderDone = false;
        int col = 0;
        for (Tasks.Entry e : vis) {
            if (!e.launchable && !bgHeaderDone) {
                bgHeaderDone = true;
                while (row != null && col != 0) {   // chiude la riga delle app prima dei servizi
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1);
                    lp.leftMargin = p.px(16);
                    row.addView(new View(this), lp);
                    col = (col + 1) % cols;
                }
                row = null;
                col = 0;
                TextView h = p.line(L.s(S.l_bg_header).toUpperCase(L.locale()), 19, p.sub, Pal.MED);
                h.setPadding(p.px(4), p.px(18), 0, p.px(12));
                list.addView(h);
            }
            if (col == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                list.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.leftMargin = col == 0 ? 0 : p.px(16);
            lp.bottomMargin = p.px(16);
            row.addView(card(e), lp);
            col = (col + 1) % cols;
            if (col == 0) row = null;
        }
        while (row != null && col != 0) {   // riempie l'ultima riga per tenere le colonne allineate
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1);
            lp.leftMargin = p.px(16);
            row.addView(new View(this), lp);
            col = (col + 1) % cols;
        }
    }

    private View card(final Tasks.Entry e) {
        final boolean prot = Protect.isProtected(this, e.pkg);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(p.round(e.foreground ? p.glow : p.panel, 28));
        c.setPadding(p.px(24), p.px(22), p.px(22), p.px(20));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        // 1.5.3: app MG4 con l'icona chiara (mg4.icona_giorno) → quella col tema giorno; le altre come sono
        Drawable shownIcon = p.day && e.iconDay != null ? e.iconDay : e.icon;
        if (shownIcon != null) icon.setImageDrawable(shownIcon);
        top.addView(icon, new LinearLayout.LayoutParams(p.px(72), p.px(72)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(p.px(18), 0, 0, 0);
        // 1.5.2: anche le app protette (dell'auto, 360, MG4 di sfondo) portano l'etichetta «esclusa»
        String tag = e.isProtected || prot ? " · " + L.s(S.c_excluded) : (e.system && skipSystem() ? " · " + L.s(S.c_system) : "");
        texts.addView(p.line(e.label + tag, 26, p.text, Pal.MED));
        TextView s = p.text(subtitle(e), 19, p.sub, Pal.REG);
        s.setMaxLines(2);
        s.setLineSpacing(p.px(4), 1f);
        subtitles.put(e.pkg, s);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = p.px(6);
        texts.addView(s, sp);
        top.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(top);

        LinearLayout btns = new LinearLayout(this);
        btns.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = p.px(16);
        if (prot) {
            // app dell'auto: niente Chiudi né Disinstalla (Protect)
            TextView t = p.line(L.s(S.s_protected), 20, p.sub, Pal.REG);
            btns.addView(t);
        } else {
            if (!e.system && Uninstall.allowed(this, e.pkg)) {   // solo app installate dall'utente
                TextView del = p.plain("🗑", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Flows.askUninstall(x, e.pkg, e.label);
                    }
                });
                del.setMinWidth(p.px(96));
                del.setContentDescription(L.s(S.c_uninstall_descr));
                btns.addView(del);
            }
            TextView close = p.warmPill(L.s(S.b_close), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    List<String> one = new ArrayList<String>();
                    one.add(e.pkg);
                    kill(one, L.f(S.t_closed_one, e.label));
                }
            });
            close.setContentDescription("chiudi-" + e.pkg);   // per MG4 Collaudo: uguale in tutte le lingue
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
            clp.leftMargin = p.px(14);
            btns.addView(close, clp);
        }
        c.addView(btns, bp);

        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = getPackageManager().getLaunchIntentForPackage(e.pkg);
                if (i == null) {
                    toast(L.s(S.t_no_screen));
                    return;
                }
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(i);
                    finish();
                } catch (Exception ex) {
                    toast(L.s(S.t_cant_open));
                }
            }
        });
        c.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (prot) {
                    toast(L.f(S.t_protected, e.label));
                    return true;
                }
                boolean on = Adb.toggleProtected(MainActivity.this, e.pkg);
                toast(on ? L.f(S.t_excluded_on, e.label) : L.f(S.t_excluded_off, e.label));
                e.isProtected = on;
                render();
                return true;
            }
        });
        return c;
    }

    private String subtitle(Tasks.Entry e) {
        List<String> parts = new ArrayList<String>();
        if (e.foreground) parts.add(L.s(S.c_foreground));
        if (e.system) parts.add(L.s(S.c_system_app));
        if (e.rssKb >= 0) parts.add(L.f(S.c_mb, e.rssKb / 1024));
        else if (mode == Tasks.Result.SYSTEM) parts.add(L.s(S.c_mb_pending));
        else if (parts.isEmpty()) parts.add(L.s(S.c_since_on));
        if (e.processes > 1) parts.add(L.f(S.c_procs, e.processes));
        StringBuilder sb = new StringBuilder();
        for (String s : parts) sb.append(sb.length() > 0 ? " · " : "").append(s);
        return sb.append('\n').append(e.pkg).toString();
    }

    /** Dopo la lettura della RAM: aggiorna solo i testi, senza ricostruire la lista. */
    private void updateMemoryViews() {
        for (Tasks.Entry e : current) {
            TextView t = subtitles.get(e.pkg);
            if (t != null) t.setText(subtitle(e));
        }
        updateStatus(shown());
    }

    /**
     * Modalità base: spiega cosa manca e porta alle pagine giuste delle Impostazioni.
     * Sparisce quando accessibilità e accesso ai dati di utilizzo sono attivi.
     */
    private void addSetupCard() {
        if (mode == Tasks.Result.SYSTEM) return; // in modalità sistema non serve alcun permesso manuale
        boolean a11y = KeyService.running;
        boolean usage = Tasks.hasUsageAccess(this);
        if (a11y && usage) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(p.round(p.panel, 28));
        box.setPadding(p.px(32), p.px(26), p.px(32), p.px(26));
        box.addView(p.line(L.s(S.su_title), 30, p.text, Pal.MED));
        StringBuilder b = new StringBuilder();
        if (!a11y) b.append(L.s(S.su_a11y)).append('\n');
        if (!usage) b.append(L.s(S.su_usage)).append('\n');
        if (!a11y) b.append(L.f(S.su_locked, L.s(S.a11y_use_system))).append('\n');
        b.append('\n').append(L.s(S.su_without));
        TextView body = p.text(b.toString(), 22, p.sub, Pal.REG);
        body.setLineSpacing(p.px(6), 1f);
        body.setPadding(0, p.px(14), 0, p.px(20));
        box.addView(body);
        LinearLayout btns = new LinearLayout(this);
        if (!a11y) btns.addView(p.filled(L.s(S.b_enable_a11y), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Flows.activateA11y(x, new Runnable() {
                    @Override
                    public void run() {
                        refresh();
                    }
                });
            }
        }));
        if (!usage) btns.addView(a11y ? p.filled(L.s(S.b_allow_usage), usageClick()) : p.plain(L.s(S.b_allow_usage), usageClick()),
                ml(a11y ? 0 : p.px(16)));
        box.addView(btns);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = p.px(16);
        list.addView(box, lp);
    }

    private View.OnClickListener usageClick() {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!KeyService.openSettings(MainActivity.this, android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)) {
                    toast(L.s(S.t_find_usage));
                    Diag.event(MainActivity.this, "permessi: menu «Accesso dati di utilizzo» non raggiungibile");
                }
            }
        };
    }

    /** Con ADB disponibile concede da sola i permessi che altrimenti l'utente dovrebbe dare a mano. */
    private void grantViaAdbOnce() {
        if (grantedViaAdb) return;
        grantedViaAdb = true;
        final Context c = getApplicationContext();
        bg.execute(new Runnable() {
            @Override
            public void run() {
                String pkg = c.getPackageName();
                try {
                    Adb.exec(c, "appops set " + pkg + " GET_USAGE_STATS allow ; appops set " + pkg
                            + " REQUEST_INSTALL_PACKAGES allow", null);
                    Flows.enableAccessibility(c, null);
                } catch (IOException ignored) {
                }
            }
        });
    }

    // ================================================================== azioni

    private static String modeName(int m) {
        return m == Tasks.Result.SYSTEM ? "sistema" : m == Tasks.Result.ADB ? "completa (ADB)" : "base";
    }

    private void refresh() {
        if (loading) return;
        loading = true;
        setStatus(L.s(S.st_loading));
        final boolean showBg = Adb.prefs(this).getBoolean("show_bg", false);
        bg.execute(new Runnable() {
            @Override
            public void run() {
                final Tasks.Result r = Tasks.list(MainActivity.this, showBg, auth);
                String prev = Diag.sp(MainActivity.this).getString("mode", "");
                if (!modeName(r.mode).equals(prev)) {   // si scrive solo quando la modalità cambia
                    Diag.sp(MainActivity.this).edit().putString("mode", modeName(r.mode)).apply();
                    Diag.event(MainActivity.this, "modalità: " + modeName(r.mode) + " (edizione "
                            + (Updater.isSystemEdition(MainActivity.this) ? "di sistema" : "normale") + ")");
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        loading = false;
                        current = r.entries;
                        adbMode = r.adb;
                        mode = r.mode;
                        lastEntries = r.entries;
                        lastMode = r.mode;
                        if (mode == Tasks.Result.ADB) grantViaAdbOnce();
                        checkClosed();
                        render();
                    }
                });
                if (r.memoryPending) { // modalità sistema: la RAM arriva subito dopo la lista
                    Tasks.fillMemory(MainActivity.this, r.entries);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (current == r.entries && !isFinishing()) updateMemoryViews();
                        }
                    });
                }
            }
        });
    }

    /** Dopo una chiusura: le app chiuse sono sparite davvero dalla lista? (riga chiusura.verifica nel log) */
    private void checkClosed() {
        List<String> v = verifyClosed;
        if (v == null) return;
        verifyClosed = null;
        int still = 0;
        for (Tasks.Entry e : current) if (v.contains(e.pkg) && e.launchable) still++;
        Diag.event(this, "chiusura.verifica: " + (still == 0 ? "✓ tutte chiuse (" + v.size() + ")"
                : "✗ " + still + " su " + v.size() + " ancora aperte"));
    }

    /** True se «Chiudi tutto» salterà questa app. */
    private boolean isExcluded(Tasks.Entry e) {
        return e.isProtected || (e.system && skipSystem()) || Protect.isProtected(this, e.pkg);
    }

    private void closeAll() {
        List<String> pkgs = new ArrayList<String>();
        for (Tasks.Entry e : current) {
            if (e.launchable && !isExcluded(e)) pkgs.add(e.pkg);
        }
        if (pkgs.isEmpty()) {
            toast(L.s(S.t_nothing));
            return;
        }
        kill(pkgs, pkgs.size() == 1 ? L.s(S.t_closed_1) : L.f(S.t_closed_n, pkgs.size()));
    }

    /** Nomi da scrivere nel log: le app MG4 e di sistema per nome, le altre solo come conteggio. */
    private String logNames(List<String> pkgs) {
        StringBuilder sb = new StringBuilder();
        int others = 0;
        for (String pk : pkgs) {
            if (Protect.loggable(this, pk)) sb.append(sb.length() > 0 ? ", " : "").append(pk);
            else others++;
        }
        if (others > 0) sb.append(sb.length() > 0 ? " + " : "").append(others).append(" app dell'utente");
        return sb.toString();
    }

    private void kill(List<String> asked, final String done) {
        if (KeyService.isBusy()) {
            toast(L.s(S.t_busy));
            return;
        }
        List<String> refused = new ArrayList<String>();
        final List<String> pkgs = Protect.filter(this, asked, refused);
        if (!refused.isEmpty()) {   // non dovrebbe succedere (niente pulsante), ma la regola vale sempre
            Diag.event(this, "chiusura: rifiutata per " + logNames(refused) + " (app dell'auto)");
            toast(L.f(S.t_protected, refused.get(0)));
        }
        if (pkgs.isEmpty()) return;
        setStatus(L.s(S.st_closing));
        final String what = pkgs.size() + " richieste (" + logNames(pkgs) + ")";
        bg.execute(new Runnable() {
            @Override
            public void run() {
                final boolean instant = Tasks.killInstant(MainActivity.this, pkgs, auth);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (instant) {
                            Diag.event(MainActivity.this, "chiusura: " + what + " · modalità " + modeName(mode)
                                    + " · riuscite " + pkgs.size());
                            toast(done);
                            verifyClosed = new ArrayList<String>(pkgs);
                            removeFromList(pkgs); // subito a schermo, poi conferma con un aggiornamento
                            list.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    refresh();
                                }
                            }, 300);
                            return;
                        }
                        // Senza sistema né ADB: prima i processi in background, poi "Forza interruzione" via accessibilità
                        Tasks.killBackground(MainActivity.this, pkgs);
                        final String before = Protect.a11ySnapshot(MainActivity.this);
                        boolean started = KeyService.forceStop(pkgs, new Runnable() {
                            @Override
                            public void run() {
                                Diag.event(MainActivity.this, "chiusura: " + what + " · modalità base · «Forza interruzione» premuto");
                                bg.execute(new Runnable() {
                                    @Override
                                    public void run() {
                                        Protect.a11yRestore(MainActivity.this, before, pkgs, null);
                                    }
                                });
                                toast(done);
                                verifyClosed = new ArrayList<String>(pkgs);
                                refresh();
                            }
                        });
                        if (!started) {
                            Diag.event(MainActivity.this, "chiusura: " + what + " · modalità base · solo in background (accessibilità spenta)");
                            toast(L.s(S.t_bg_only));
                            refresh();
                        }
                    }
                });
            }
        });
    }

    private void removeFromList(List<String> pkgs) {
        Set<String> gone = new HashSet<String>(pkgs);
        List<Tasks.Entry> keep = new ArrayList<Tasks.Entry>();
        for (Tasks.Entry e : current) if (!gone.contains(e.pkg)) keep.add(e);
        current = keep;
        lastEntries = keep;
        render();
    }
}
