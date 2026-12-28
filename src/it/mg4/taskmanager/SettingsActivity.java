// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Impostazioni (1.5) sul modello comune delle app MG4: pagina a schermo intero, menu a sinistra con le sezioni
 * (nome + una riga) e la versione in fondo; a destra le voci in riquadri, interruttori a destra, scelte come bottoni
 * affiancati, X per chiudere. Sezioni approvate: App, Tasto al volante, Disinstalla app, Aspetto e lingua, Sistema
 * (Disinstalla Task Manager in rosso in fondo). Le preferenze sono le stesse della 1.4: niente va perso.
 */
public class SettingsActivity extends Activity {

    static final String EXTRA_SECTION = "sezione";
    private static final int SEC_APP = 0, SEC_KEY = 1, SEC_UNINSTALL = 2, SEC_LOOK = 3, SEC_SYSTEM = 4;
    private static final String[] SEC_ICONS = {"☰", "◎", "⌦", "◐", "⚙"};
    private static final int[] SEC_NAMES = {S.sec_app, S.sec_key, S.sec_uninstall, S.sec_look, S.sec_system};
    private static final int[] SEC_SUBS = {S.sec_app_sub, S.sec_key_sub, S.sec_uninstall_sub, S.sec_look_sub, S.sec_system_sub};

    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private Pal p;
    private Flows.Ctx x;
    private int sec = SEC_APP;
    private LinearLayout menu, content;
    private TextView secTitle;
    private ScrollView scroll;

