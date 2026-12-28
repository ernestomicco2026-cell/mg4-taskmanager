// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Activity;
import android.app.UiModeManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Grafica MG4 (1.5): palette fissa da ui/Theme.java del launcher SWI68 (la stessa di MG4 Energia, Clima e Browser),
 * nessun colore nuovo. Tema giorno/notte: quello applicato dal launcher MG4 (SWI68/SWI133 UiModeManager, SWI69/SWI132
 * Settings.System SKIN_THEME_CONFIG: 0 = scuro, 1 = chiaro), oppure scelto a mano in Impostazioni → Aspetto e lingua.
 * Misure in px della schermata di progetto 1920×720, riportate allo schermo vero con px().
 */
final class Pal {
    static final String THEME_PREF = "theme";   // "auto" (predefinito), "day", "night"
    static final String SKIN_KEY = "SKIN_THEME_CONFIG";

    static final Typeface REG = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);

    final boolean day;
    final int bg, panel, chip, track, text, sub, glow, shadow, battery, warm, warmBg, overlay;
    /** 1.5.4: rosso di «Disinstalla» (DANGER E5484D del launcher), uguale di giorno e di notte. */
    final int danger = 0xFFE5484D;
    private final float scale;
    private final Context c;
    /** Fonte del tema, per il log. */
    final String source;

    Pal(Context c) {
        this.c = c;
        String[] src = new String[1];
        day = isDay(c, src);
        source = src[0];
        if (day) {
            bg = 0xFFE6E8EB; panel = 0xFFFFFFFF; chip = 0xFFF1F3F5; track = 0xFFE1E4E8; text = 0xFF111318; sub = 0xFF555C66;
            glow = 0xFFC9D3E0; overlay = 0xEBFFFFFF; shadow = 0x1A000000; battery = 0xFF1E9E5A; warm = 0xFFFF7A3D; warmBg = 0xFFFFF1EA;
        } else {
            bg = 0xFF0A0B0D; panel = 0xFF15171B; chip = 0xFF1E2126; track = 0xFF262A30; text = 0xFFF2F3F5; sub = 0xFF9BA1A9;
            glow = 0xFF1F2A3A; overlay = 0xEB15171B; shadow = 0x8C000000; battery = 0xFF34C77B; warm = 0xFFFF7A3D; warmBg = 0xFF2E241F;
        }
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        float sx = dm.widthPixels / 1920f, sy = dm.heightPixels / 720f;
        float s = Math.min(sx, sy);
        scale = s > 0.2f ? s : 1f;
    }

    // ------------------------------------------------------------------------------------------------ tema

    /** 1.5.4: valore di Settings.Global «mg4_tema» scritto da MG4 Launcher ("" se assente o non leggibile). */
    static String launcherKey(Context c) {
        try {
            String v = Settings.Global.getString(c.getContentResolver(), Regole.TEMA_CHIAVE);
            return v == null ? "" : v;
        } catch (Throwable e) {
            return "";
        }
    }

    /** 1.5.4: true se il tema lo decide MG4 Launcher (la scelta dell'app si nasconde, ma resta salvata). */
    static boolean fromLauncher(Context c) {
        return Regole.temaDalLauncher(launcherKey(c));
    }

    /**
     * true = giorno. src[0] riceve la fonte (per il log). 1.5.4, regola «Tema dal launcher»: se «mg4_tema» vale
     * «giorno» o «notte» decide MG4 Launcher; altrimenti la scelta dell'app (giorno/notte) e infine il tema del
     * sistema (UiModeManager su SWI68/SWI133, SKIN_THEME_CONFIG su SWI69/SWI132, uiMode di Android).
     */
    static boolean isDay(Context c, String[] src) {
        String key = launcherKey(c);
        String pref = Adb.prefs(c).getString(THEME_PREF, "auto");
        int n = Regole.temaDalLauncher(key) || "day".equals(pref) || "night".equals(pref) ? -1 : systemNight(c);
        boolean ui = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        int[] t = Regole.tema(key, pref, n, ui);
        boolean day = t[0] == 1;
        String g = day ? "giorno" : "notte";
        if (t[1] == Regole.FONTE_LAUNCHER) src[0] = "MG4 Launcher, mg4_tema (" + g + ")";
        else if (t[1] == Regole.FONTE_APP) src[0] = "scelto a mano (" + g + ")";
        else if (n >= 0) src[0] = (Model.saic(c) ? "UiModeManager" : SKIN_KEY) + " (" + g + ")";
        else src[0] = "configurazione di Android (" + g + ")";
        return day;
    }

    /** Fonte breve per il log tema.cambio: launcher, sistema o scelta dell'app. */
    static String sourceShort(Context c) {
        String key = launcherKey(c);
        String pref = Adb.prefs(c).getString(THEME_PREF, "auto");
        return Regole.nomeFonte(Regole.tema(key, pref, 0, false)[1]);
    }

    /** Ultimo cambio della chiave «mg4_tema» (uptime ms), per misurare il ritardo nel log. */
    static volatile long keyChangedAt;
    private static volatile boolean globalObserver;

    /**
     * 1.5.3 + 1.5.4: avvisa quando il tema cambia: «mg4_tema» di MG4 Launcher (Settings.Global) e, su SWI69/SWI132,
     * Settings.System SKIN_THEME_CONFIG; su SWI68/SWI133 il cambio di sistema arriva come cambio di configurazione
     * (uiMode). null se non si può osservare: nessun errore.
     */
    static android.database.ContentObserver watchTheme(Context c, final Runnable changed) {
        try {
            android.database.ContentObserver o = new android.database.ContentObserver(new android.os.Handler(android.os.Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    changed.run();
                }
            };
            c.getContentResolver().registerContentObserver(Settings.System.getUriFor(SKIN_KEY), false, o);
            c.getContentResolver().registerContentObserver(Settings.Global.getUriFor(Regole.TEMA_CHIAVE), false, o);
            return o;
        } catch (Throwable e) {
            return null;
        }
    }

    /**
     * 1.5.4: osservatore di «mg4_tema» per tutta la vita del processo (da App.onCreate): segna l'ora del cambio e,
     * se nessuna schermata è aperta a ridisegnarsi, scrive lui la riga tema.cambio.
     */
    static void osservaTema(final Context c) {
        final Context app = c.getApplicationContext();
        try {
            final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
            android.database.ContentObserver o = new android.database.ContentObserver(h) {
                @Override
                public void onChange(boolean selfChange) {
                    keyChangedAt = android.os.SystemClock.uptimeMillis();
                    h.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            noteTheme(app, -1);   // se una schermata l'ha già scritta, qui non succede niente
                        }
                    }, 1500);
                }
            };
            app.getContentResolver().registerContentObserver(Settings.Global.getUriFor(Regole.TEMA_CHIAVE), false, o);
            globalObserver = true;
        } catch (Throwable e) {
            globalObserver = false;
        }
        noteTheme(app, -1);
    }

    static boolean observerOn() {
        return globalObserver;
    }

    /**
     * 1.5.4: riga «tema.cambio = giorno|notte · fonte … · N ms dopo il cambio della chiave», solo quando cambia
     * (tema o fonte). ms &lt; 0 = nessuna schermata aperta (si scrive solo il tema).
     */
    static synchronized void noteTheme(Context c, long ms) {
        String[] src = new String[1];
        boolean day = isDay(c, src);
        String now = (day ? "giorno" : "notte") + " · fonte " + sourceShort(c);
        String before = Diag.sp(c).getString("tema_ultimo", "");
        if (now.equals(before)) return;
        Diag.sp(c).edit().putString("tema_ultimo", now).apply();
        if (before.isEmpty()) return;   // prima lettura dopo l'installazione: nessun cambio da scrivere
        boolean fromKey = keyChangedAt > 0 && android.os.SystemClock.uptimeMillis() - keyChangedAt < 10_000;
        Diag.event(c, "tema.cambio = " + now + (fromKey && ms >= 0 ? " · " + ms + " ms dopo il cambio della chiave"
                : fromKey ? " · nessuna schermata aperta" : ""));
    }

    /** Ms dal cambio della chiave «mg4_tema» (0 se il cambio non viene dalla chiave). */
    static long msSinceKey() {
        long k = keyChangedAt;
        return k > 0 ? Math.max(0, android.os.SystemClock.uptimeMillis() - k) : 0;
    }

    static void unwatchTheme(Context c, android.database.ContentObserver o) {
        try {
            c.getContentResolver().unregisterContentObserver(o);
        } catch (Throwable ignored) {
        }
    }

    /** Tema scritto nel sistema dal launcher MG4: 1 = notte, 0 = giorno, -1 = non c'è. */
    static int systemNight(Context c) {
        if (Model.saic(c)) {   // SWI68 / SWI133
            try {
                UiModeManager um = (UiModeManager) c.getSystemService(Context.UI_MODE_SERVICE);
                int m = um.getNightMode();
                return m == UiModeManager.MODE_NIGHT_YES ? 1 : m == UiModeManager.MODE_NIGHT_NO ? 0 : -1;
            } catch (Throwable e) {
                return -1;
            }
        }
        try {   // SWI69 / SWI132
            int v = Settings.System.getInt(c.getContentResolver(), SKIN_KEY, -1);
            return v == 0 ? 1 : v == 1 ? 0 : -1;
        } catch (Throwable e) {
            return -1;
        }
    }

    /** Sfondo della finestra e colore delle barre di sistema come la palette. */
    void applyWindow(Activity a) {
        a.getWindow().getDecorView().setBackgroundColor(bg);
        try {
            a.getWindow().setStatusBarColor(bg);
            a.getWindow().setNavigationBarColor(bg);
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------------------------------------ misure

    /** Misura della schermata di progetto 1920×720 → pixel veri. */
    int px(float design) {
        return Math.round(design * scale);
    }

    // ------------------------------------------------------------------------------------------------ elementi

    GradientDrawable round(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(px(radius));
        return g;
    }

    TextView text(String s, float size, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Testo su una riga, tagliato con … se non ci sta. */
    TextView line(String s, float size, int color, Typeface tf) {
        TextView t = text(s, size, color, tf);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    /** Bottone pieno (azione principale): fondo colore del testo, scritta colore del riquadro. */
    TextView filled(String s, View.OnClickListener l) {
        return pill(s, text, panel, l);
    }

    /** Bottone normale: fondo chip, scritta testo. */
    TextView plain(String s, View.OnClickListener l) {
        return pill(s, chip, text, l);
    }

    /** Bottone di pericolo (Disinstalla, Chiudi tutto): fondo chip, scritta calda. */
    TextView danger(String s, View.OnClickListener l) {
        return pill(s, chip, danger, l);   // 1.5.4: rosso, regola comune (prima arancio)
    }

    /** «Chiudi» delle schede: arancio come prima (il rosso è solo per «Disinstalla»). */
    TextView warmPill(String s, View.OnClickListener l) {
        return pill(s, chip, warm, l);
    }

    private TextView pill(String s, int fill, int fg, View.OnClickListener l) {
        TextView t = text(s, 26, fg, MED);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setBackground(round(fill, 36));
        t.setPadding(px(30), 0, px(30), 0);
        t.setMinWidth(px(150));
        t.setMinHeight(px(72));
        t.setOnClickListener(l);
        return t;
    }

    /** Bottone di scelta (impostazioni): scelto = pieno colore del testo, gli altri del colore del riquadro. */
    TextView choice(String s, boolean selected, View.OnClickListener l) {
        TextView t = text(s, 24, selected ? panel : text, REG);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setBackground(round(selected ? text : panel, 14));
        t.setPadding(px(22), 0, px(22), 0);
        t.setMinWidth(px(120));
        t.setMinHeight(px(60));
        t.setOnClickListener(l);
        return t;
    }

    /*
     * 1.5.3, regola comune MG4 del 19/12 (X e ingranaggio):
     * - TASTO GRANDE (schermata principale): riquadro 72×72, angoli 22, fondo chip; X di MG4 Clima (ic_close,
     *   riquadro 40, tratto 4.5) disegnata 54×40 al centro; ingranaggio ic_gear del launcher SWI68 (riquadro 24,
     *   tratto 1.8) disegnato 40×40 al centro; tutti e due color «sub».
     * - TASTO PICCOLO (impostazioni e finestre sopra): la X del launcher SWI68, cerchio 64 fondo chip, ic_close
     *   (riquadro 24, tratto 1.8) da 30 al centro, color «text».
     * Disegnati sul Canvas con gli stessi tracciati e le stesse trasformazioni dei vettori (setBounds come Clima).
     */
    static final int BIG = 72, BIG_R = 22, SMALL = 64;

    /** X grande della schermata principale (72×72). */
    View closeBig(String descr, View.OnClickListener l) {
        return new Glyph(Glyph.BIG_CLOSE, descr, l);
    }

    /** Ingranaggio grande della schermata principale (72×72). */
    View gearBig(String descr, View.OnClickListener l) {
        return new Glyph(Glyph.BIG_GEAR, descr, l);
    }

    /** X piccola delle impostazioni e delle finestre sopra la schermata (cerchio 64). */
    View closeX(String descr, View.OnClickListener l) {
        return new Glyph(Glyph.SMALL_CLOSE, descr, l);
    }

    final class Glyph extends View {
        static final int SMALL_CLOSE = 0, BIG_CLOSE = 1, BIG_GEAR = 2;
        final int kind;
        /** Colore del disegno (per verifica.tasti). */
        final int ink;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();

        Glyph(int kind, String descr, View.OnClickListener l) {
            super(c);
            this.kind = kind;
            setContentDescription(descr);   // invariata: la usano l'accessibilità e MG4 Collaudo
            setOnClickListener(l);
            setClickable(true);
            boolean big = kind != SMALL_CLOSE;
            setBackground(big ? round(chip, BIG_R) : round(chip, SMALL / 2));
            ink = big ? sub : text;
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setColor(ink);
            setMinimumWidth(px(big ? BIG : SMALL));
            setMinimumHeight(px(big ? BIG : SMALL));
        }

        /** Misura di progetto del tasto (72 o 64). */
        int design() {
            return kind == SMALL_CLOSE ? SMALL : BIG;
        }

        @Override
        public void setPressed(boolean pressed) {
            super.setPressed(pressed);
            setAlpha(pressed ? 0.7f : 1f);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float k = Math.min(getWidth(), getHeight()) / (float) design();   // px per unità di progetto
            path.reset();
            if (kind == BIG_CLOSE) {
                // ic_close di Clima: M11,11 L29,29 M29,11 L11,29 nel riquadro 40, con i limiti 54×40 a (9, 16)
                float ox = 9 * k, oy = 16 * k, sx = 54f / 40f * k, sy = k;
                stroke.setStrokeWidth(4.5f * Math.min(sx, sy));
                path.moveTo(ox + 11 * sx, oy + 11 * sy);
                path.lineTo(ox + 29 * sx, oy + 29 * sy);
                path.moveTo(ox + 29 * sx, oy + 11 * sy);
                path.lineTo(ox + 11 * sx, oy + 29 * sy);
                cv.drawPath(path, stroke);
            } else if (kind == BIG_GEAR) {
                // ic_gear del launcher: riquadro 24 disegnato 40×40 al centro del 72
                float o = 16 * k, u = 40f / 24f * k;
                stroke.setStrokeWidth(1.8f * u);
                gear(cv, o, o, u);
            } else {
                // ic_close del launcher: M6,6 L18,18 M18,6 L6,18 nel riquadro 24, icona 30 al centro del 64
                float o = 17 * k, u = 30f / 24f * k;
                stroke.setStrokeWidth(1.8f * u);
                path.moveTo(o + 6 * u, o + 6 * u);
                path.lineTo(o + 18 * u, o + 18 * u);
                path.moveTo(o + 18 * u, o + 6 * u);
                path.lineTo(o + 6 * u, o + 18 * u);
                cv.drawPath(path, stroke);
            }
        }

        private void gear(Canvas cv, float ox, float oy, float u) {
            for (int i = 0; i < GEAR_PTS.length; i += 2) {
                float x = ox + GEAR_PTS[i] * u, y = oy + GEAR_PTS[i + 1] * u;
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            path.close();
            cv.drawPath(path, stroke);
            cv.drawCircle(ox + 12 * u, oy + 12 * u, 3.4f * u, stroke);
        }
    }

    /** Contorno dell'ingranaggio, punti del pathData di ic_gear.xml del launcher SWI68. */
    private static final float[] GEAR_PTS = {
            10.14f, 4.53f, 10.31f, 1.84f, 13.69f, 1.84f, 13.86f, 4.53f, 15.97f, 5.40f, 17.99f, 3.62f, 20.38f, 6.01f,
            18.60f, 8.03f, 19.47f, 10.14f, 22.16f, 10.31f, 22.16f, 13.69f, 19.47f, 13.86f, 18.60f, 15.97f, 20.38f, 17.99f,
            17.99f, 20.38f, 15.97f, 18.60f, 13.86f, 19.47f, 13.69f, 22.16f, 10.31f, 22.16f, 10.14f, 19.47f, 8.03f, 18.60f,
            6.01f, 20.38f, 3.62f, 17.99f, 5.40f, 15.97f, 4.53f, 13.86f, 1.84f, 13.69f, 1.84f, 10.31f, 4.53f, 10.14f,
            5.40f, 8.03f, 3.62f, 6.01f, 6.01f, 3.62f, 8.03f, 5.40f};

    LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    /** Interruttore come nelle impostazioni del launcher MG4 (88×48, a destra delle voci). */
    final class Toggle extends View {
        boolean on, enabled = true;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        Toggle(boolean on) {
            super(c);
            this.on = on;
            setMinimumWidth(px(88));
            setMinimumHeight(px(48));
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(px(88), px(48));
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            p.setColor(on ? (enabled ? text : sub) : track);
            r.set(0, 0, w, h);
            cv.drawRoundRect(r, h / 2, h / 2, p);
            p.setColor(on ? panel : 0xFFFFFFFF);
            float rad = h * 19f / 48f;
            cv.drawCircle(on ? w - h / 2 : h / 2, h / 2, rad, p);
        }

        void set(boolean v) {
            on = v;
            invalidate();
        }
    }
}
