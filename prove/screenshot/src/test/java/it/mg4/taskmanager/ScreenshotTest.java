// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowPackageManager;

/**
 * Screenshot Robolectric della 1.5.4, giorno e notte, con le risorse vere dell'APK (../../MG4-TaskManager.apk) e
 * valori di esempio: schermata principale, le 5 sezioni delle impostazioni, «Il tema segue MG4 Launcher»
 * (Settings.Global «mg4_tema»), il riquadro dell'officina comune spento e acceso, la conferma dell'officina e la
 * finestra Novità. Le icone delle app MG4 sono quelle del repository Store (cartella icone/).
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 29, qualifiers = "it-rIT-w1920dp-h720dp-land-mdpi")
public class ScreenshotTest {
    private static final File OUT = new File(System.getProperty("out.dir", "out"));
    private static final File ICO = new File("icone");
    private static final String V = "1.5.4";

    @Test public void giorno() throws Exception { shots("day", "giorno"); }
    @Test public void notte() throws Exception { shots("night", "notte"); }

    /**
     * Prove dal vivo: il tema cambia con «mg4_tema» sulla schermata aperta senza riaprirla, l'officina si accende e si
     * spegne seguendo la chiave, le righe verifica.* si calcolano senza errori.
     */
    @Test
    public void dalVivo() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        android.content.ContentResolver cr = app.getContentResolver();
        android.provider.Settings.Global.putString(cr, Regole.TEMA_CHIAVE, "notte");
        Adb.prefs(app).edit().putString(Pal.THEME_PREF, "day").apply();   // la scelta dell'app resta salvata
        org.robolectric.android.controller.ActivityController<MainActivity> mc = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity main = mc.get();
        ShadowLooper.idleMainLooper();
        Field pf = MainActivity.class.getDeclaredField("p");
        pf.setAccessible(true);
        org.junit.Assert.assertFalse("notte dal launcher", ((Pal) pf.get(main)).day);
        android.provider.Settings.Global.putString(cr, Regole.TEMA_CHIAVE, "giorno");
        ShadowLooper.idleMainLooper();
        org.junit.Assert.assertSame("stessa schermata, niente recreate", main, mc.get());
        org.junit.Assert.assertTrue("giorno dal launcher", ((Pal) pf.get(main)).day);
        org.junit.Assert.assertEquals("scelta dell'app non cancellata", "day", Adb.prefs(app).getString(Pal.THEME_PREF, ""));
        android.provider.Settings.Global.putString(cr, Regole.TEMA_CHIAVE, "");
        ShadowLooper.idleMainLooper();
        org.junit.Assert.assertTrue("senza launcher torna la scelta dell'app (giorno)", ((Pal) pf.get(main)).day);

        android.provider.Settings.Global.putString(cr, Regole.OFFICINA_FINO, String.valueOf(System.currentTimeMillis() + 3600_000L));
        ShadowLooper.idleMainLooper();
        Officina.applica(app, "prova");
        org.junit.Assert.assertTrue("officina accesa", Officina.on);
        android.provider.Settings.Global.putString(cr, Regole.OFFICINA_FINO, "0");
        ShadowLooper.idleMainLooper();
        Officina.applica(app, "prova");
        org.junit.Assert.assertFalse("officina spenta", Officina.on);
        String v = Verifiche.all(app);
        System.out.println(v);
        System.out.println(Diag.text(app));
    }

    private void shots(String theme, String name) throws Exception {
        OUT.mkdirs();
        Context app = RuntimeEnvironment.getApplication();
        // MG4 Launcher decide il tema: «mg4_tema» = giorno / notte (la scelta dell'app resta «auto» e si nasconde)
        android.provider.Settings.Global.putString(app.getContentResolver(), Regole.TEMA_CHIAVE, "day".equals(theme) ? "giorno" : "notte");
        android.provider.Settings.Global.putString(app.getContentResolver(), Regole.OFFICINA_FINO, "0");
        Adb.prefs(app).edit().putString(Pal.THEME_PREF, "auto").putString(L.PREF, "it")
                .putString("key_src", KeyHub.SRC_A11Y).putString("key_id", "a11y:231")
                .putString("key_desc", "KEYCODE_VOICE_ASSIST").apply();
        ((org.robolectric.shadows.ShadowApplication) Shadow.extract(app)).grantPermissions(
                "android.permission.FORCE_STOP_PACKAGES", "android.permission.DELETE_PACKAGES",
                "android.permission.WRITE_SECURE_SETTINGS");
        KeyService.running = true;
        // edizione di sistema: stessa firma del pacchetto «android» (come l'APK firmato con la chiave platform)
        ShadowPackageManager spm = (ShadowPackageManager) Shadow.extract(app.getPackageManager());
        android.content.pm.Signature[] firma = {new android.content.pm.Signature("0102030405")};
        PackageInfo sys = new PackageInfo();
        sys.packageName = "android";
        sys.signatures = firma;
        sys.applicationInfo = new ApplicationInfo();
        sys.applicationInfo.packageName = "android";
        sys.applicationInfo.flags = ApplicationInfo.FLAG_SYSTEM;
        spm.installPackage(sys);
        PackageInfo me = spm.getInternalMutablePackageInfo(app.getPackageName());
        if (me != null) me.signatures = firma;
        install(app, "com.esempio.musica", "Musica");
        install(app, "com.esempio.podcast", "Podcast");
        install(app, "com.esempio.meteo", "Meteo");
        install(app, "com.esempio.navigatore", "Navigatore offline");
        List<Tasks.Entry> l = seed(app);

        Activity main = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        Thread.sleep(1500);
        ShadowLooper.idleMainLooper();
        set(main, "current", l);
        set(main, "mode", Tasks.Result.SYSTEM);
        set(main, "adbMode", true);
        java.lang.reflect.Method r = MainActivity.class.getDeclaredMethod("render");
        r.setAccessible(true);
        r.invoke(main);
        ShadowLooper.idleMainLooper();
        save(main, "principale-" + V + "-" + name);
        // finestra Novità (come dopo l'aggiornamento)
        Field pf = MainActivity.class.getDeclaredField("p");
        pf.setAccessible(true);
        Dlg.news(main, (Pal) pf.get(main), L.f(S.news_title, V), "•  " + L.s(S.news_154_1) + "\n•  " + L.s(S.news_154_2), L.s(S.b_ok));
        ShadowLooper.idleMainLooper();
        saveDialog(main, "novita-" + V + "-" + name);
        android.app.Dialog nd = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        if (nd != null) nd.dismiss();

        String[] nomi = {"app", "tasto", "disinstalla", "aspetto", "sistema"};
        for (int sec = 0; sec < 5; sec++) {
            Intent i = new Intent(app, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_SECTION, sec);
            Activity s = Robolectric.buildActivity(SettingsActivity.class, i).setup().get();
            ShadowLooper.idleMainLooper();
            save(s, "impostazioni-" + nomi[sec] + "-" + V + "-" + name);
            if (sec == 4) {
                Field f = SettingsActivity.class.getDeclaredField("scroll");
                f.setAccessible(true);
                ((android.widget.ScrollView) f.get(s)).scrollTo(0, 100000);
                save(s, "impostazioni-sistema-fondo-" + V + "-" + name);
                ((android.widget.ScrollView) f.get(s)).scrollTo(0, 0);
                // conferma dell'officina: tocco su «Attiva»
                View on = find(s.getWindow().getDecorView(), L.s(S.off_on));
                if (on != null) {
                    on.performClick();
                    ShadowLooper.idleMainLooper();
                    saveDialog(s, "officina-conferma-" + V + "-" + name);
                    android.app.Dialog d = org.robolectric.shadows.ShadowDialog.getLatestDialog();
                    if (d != null) d.dismiss();
                }
                // officina accesa (fino a fra 3 giorni, alle 18:30)
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.add(java.util.Calendar.DAY_OF_YEAR, 3);
                cal.set(java.util.Calendar.HOUR_OF_DAY, 18);
                cal.set(java.util.Calendar.MINUTE, 30);
                android.provider.Settings.Global.putString(app.getContentResolver(), Regole.OFFICINA_FINO, String.valueOf(cal.getTimeInMillis()));
                Officina.applica(app, "prova");
                Activity s2 = Robolectric.buildActivity(SettingsActivity.class, i).setup().get();
                ShadowLooper.idleMainLooper();
                save(s2, "impostazioni-sistema-officina-" + V + "-" + name);
                Intent ik = new Intent(app, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_SECTION, 1);
                Activity s3 = Robolectric.buildActivity(SettingsActivity.class, ik).setup().get();
                ShadowLooper.idleMainLooper();
                save(s3, "impostazioni-tasto-officina-" + V + "-" + name);
                android.provider.Settings.Global.putString(app.getContentResolver(), Regole.OFFICINA_FINO, "0");
                Officina.applica(app, "prova");
            }
        }
    }

    private static void install(Context c, String pkg, String label) {
        PackageInfo pi = new PackageInfo();
        pi.packageName = pkg;
        pi.versionName = "1.0";
        ApplicationInfo ai = new ApplicationInfo();
        ai.packageName = pkg;
        ai.nonLocalizedLabel = label;
        ai.flags = 0;
        pi.applicationInfo = ai;
        ((ShadowPackageManager) Shadow.extract(c.getPackageManager())).installPackage(pi);
    }

    private static Drawable png(Context c, String n) {
        Bitmap b = BitmapFactory.decodeFile(new File(ICO, n + ".png").getAbsolutePath());
        return new BitmapDrawable(c.getResources(), b);
    }

    /** Icona di esempio per le app non MG4: quadrato arrotondato con una lettera. */
    private static Drawable letter(Context c, String s, int color) {
        Bitmap b = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        cv.drawRoundRect(new RectF(0, 0, 144, 144), 32, 32, p);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(72);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        cv.drawText(s, 72, 98, p);
        return new BitmapDrawable(c.getResources(), b);
    }

    private static List<Tasks.Entry> seed(Context c) throws Exception {
        List<Tasks.Entry> l = new ArrayList<Tasks.Entry>();
        l.add(e("com.mg4.energy", "MG4 Energia", png(c, "energy"), png(c, "energy-giorno"), 142_000, true));
        l.add(e("com.esempio.musica", "Musica", letter(c, "M", 0xFF3E7BD6), null, 120_000, false));
        l.add(e("com.mg4.browser", "MG4 Browser", png(c, "browser"), png(c, "browser-giorno"), 318_000, false));
        l.add(e("com.mg4.clima", "MG4 Clima", png(c, "clima"), png(c, "clima-giorno"), 74_000, false));
        l.add(e("com.esempio.podcast", "Podcast", letter(c, "P", 0xFF8E5BD0), null, 88_000, false));
        l.add(e("com.esempio.meteo", "Meteo", letter(c, "T", 0xFF2FA88A), null, 41_000, false));
        for (String f : new String[]{"lastEntries"}) {
            Field x = MainActivity.class.getDeclaredField(f);
            x.setAccessible(true);
            x.set(null, l);
        }
        Field m = MainActivity.class.getDeclaredField("lastMode");
        m.setAccessible(true);
        m.set(null, Tasks.Result.SYSTEM);
        return l;
    }

    private static Tasks.Entry e(String pkg, String label, Drawable icon, Drawable day, long kb, boolean fg) {
        Tasks.Entry e = new Tasks.Entry();
        e.pkg = pkg; e.label = label; e.icon = icon; e.iconDay = day; e.rssKb = kb;
        e.processes = 1; e.launchable = true; e.foreground = fg;
        return e;
    }

    private static void set(Object o, String f, Object v) throws Exception {
        Field x = MainActivity.class.getDeclaredField(f);
        x.setAccessible(true);
        x.set(o, v);
    }

    /** Prima vista con quel testo (per toccare un tasto). */
    private static View find(View v, String text) {
        if (v instanceof android.widget.TextView && text.contentEquals(((android.widget.TextView) v).getText())) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = find(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    /** Schermata sotto, scurita come fa Android, e la finestra aperta al centro. */
    private static void saveDialog(Activity a, String name) throws Exception {
        android.app.Dialog d = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        if (d == null || d.getWindow() == null) {
            System.out.println("nessuna finestra per " + name);
            return;
        }
        Bitmap b = draw(a.getWindow().getDecorView(), 1920, 720, true);
        Canvas cv = new Canvas(b);
        cv.drawColor(0x99000000);
        View dv = d.getWindow().getDecorView();
        int w = d.getWindow().getAttributes().width > 0 ? d.getWindow().getAttributes().width : 1100;
        dv.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(680, View.MeasureSpec.AT_MOST));
        dv.layout(0, 0, dv.getMeasuredWidth(), dv.getMeasuredHeight());
        cv.save();
        cv.translate((1920 - dv.getMeasuredWidth()) / 2f, (720 - dv.getMeasuredHeight()) / 2f);
        dv.draw(cv);
        cv.restore();
        write(b, name);
    }

    private static Bitmap draw(View v, int w, int h, boolean relayout) {
        if (relayout) {
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
        }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    private static void write(Bitmap b, String name) throws Exception {
        FileOutputStream o = new FileOutputStream(new File(OUT, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("scritto " + name + ".png");
    }

    private static void save(Activity a, String name) throws Exception {
        View v = a.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, 1920, 720);
        Bitmap b = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(OUT, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("scritto " + name + ".png");
    }
}