    private final AdbClient.AuthListener auth = new AdbClient.AuthListener() {
        @Override
        public void onWaitingForApproval() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(SettingsActivity.this, L.s(S.st_adb_approve), Toast.LENGTH_LONG).show();
                }
            });
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        setTheme(android.R.style.Theme_DeviceDefault_NoActionBar);
        super.onCreate(b);
        L.init(this);
        p = new Pal(this);
        x = new Flows.Ctx(this, p, bg, auth);
        p.applyWindow(this);
        sec = b != null ? b.getInt(EXTRA_SECTION, SEC_APP) : getIntent().getIntExtra(EXTRA_SECTION, SEC_APP);
        setContentView(build());
        show(sec);
        themeObs = Pal.watchTheme(this, new Runnable() {
            @Override
            public void run() {
                themeMaybeChanged();
            }
        });
        // 1.5.4: officina accesa o spenta da un'altra app mentre le impostazioni sono aperte
        try {
            officinaObs = new android.database.ContentObserver(new android.os.Handler(android.os.Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    if (!isFinishing() && (sec == SEC_SYSTEM || sec == SEC_KEY)) show(sec);
                }
            };
            getContentResolver().registerContentObserver(android.provider.Settings.Global.getUriFor(Regole.OFFICINA_FINO), false, officinaObs);
        } catch (Throwable e) {
            officinaObs = null;
        }
    }

    private android.database.ContentObserver themeObs;
    private FrameLayout frameRoot;
    private View licenseView;

    /**
     * 1.5.3: testo completo della licenza (in inglese, com'è l'originale) in una schermata scorrevole sopra le
     * impostazioni, con la X piccola a destra del titolo.
     */
    private void showLicense() {
        String txt;
        try {
            txt = License.read(this);
        } catch (Exception e) {
            toast(L.s(S.t_license_missing));
            return;
        }
        if (licenseView != null) frameRoot.removeView(licenseView);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(p.round(p.panel, 28));
        panel.setPadding(p.px(40), p.px(28), p.px(40), p.px(20));
        panel.setClickable(true);   // i tocchi non passano alle impostazioni sotto
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(p.line(L.s(S.s_license) + " · GNU GPL-3.0", 38, p.text, Pal.REG), new LinearLayout.LayoutParams(0, -2, 1));
        View close = p.closeX(L.s(S.b_close_window), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideLicense();
            }
        });
        head.addView(close, new LinearLayout.LayoutParams(p.px(Pal.SMALL), p.px(Pal.SMALL)));
        panel.addView(head);
        ScrollView sv = new ScrollView(this);
        TextView body = p.text(txt, 20, p.text, Pal.REG);
        body.setTypeface(android.graphics.Typeface.MONOSPACE);
        body.setPadding(0, p.px(20), 0, p.px(20));
        sv.addView(body);
        panel.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
        lp.setMargins(p.px(20), p.px(20), p.px(20), p.px(20));
        frameRoot.addView(panel, lp);
        licenseView = panel;
    }

    private void hideLicense() {
        if (licenseView != null) frameRoot.removeView(licenseView);
        licenseView = null;
    }

    @Override
    public void onBackPressed() {
        if (licenseView != null) {
            hideLicense();
            return;
        }
        super.onBackPressed();
    }

    /** 1.5.3: giorno/notte cambiati dal launcher mentre le impostazioni sono aperte: si ridisegnano subito. */
    @Override
    public void onConfigurationChanged(android.content.res.Configuration nc) {
        super.onConfigurationChanged(nc);
        themeMaybeChanged();
    }

    private void themeMaybeChanged() {
        if (isFinishing()) return;
        if (new Pal(this).day != p.day) applyTheme();
        else if (sec == SEC_LOOK) show(sec);   // 1.5.4: launcher comparso o sparito: riga «segue MG4 Launcher»
    }

    /** 1.5.4: nuovo tema ridisegnato sul posto (stessa sezione, stesso punto della pagina), senza lampi. */
    private void applyTheme() {
        long ms = Pal.msSinceKey();
        int y = scroll != null ? scroll.getScrollY() : 0;
        boolean lic = licenseView != null;
        licenseView = null;
        p = new Pal(this);
        x = new Flows.Ctx(this, p, bg, auth);
        p.applyWindow(this);
        setContentView(build());
        show(sec);
        if (lic) showLicense();
        final int yy = y;
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.scrollTo(0, yy);
            }
        });
        Pal.noteTheme(this, ms);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(EXTRA_SECTION, sec);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (new Pal(this).day != p.day) applyTheme();   // 1.5.4: tema cambiato mentre era in pausa
        Flows.listener = new Flows.UninstallListener() {
            @Override
            public void onUninstalled(String pkg, boolean ok) {
                show(sec);
            }
        };
        show(sec);   // stato aggiornato (accessibilità, tasto, app installate)
    }

    @Override
    protected void onDestroy() {
        if (themeObs != null) Pal.unwatchTheme(this, themeObs);
        if (officinaObs != null) Pal.unwatchTheme(this, officinaObs);
        bg.shutdown();
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int req, int result, android.content.Intent data) {
        super.onActivityResult(req, result, data);
        Flows.onActivityResult(this, req);
    }

    private SharedPreferences prefs() {
        return Adb.prefs(this);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ============================================================================================ struttura

    private View build() {
        FrameLayout root = new FrameLayout(this);
        frameRoot = root;
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(p.bg);
        LinearLayout panel = new LinearLayout(this);
        panel.setBackground(p.round(p.panel, 28));
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(-1, -1);
        pl.setMargins(p.px(20), p.px(20), p.px(20), p.px(20));
        root.addView(panel, pl);

        // menu a sinistra (440 px) con il titolo, le sezioni e la versione in fondo
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setPadding(p.px(24), p.px(34), p.px(20), p.px(24));
        TextView title = p.line(L.s(S.set_title), 34, p.text, Pal.REG);
        title.setPadding(p.px(12), 0, 0, p.px(22));
        left.addView(title);
        menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        left.addView(menu, new LinearLayout.LayoutParams(-1, 0, 1));
        left.addView(versionBox());
        panel.addView(left, new LinearLayout.LayoutParams(p.px(440), -1));

        View div = new View(this);
        div.setBackgroundColor(p.track);
        panel.addView(div, new LinearLayout.LayoutParams(p.px(2), -1));

        // colonna di destra: titolo della sezione, X, voci
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(p.px(42), p.px(26), p.px(26), 0);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        secTitle = p.line("", 38, p.text, Pal.REG);
        head.addView(secTitle, new LinearLayout.LayoutParams(0, -2, 1));
        View close = p.closeX(L.s(S.b_close_window), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(close, new LinearLayout.LayoutParams(p.px(64), p.px(64)));
        right.addView(head);
        scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, p.px(10), p.px(16), p.px(30));
        scroll.addView(content);
        right.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        panel.addView(right, new LinearLayout.LayoutParams(0, -1, 1));
        return root;
    }

    private View versionBox() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackground(p.round(p.chip, 20));
        v.setPadding(p.px(26), p.px(12), p.px(20), p.px(12));
        v.addView(p.line(L.f(S.s_version, Updater.currentName(this)), 22, p.text, Pal.REG));
        Updater.Release pend = Updater.pending(this);
        long last = prefs().getLong("update_last_check", 0);
        String state = pend != null ? L.f(S.s_available, pend.tag) : last > 0 ? L.s(S.s_up_to_date) : L.s(S.s_never_checked);
        v.addView(p.line(state, 18, pend != null ? p.warm : p.sub, Pal.REG));
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View w) {
                show(SEC_SYSTEM);
            }
        });
        return v;
    }

    private void buildMenu() {
        menu.removeAllViews();
        for (int i = 0; i < SEC_NAMES.length; i++) {
            final int idx = i;
            boolean on = i == sec;
            LinearLayout item = new LinearLayout(this);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(p.px(20), 0, p.px(12), 0);
            if (on) item.setBackground(p.round(p.chip, 20));
            TextView ic = p.text(SEC_ICONS[i], 28, on ? p.panel : p.text, Pal.REG);
            ic.setGravity(Gravity.CENTER);
            ic.setBackground(p.round(on ? p.text : p.chip, 14));
            item.addView(ic, new LinearLayout.LayoutParams(p.px(52), p.px(52)));
            LinearLayout t = new LinearLayout(this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setPadding(p.px(18), 0, 0, 0);
            t.addView(p.line(L.s(SEC_NAMES[i]), 26, p.text, Pal.REG));
            t.addView(p.line(L.s(SEC_SUBS[i]), 18, p.sub, Pal.REG));
            item.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    show(idx);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, p.px(86));
            lp.bottomMargin = p.px(10);
            menu.addView(item, lp);
        }
    }

    private void show(int s) {
        sec = s;
        buildMenu();
        secTitle.setText(L.s(SEC_NAMES[s]));
        content.removeAllViews();
        switch (s) {
            case SEC_APP: secApp(); break;
            case SEC_KEY: secKey(); break;
            case SEC_UNINSTALL: secUninstall(); break;
            case SEC_LOOK: secLook(); break;
            default: secSystem(); break;
        }
    }

    // ============================================================================================ mattoni

    /** Intestazione del gruppo (maiuscolo, piccolo) e riquadro delle righe; restituisce il riquadro. */
    private LinearLayout group(String title) {
        if (title != null) {
            TextView h = p.line(title.toUpperCase(L.locale()), 19, p.sub, Pal.MED);
            h.setPadding(p.px(4), p.px(22), 0, p.px(12));
            content.addView(h);
        } else {
            View gap = new View(this);
            content.addView(gap, new LinearLayout.LayoutParams(1, p.px(28)));
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(p.round(p.chip, 22));
        content.addView(box, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    /** Riga: titolo e sottotitolo a sinistra, il comando a destra. */
    private LinearLayout row(LinearLayout box, String title, String sub, int titleColor) {
        if (box.getChildCount() > 0) {   // separatore tra le righe
            View sep = new View(this);
            sep.setBackgroundColor(p.bg);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, p.px(2));
            sp.leftMargin = p.px(28);
            sp.rightMargin = p.px(28);
            box.addView(sep, sp);
        }
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(p.px(96));
        r.setPadding(p.px(28), p.px(14), p.px(28), p.px(14));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        TextView tt = p.text(title, 26, titleColor, Pal.REG);
        t.addView(tt);
        if (sub != null && !sub.isEmpty()) {
            TextView st = p.text(sub, 20, p.sub, Pal.REG);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = p.px(4);
            t.addView(st, lp);
        }
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return r;
    }

    private LinearLayout row(LinearLayout box, String title, String sub) {
        return row(box, title, sub, p.text);
    }

    /** Riga con interruttore a destra; tutta la riga si tocca. */
    private void toggleRow(LinearLayout box, String title, String sub, final String key, boolean def, final Runnable after) {
        boolean on = prefs().getBoolean(key, def);
        LinearLayout r = row(box, title, sub);
        final Pal.Toggle t = p.new Toggle(on);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(p.px(88), p.px(48));
        lp.leftMargin = p.px(24);
        r.addView(t, lp);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean nv = !t.on;
                prefs().edit().putBoolean(key, nv).apply();
                t.set(nv);
                Diag.event(SettingsActivity.this, "impostazioni: " + key + " = " + (nv ? "acceso" : "spento"));
                if (after != null) after.run();
            }
        });
    }

    private void addRight(LinearLayout r, View v, int leftMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = leftMargin;
        r.addView(v, lp);
    }

    // ============================================================================================ App

    private void secApp() {
        LinearLayout g = group(L.s(S.g_close_all));
        toggleRow(g, L.s(S.s_skip_system), L.s(S.s_skip_system_sub), "skip_system", true, null);
        row(g, L.s(S.s_protected), L.s(S.s_protected_sub));

        g = group(L.s(S.g_list));
        LinearLayout r = row(g, L.s(S.s_sort), null);
        final String sort = prefs().getString("sort", "ram");
        addRight(r, p.choice(L.s(S.s_sort_ram), !"name".equals(sort), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setPref("sort", "ram");
            }
        }), p.px(24));
        addRight(r, p.choice(L.s(S.s_sort_name), "name".equals(sort), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setPref("sort", "name");
            }
        }), p.px(12));
        toggleRow(g, L.s(S.s_show_bg), L.s(S.s_show_bg_sub), "show_bg", false, null);

        g = group(L.s(S.g_excluded));
        row(g, L.s(S.s_excl_hint), null, p.sub);
        PackageManager pm = getPackageManager();
        Tasks.invalidatePackages(); // elenco aggiornato, anche se hai appena installato un'app
        final List<String> pkgs = new ArrayList<String>(Tasks.launchablePackages(pm));
        final Map<String, String> labels = new HashMap<String, String>();
        final Set<String> sys = new java.util.HashSet<String>();
        List<String> keep = new ArrayList<String>();
        for (String pkg : pkgs) {
            if (Protect.isProtected(this, pkg)) continue;   // le app dell'auto sono già sempre protette
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                labels.put(pkg, ai.loadLabel(pm).toString());
                if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) sys.add(pkg);
            } catch (Exception ex) {
                labels.put(pkg, pkg);
            }
            keep.add(pkg);
        }
        Collections.sort(keep, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                boolean sa = sys.contains(a), sb = sys.contains(b);
                if (sa != sb) return sa ? 1 : -1; // prima le app installate dall'utente
                return labels.get(a).compareToIgnoreCase(labels.get(b));
            }
        });
        final Set<String> prot = Adb.protectedApps(this);
        for (final String pkg : keep) {
            LinearLayout rr = row(g, labels.get(pkg), pkg + (sys.contains(pkg) ? " · " + L.s(S.c_system) : ""));
            final Pal.Toggle t = p.new Toggle(prot.contains(pkg));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(p.px(88), p.px(48));
            lp.leftMargin = p.px(24);
            rr.addView(t, lp);
            rr.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    t.set(Adb.toggleProtected(SettingsActivity.this, pkg));
                }
            });
        }
    }

    private void setPref(String key, String value) {
        prefs().edit().putString(key, value).apply();
        Diag.event(this, "impostazioni: " + key + " = " + value);
        show(sec);
    }

    // ============================================================================================ Tasto al volante

    private void secKey() {
        LinearLayout g = group(L.s(S.g_key));
        String desc = prefs().getString("key_desc", null);
        String src = prefs().getString("key_src", null);
        String sub = desc == null ? L.s(S.s_key_none)
                : KeyHub.SRC_A11Y.equals(src) ? L.f(S.s_key_via_a11y, desc) : L.f(S.s_key_via_raw, desc);
        boolean officina = Officina.attiva(this);
        if (officina) row(g, L.s(S.off_key_note), null, p.sub);   // 1.5.4: in officina il tasto resta all'auto
        LinearLayout r = row(g, L.s(S.s_key_now), sub);
        if (!officina) addRight(r, p.filled(L.s(S.b_set_key), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Flows.learnKey(x, new Runnable() {
                    @Override
                    public void run() {
                        show(sec);
                    }
                });
            }
        }), p.px(24));
        if (desc != null) addRight(r, p.plain(L.s(S.b_remove), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                KeyHub.clear(SettingsActivity.this);
                KeyMonitorService.stop(SettingsActivity.this);
                Diag.event(SettingsActivity.this, "tasto: rimosso");
                toast(L.s(S.t_key_removed));
                show(sec);
            }
        }), p.px(12));
        toggleRow(g, L.s(S.s_key_long), L.s(S.s_key_long_sub), "key_long", false, null);
    }

    // ============================================================================================ Disinstalla app

    private void secUninstall() {
        LinearLayout g = group(L.s(S.g_uninstall));
        row(g, L.s(S.s_uninstall_note), null, p.sub);
        final PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = Uninstall.userApps(this);
        final Map<String, String> labels = new HashMap<String, String>();
        for (ApplicationInfo ai : apps) labels.put(ai.packageName, ai.loadLabel(pm).toString());
        Collections.sort(apps, new Comparator<ApplicationInfo>() {
            @Override
            public int compare(ApplicationInfo a, ApplicationInfo b) {
                return labels.get(a.packageName).compareToIgnoreCase(labels.get(b.packageName));
            }
        });
        if (apps.isEmpty()) row(g, L.s(S.u_none_mine), null, p.sub);
        for (ApplicationInfo ai : apps) {
            final String pkg = ai.packageName;
            LinearLayout r = row(g, labels.get(pkg), pkg);
            addRight(r, p.danger(L.s(S.b_uninstall), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Flows.askUninstall(x, pkg, labels.get(pkg));
                }
            }), p.px(24));
        }
    }

    // ============================================================================================ Aspetto e lingua

    private void secLook() {
        LinearLayout g = group(L.s(S.g_theme));
        if (Pal.fromLauncher(this)) {
            // 1.5.4, regola «Tema dal launcher»: decide MG4 Launcher; la scelta dell'app resta salvata ma si nasconde
            row(g, L.s(S.theme_launcher), null);
            secLookLang();
            return;
        }
        LinearLayout r = row(g, L.s(S.g_theme), L.s(S.s_theme_sub));
        String th = prefs().getString(Pal.THEME_PREF, "auto");
        String[] vals = {"auto", "day", "night"};
        int[] names = {S.theme_auto, S.theme_day, S.theme_night};
        for (int i = 0; i < vals.length; i++) {
            final String v = vals[i];
            addRight(r, p.choice(L.s(names[i]), v.equals(th), new View.OnClickListener() {
                @Override
                public void onClick(View w) {
                    prefs().edit().putString(Pal.THEME_PREF, v).apply();
                    Diag.event(SettingsActivity.this, "impostazioni: tema = " + v);
                    if (new Pal(SettingsActivity.this).day != p.day) applyTheme();
                    else show(sec);
                }
            }), p.px(i == 0 ? 24 : 12));
        }
        secLookLang();
    }

    private void secLookLang() {
        LinearLayout g = group(L.s(S.g_lang));
        String chosen = L.chosen(this);
        row(g, L.s(S.g_lang), L.f(S.s_lang_auto_sub, L.name(L.resolve(""))));
        // 9 scelte su due righe: Automatica + le 8 lingue, ognuna scritta nella sua lingua
        String[] codes = new String[L.CODES.length + 1];
        String[] labels = new String[codes.length];
        codes[0] = "";
        labels[0] = L.s(S.lang_auto);
        for (int i = 0; i < L.CODES.length; i++) {
            codes[i + 1] = L.CODES[i];
            labels[i + 1] = L.NAMES[i];
        }
        LinearLayout line = null;
        for (int i = 0; i < codes.length; i++) {
            if (i % 5 == 0) {
                line = new LinearLayout(this);
                line.setPadding(p.px(28), i == 0 ? 0 : p.px(12), p.px(28), p.px(i >= 5 ? 22 : 0));
                g.addView(line, new LinearLayout.LayoutParams(-1, -2));
            }
            final String cd = codes[i];
            TextView b = p.choice(labels[i], cd.equals(chosen), new View.OnClickListener() {
                @Override
                public void onClick(View w) {
                    if (cd.equals(L.chosen(SettingsActivity.this))) return;
                    L.save(SettingsActivity.this, cd);
                    Diag.event(SettingsActivity.this, "impostazioni: lingua = " + (cd.isEmpty() ? "automatica" : cd)
                            + " (in uso " + L.code() + ")");
                    recreate();   // tutta la pagina nella nuova lingua
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, p.px(60), 1);
            lp.leftMargin = i % 5 == 0 ? 0 : p.px(12);
            line.addView(b, lp);
        }
        for (int fill = codes.length % 5; fill != 0 && fill < 5; fill++) {   // allinea l'ultima riga
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1);
            lp.leftMargin = p.px(12);
            line.addView(new View(this), lp);
        }
    }

    // ============================================================================================ Sistema

    private void secSystem() {
        final boolean sysEd = Updater.isSystemEdition(this);
        secOfficina();
        LinearLayout g = group(L.s(S.g_mode));
        String mode = Diag.sp(this).getString("mode", "");
        if (SysPriv.available(this)) row(g, L.s(S.s_mode_system), L.s(S.s_mode_system_sub));
        else if ("completa (ADB)".equals(mode)) row(g, L.s(S.s_mode_adb), L.s(S.s_mode_adb_sub));
        else row(g, L.s(S.s_mode_base), L.s(S.s_mode_base_sub));
        row(g, L.s(S.s_edition), sysEd ? L.s(S.s_edition_system) : L.s(S.s_edition_normal));
        LinearLayout r = row(g, L.s(S.s_a11y), KeyService.running ? L.s(S.s_on) : L.s(S.s_off));
        if (!KeyService.running) addRight(r, p.filled(L.s(S.b_enable), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Flows.activateA11y(x, new Runnable() {
                    @Override
                    public void run() {
                        show(sec);
                    }
                });
            }
        }), p.px(24));
        if (!sysEd) {   // l'indirizzo ADB serve solo all'edizione normale
            LinearLayout ar = row(g, L.s(S.s_adb_addr), L.s(S.s_adb_addr_sub));
            final EditText host = edit(Adb.host(this), false);
            final EditText port = edit(String.valueOf(Adb.port(this)), true);
            ar.addView(host, new LinearLayout.LayoutParams(p.px(260), -2));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(p.px(120), -2);
            pp.leftMargin = p.px(12);
            ar.addView(port, pp);
            addRight(ar, p.plain(L.s(S.b_save), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int pt = 5555;
                    try {
                        pt = Integer.parseInt(port.getText().toString().trim());
                    } catch (NumberFormatException ignored) {
                    }
                    String h = host.getText().toString().trim();
                    prefs().edit().putString("host", h.isEmpty() ? "127.0.0.1" : h).putInt("port", pt).apply();
                    Adb.reset();
                    Diag.event(SettingsActivity.this, "impostazioni: indirizzo ADB cambiato");
                    toast(L.s(S.t_saved));
                }
            }), p.px(16));
        }

        g = group(L.s(S.g_updates));
        r = row(g, L.s(S.s_installed_ver), Updater.currentName(this));
        addRight(r, p.plain(L.s(S.b_check_now), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Flows.checkUpdates(x, true);
            }
        }), p.px(24));
        toggleRow(g, L.s(S.s_auto_check), L.s(S.s_auto_check_sub), "auto_update", true, null);
        toggleRow(g, L.s(S.s_auto_install), L.s(S.s_auto_install_sub), "auto_install", true, null);

        g = group(L.s(S.g_log));
        toggleRow(g, L.s(S.s_log_auto), L.s(S.s_log_auto_sub), LogSend.PREF_AUTO, true, null);
        String last = Diag.sp(this).getString("last_send", null);
        r = row(g, L.s(S.s_log_send), last == null ? L.s(S.s_log_never) : L.f(S.s_log_last, last));
        addRight(r, p.plain(L.s(S.b_send), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!LogSend.configured()) {
                    toast(L.s(S.t_log_off));
                    return;
                }
                toast(L.s(S.t_log_sending));
                Diag.eventQuiet(SettingsActivity.this, "log.invio: chiesto a mano");
                LogSend.send(SettingsActivity.this, "a-mano", new LogSend.Done() {
                    @Override
                    public void done(boolean ok, String why) {
                        toast(ok ? L.s(S.t_log_sent) : L.f(S.t_log_failed, why));
                        if (!isFinishing()) show(sec);
                    }
                });
            }
        }), p.px(24));

        // 1.5.3: voce Licenza (GPL-3.0 o successive), sopra «Disinstalla», tutto senza internet
        g = group(L.s(S.s_license));
        row(g, L.f(S.lic_copyright, L.s(S.app_name)), L.s(S.lic_free) + " " + L.s(S.lic_warranty));
        row(g, L.f(S.lic_source, License.SOURCE), L.s(S.lic_third));
        r = row(g, L.s(S.s_license), null);
        addRight(r, p.plain(L.s(S.b_license_read), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLicense();
            }
        }), p.px(24));

        g = group(null);
        r = row(g, L.s(S.s_uninstall_self), L.s(S.s_uninstall_self_sub), p.danger);
        addRight(r, p.danger(L.s(S.b_uninstall), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Flows.uninstallSelf(x);
            }
        }), p.px(24));
    }

    // ============================================================================================ Officina comune

    /** Giorni scelti per l'officina (1, 3 o 7), solo per questa pagina. */
    private int officinaGiorni = 1;
    private android.database.ContentObserver officinaObs;

    /**
     * 1.5.4, regola «Officina comune», uguale in tutte le app MG4: riquadro «Modalità officina (tutte le app MG4)».
     * Spenta: spiegazione, 1 / 3 / 7 giorni e «Attiva» (con conferma). Attiva: «Attiva fino al … alle …» e «Termina».
     * Senza permesso di scrivere la chiave: solo lo stato e «Apri MG4 Store», mai un errore in rosso.
     */
    private void secOfficina() {
        LinearLayout g = group(L.s(S.off_title));
        final boolean scrive = Officina.puoScrivere(this);
        if (!scrive) Diag.daily(this, "officina_noperm",
                "officina.comando: permesso di scrivere assente (edizione normale) · mostrati solo stato e «Apri MG4 Store»");
        if (Officina.attiva(this)) {
            long fine = Officina.fine(this);
            Date dd = new Date(fine);
            String giorno = new SimpleDateFormat("EEE d MMM", L.locale()).format(dd);
            String ora = new SimpleDateFormat("HH:mm", L.locale()).format(dd);
            LinearLayout r = row(g, L.f(S.off_until, giorno, ora), L.s(S.off_sub));
            if (scrive) {
                addRight(r, p.plain(L.s(S.off_end), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Officina.termina(SettingsActivity.this);
                        show(sec);
                    }
                }), p.px(24));
            } else {
                addStoreButton(r);
            }
            return;
        }
        LinearLayout r = row(g, L.s(S.off_off), L.s(S.off_sub));
        if (!scrive) {
            addStoreButton(r);
            return;
        }
        r = row(g, "", null);   // seconda riga: 1 / 3 / 7 giorni affiancati e «Attiva»
        int[] gg = {1, 3, 7};
        int[] names = {S.off_1d, S.off_3d, S.off_7d};
        for (int i = 0; i < gg.length; i++) {
            final int n = gg[i];
            addRight(r, p.choice(L.s(names[i]), n == officinaGiorni, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    officinaGiorni = n;
                    show(sec);
                }
            }), p.px(i == 0 ? 24 : 12));
        }
        addRight(r, p.filled(L.s(S.off_on), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final int n = officinaGiorni;
                long fine = Regole.officinaFineDopo(System.currentTimeMillis(), n);
                Date dd = new Date(fine);
                String quando = L.f(S.off_until_short, new SimpleDateFormat("EEE d MMM", L.locale()).format(dd),
                        new SimpleDateFormat("HH:mm", L.locale()).format(dd));
                String body = quando + "\n\n•  " + L.s(S.off_c1) + "\n•  " + L.s(S.off_c2) + "\n•  " + L.s(S.off_c3)
                        + "\n•  " + L.s(S.off_c4);
                Dlg.ask(SettingsActivity.this, p, L.s(S.off_confirm_title), body, L.s(S.off_on), false, new Runnable() {
                    @Override
                    public void run() {
                        if (!Officina.accendi(SettingsActivity.this, n)) toast(L.s(S.off_cant));
                        show(sec);
                    }
                }, L.s(S.b_cancel), null);
            }
        }), p.px(24));
    }

    private void addStoreButton(LinearLayout r) {
        addRight(r, p.plain(L.s(S.off_open_store), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Diag.event(SettingsActivity.this, "officina.comando: senza permesso di scrivere · apro MG4 Store");
                if (!Officina.apriStore(SettingsActivity.this)) toast(L.s(S.off_no_store));
            }
        }), p.px(24));
    }

    private EditText edit(String value, boolean number) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setSingleLine(true);
        e.setTextColor(p.text);
        e.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, p.px(24));
        e.setBackground(p.round(p.panel, 14));
        e.setPadding(p.px(16), p.px(12), p.px(16), p.px(12));
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        return e;
    }
}
