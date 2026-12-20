// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Screenshot 1920×720 della schermata principale e delle impostazioni (Sistema), giorno e notte, con le risorse vere
 * dell'APK. Scrive anche le righe verifica.tasti / verifica.icone / verifica.licenza calcolate dall'app.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 29, qualifiers = "w1920dp-h720dp-land-mdpi")
public class ScreenshotTest {
    private static final File OUT = new File(System.getProperty("out.dir", "out"));

    @Test
    public void giorno() throws Exception {
        shots("day", "giorno");
    }

    @Test
    public void notte() throws Exception {
        shots("night", "notte");
    }

    @SuppressWarnings("unchecked")
    private void shots(String theme, String name) throws Exception {
        OUT.mkdirs();
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        Adb.prefs(app).edit().putString(Pal.THEME_PREF, theme).putString(L.PREF, "it").apply();
        seedList(app);
        seeded = (List<Tasks.Entry>) get(null, "lastEntries");

        Activity main = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        Thread.sleep(1500);   // la lettura vera delle app (vuota in Robolectric) finisce sul suo thread
        ShadowLooper.idleMainLooper();
        show(main, seeded);   // poi l'elenco finto, come se fosse in modalità sistema
        save(main, "principale-" + name);
        System.out.println("[" + name + "] verifica.tasti: " + Verifiche.tasti);
        System.out.println("[" + name + "] verifica.icone: " + Verifiche.icone);
        System.out.println("[" + name + "] verifica.licenza: " + Verifiche.licenza(app));

        for (int sec : new int[]{0, 4}) {
            Intent i = new Intent(app, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_SECTION, sec);
            Activity s = Robolectric.buildActivity(SettingsActivity.class, i).setup().get();
            ShadowLooper.idleMainLooper();
            save(s, "impostazioni-" + (sec == 0 ? "app" : "sistema") + "-" + name);
            if (sec == 4) {   // in fondo a Sistema: voce Licenza sopra «Disinstalla», poi il testo completo
                Field f = SettingsActivity.class.getDeclaredField("scroll");
                f.setAccessible(true);
                android.widget.ScrollView sv = (android.widget.ScrollView) f.get(s);
                sv.scrollTo(0, 100000);
                save(s, "impostazioni-licenza-" + name);
                java.lang.reflect.Method m = SettingsActivity.class.getDeclaredMethod("showLicense");
                m.setAccessible(true);
                m.invoke(s);
                ShadowLooper.idleMainLooper();
                save(s, "licenza-testo-" + name);
            }
        }
    }

    private List<Tasks.Entry> seeded;

    private static Object get(Object o, String f) throws Exception {
        Field x = MainActivity.class.getDeclaredField(f);
        x.setAccessible(true);
        return x.get(o);
    }

    private static void set(Object o, String f, Object v) throws Exception {
        Field x = MainActivity.class.getDeclaredField(f);
        x.setAccessible(true);
        x.set(o, v);
    }

    private static void show(Activity a, List<Tasks.Entry> l) throws Exception {
        set(a, "current", l);
        set(a, "mode", Tasks.Result.SYSTEM);
        set(a, "adbMode", true);
        java.lang.reflect.Method r = MainActivity.class.getDeclaredMethod("render");
        r.setAccessible(true);
        r.invoke(a);
        ShadowLooper.idleMainLooper();
    }

    /** Elenco finto (le app non girano in Robolectric): due app MG4, una di un altro autore e un servizio. */
    @SuppressWarnings("unchecked")
    private static void seedList(android.content.Context c) throws Exception {
        Drawable dark = c.getDrawable(0x7f010000), light = c.getDrawable(0x7f010001);
        List<Tasks.Entry> l = new ArrayList<Tasks.Entry>();
        l.add(entry("com.mg4.energia", "MG4 Energia", dark, light, 182_000, true, true));
        l.add(entry("com.mg4.browser", "MG4 Browser", dark, light, 301_000, true, false));
        GradientDrawable other = new GradientDrawable();
        other.setColor(0xFF4F7FBF);
        other.setCornerRadius(18);
        l.add(entry("com.example.musica", "Musica", other, null, 96_000, true, false));
        l.add(entry("com.example.meteo", "Meteo", other, null, 41_000, false, false));
        Field f = MainActivity.class.getDeclaredField("lastEntries");
        f.setAccessible(true);
        f.set(null, l);
        Field m = MainActivity.class.getDeclaredField("lastMode");
        m.setAccessible(true);
        m.set(null, Tasks.Result.SYSTEM);
    }

    private static Tasks.Entry entry(String pkg, String label, Drawable icon, Drawable day, long kb, boolean launch, boolean fg) {
        Tasks.Entry e = new Tasks.Entry();
        e.pkg = pkg;
        e.label = label;
        e.icon = icon;
        e.iconDay = day;
        e.rssKb = kb;
        e.processes = 1;
        e.launchable = launch;
        e.foreground = fg;
        return e;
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
