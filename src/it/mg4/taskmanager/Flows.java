// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;

/**
 * Passaggi usati sia dalla schermata principale sia dalle impostazioni (1.5): accessibilità, aggiornamenti (Wi-Fi da
 * soli, dati con l'ok), disinstallazione, tasto al volante. Tutte le finestre con la palette MG4 (Dlg).
 */
final class Flows {

    /** Quello che serve a un passaggio: l'attività aperta, la palette, il thread di lavoro. */
    static final class Ctx {
        final Activity a;
        final Pal p;
        final ExecutorService bg;
        final Handler main = new Handler(Looper.getMainLooper());
        final AdbClient.AuthListener auth;

        Ctx(Activity a, Pal p, ExecutorService bg, AdbClient.AuthListener auth) {
            this.a = a;
            this.p = p;
            this.bg = bg;
            this.auth = auth;
        }

        void ui(Runnable r) {
            main.post(r);
        }

        void toast(String s) {
            Toast.makeText(a, s, Toast.LENGTH_SHORT).show();
        }

        boolean gone() {
            return a.isFinishing();
        }
    }

    private Flows() {
    }

    // ============================================================================================ accessibilità

    /** Attiva il servizio di accessibilità del Task Manager: firma di sistema (da sola) oppure ADB. */
    static void enableAccessibility(Context c, AdbClient.AuthListener l) throws IOException {
        if (KeyService.running) return;
        if (SelfSetup.enableAccessibility(c)) {   // edizione di sistema: senza ADB né menu
            SelfSetup.waitA11y(3000);
            Diag.event(c, "accessibilità: attivata con la firma di sistema · " + (KeyService.running ? "servizio partito" : "servizio non partito"));
            return;
        }
        String comp = c.getPackageName() + "/" + KeyService.class.getName();
        String cur = Adb.exec(c, "settings get secure enabled_accessibility_services", l).trim();
        if (!cur.contains(comp)) {   // aggiunta in fondo: i servizi delle altre app restano
            String nv = (cur.isEmpty() || cur.equals("null")) ? comp : cur + ":" + comp;
            Adb.exec(c, "settings put secure enabled_accessibility_services " + Adb.q(nv), l);
        }
        Adb.exec(c, "settings put secure accessibility_enabled 1", l);
        SelfSetup.waitA11y(3000);
        Diag.event(c, "accessibilità: attivata con ADB · " + (KeyService.running ? "servizio partito" : "servizio non partito"));
    }

    /**
     * Pulsante «Attiva»: edizione di sistema → subito, da sola; edizione normale → ADB, altrimenti il menu di Android;
     * se nemmeno il menu si apre, consiglia l'edizione di sistema.
     */
    static void activateA11y(final Ctx x, final Runnable after) {
        if (KeyService.running) {
            x.toast(L.s(S.a11y_on));
            if (after != null) after.run();
            return;
        }
        final boolean system = SelfSetup.canWriteSecure(x.a);
        x.bg.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    enableAccessibility(x.a.getApplicationContext(), system ? null : x.auth);
                } catch (IOException noAdb) {
                    // nessun ADB: si passa al menu
                }
                x.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (x.gone()) return;
                        if (KeyService.running) {
                            x.toast(L.s(S.a11y_on));
                        } else if (system) {
                            x.toast(L.s(S.a11y_fail));
                        } else if (!KeyService.openAccessibilitySettings(x.a)) {
                            Diag.event(x.a, "accessibilità: menu di Android non raggiungibile e ADB assente · consigliata l'edizione di sistema");
                            Dlg.info(x.a, x.p, L.s(S.a11y_fail), L.f(S.a11y_menu_locked, L.s(S.a11y_use_system)), L.s(S.b_ok));
                        }
                        if (after != null) after.run();
                    }
                });
            }
        });
    }

    // ============================================================================================ aggiornamenti

    static void checkUpdates(final Ctx x, final boolean manual) {
        if (Officina.attiva(x.a)) {   // 1.5.4: in officina gli aggiornamenti sono fermi per tutte le app MG4
            if (manual) x.toast(L.s(S.up_officina));
            return;
        }
        if (manual) x.toast(L.s(S.up_checking));
        x.bg.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final Updater.Release r = Updater.checkNewer(x.a.getApplicationContext());
                    x.ui(new Runnable() {
                        @Override
                        public void run() {
                            if (x.gone()) return;
                            if (r != null) offerUpdate(x, r);
                            else if (manual && !Updater.lastSkipped.isEmpty()) x.toast(L.f(S.up_skipped, Updater.lastSkipped));
                            else if (manual) x.toast(L.f(S.up_latest, Updater.currentName(x.a)));
                        }
                    });
                } catch (final IOException e) {
                    if (manual) x.ui(new Runnable() {
                        @Override
                        public void run() {
                            x.toast(L.f(S.up_check_fail, String.valueOf(e.getMessage())));
                        }
                    });
                }
            }
        });
    }

    /**
     * Aggiornamento trovato. Già scaricato → si installa. In Wi-Fi → la solita domanda. Con i dati dell'auto → si
     * chiede l'ok con il peso dell'APK e la frase sui pochi MB (anche per gli aggiornamenti obbligatori).
     */
    static void offerUpdate(final Ctx x, final Updater.Release r) {
        if (Officina.attiva(x.a)) return;   // 1.5.4: nessuna finestra durante l'officina
        if (Updater.pending(x.a) != null) {
            installDownloaded(x, r);
            return;
        }
        String notes = r.notes == null ? "" : L.pickSection(r.notes).trim();
        if (notes.length() > 700) notes = notes.substring(0, 700) + "…";
        String body = L.f(S.up_installed, Updater.currentName(x.a)) + (notes.isEmpty() ? "" : "\n\n" + L.s(S.up_news) + "\n" + notes);
        final String net = Net.kind(x.a);
        if (Net.WIFI.equals(net)) {
            Dlg.ask(x.a, x.p, L.f(S.up_avail_title, r.tag), body, L.s(S.b_update), false, new Runnable() {
                @Override
                public void run() {
                    runUpdate(x, r);
                }
            }, L.s(S.b_later), null);
            return;
        }
        Diag.event(x.a, "aggiornamento.rete: " + net + " · " + r.tag + " (" + r.size + " byte) · chiesto");
        Dlg.ask(x.a, x.p, L.s(S.up_data_title), L.f(S.up_data_msg, r.tag, Net.size(r.size)) + "\n\n" + body,
                L.s(S.b_download), false, new Runnable() {
                    @Override
                    public void run() {
                        Diag.event(x.a, "aggiornamento.rete: " + net + " · " + r.tag + " · accettato");
                        runUpdate(x, r);
                    }
                }, L.s(S.b_later), new Runnable() {
                    @Override
                    public void run() {
                        Diag.event(x.a, "aggiornamento.rete: " + net + " · " + r.tag + " · rifiutato (si scarica da solo in Wi-Fi)");
                        UpdateJobService.scheduleWifi(x.a);
                    }
                });
    }

    /** Aggiornamento già scaricato in background: installa subito. */
    static void installDownloaded(final Ctx x, final Updater.Release r) {
        if (Officina.attiva(x.a)) {   // 1.5.4: niente installazioni durante l'officina
            x.toast(L.s(S.up_officina));
            return;
        }
        final Dlg dlg = Dlg.info(x.a, x.p, L.f(S.up_updating, r.tag), L.s(S.up_installing), L.s(S.b_close));
        x.bg.execute(new Runnable() {
            @Override
            public void run() {
                installStep(x, r, Updater.downloadedFile(x.a.getApplicationContext()), dlg);
            }
        });
    }

    /** In background: ADB silenzioso se c'è, altrimenti installer di Android. */
    private static void installStep(final Ctx x, final Updater.Release r, File apk, final Dlg dlg) {
        try {
            final boolean silent = Updater.installAny(x.a.getApplicationContext(), apk, x.auth, true);
            Diag.event(x.a, "aggiornamento: installazione di " + r.tag + (silent ? " con ADB" : " con l'installer di Android"));
            x.ui(new Runnable() {
                @Override
                public void run() {
                    dlg.setMessage(silent ? L.s(S.up_installing_restart) : L.s(S.up_confirm_install));
                }
            });
            if (silent) x.main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    String log = Updater.readLog(x.a);
                    dlg.setMessage(L.s(S.up_failed_install) + "\n\n" + (log == null || log.isEmpty() ? L.s(S.up_no_details) : log));
                    Diag.event(x.a, "aggiornamento: dopo 40 s l'app è ancora la vecchia (installazione non riuscita)");
                }
            }, 40000);
        } catch (final IOException e) {
            Diag.event(x.a, "aggiornamento: non riuscito (" + e.getMessage() + ")");
            x.ui(new Runnable() {
                @Override
                public void run() {
                    dlg.setMessage(L.f(S.up_failed, String.valueOf(e.getMessage())));
                }
            });
        }
    }

    private static void runUpdate(final Ctx x, final Updater.Release r) {
        final Dlg dlg = Dlg.info(x.a, x.p, L.f(S.up_updating, r.tag), L.s(S.up_downloading), L.s(S.b_close));
        x.bg.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    File apk = Updater.download(x.a.getApplicationContext(), r, new Updater.Progress() {
                        @Override
                        public void onProgress(final int pct) {
                            x.ui(new Runnable() {
                                @Override
                                public void run() {
                                    dlg.setMessage(L.f(S.up_downloading_pct, pct));
                                }
                            });
                        }
                    });
                    Updater.setPending(x.a.getApplicationContext(), r);
                    installStep(x, r, apk, dlg);
                } catch (final IOException e) {
                    Diag.event(x.a, "aggiornamento: scaricamento non riuscito (" + e.getMessage() + ")");
                    x.ui(new Runnable() {
                        @Override
                        public void run() {
                            dlg.setMessage(L.f(S.up_failed, String.valueOf(e.getMessage())));
                        }
                    });
                }
            }
        });
    }

    // ============================================================================================ disinstallazione

    /** Chi aspetta l'esito di una disinstallazione (la schermata aperta). */
    interface UninstallListener {
        void onUninstalled(String pkg, boolean ok);
    }

    static final int REQ_UNINSTALL = 7;
    static volatile UninstallListener listener;
    private static String pendingPkg;
    private static CharSequence pendingLabel;

    static void askUninstall(final Ctx x, final String pkg, final CharSequence label) {
        if (Protect.isProtected(x.a, pkg)) {
            x.toast(L.f(S.t_protected, label));
            Diag.event(x.a, "disinstallazione: rifiutata per " + pkg + " (app dell'auto)");
            return;
        }
        if (!Uninstall.allowed(x.a, pkg)) {
            x.toast(L.s(S.t_sys_no_uninstall));
            return;
        }
        Dlg.ask(x.a, x.p, L.f(S.q_uninstall, label), L.s(S.q_uninstall_msg), L.s(S.b_uninstall), true, new Runnable() {
            @Override
            public void run() {
                uninstallNow(x, pkg, label);
            }
        }, L.s(S.b_cancel), null);
    }

    private static void uninstallNow(final Ctx x, final String pkg, final CharSequence label) {
        pendingPkg = pkg;
        pendingLabel = label;
        x.bg.execute(new Runnable() {
            @Override
            public void run() {
                final int r = Uninstall.start(x.a.getApplicationContext(), pkg, x.auth);
                x.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (r == Uninstall.DONE) {
                            result(x.a, pkg, true, null, "ADB");
                        } else if (r == Uninstall.NEEDS_DIALOG) {
                            try {
                                x.a.startActivityForResult(Uninstall.systemDialog(pkg), REQ_UNINSTALL);
                            } catch (Exception e) {
                                result(x.a, pkg, false, null, "schermata di Android");
                            }
                        } else if (r == Uninstall.FAILED) {
                            result(x.a, pkg, false, Uninstall.lastError, "ADB");
                        }
                        // STARTED: l'esito arriva da UninstallReceiver
                    }
                });
            }
        });
    }

    /** Da onActivityResult delle schermate: la schermata di Android è stata chiusa. */
    static void onActivityResult(Activity a, int req) {
        if (req != REQ_UNINSTALL || pendingPkg == null) return;
        boolean gone;
        try {
            a.getPackageManager().getApplicationInfo(pendingPkg, 0);
            gone = false;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            gone = true;
        }
        if (gone) Uninstall.done(pendingPkg);
        result(a, pendingPkg, gone, null, "schermata di Android");
    }

    /** Dal ricevitore dell'edizione di sistema (qualsiasi thread). */
    static void onReceiverResult(final Context c, final String pkg, final boolean ok, final String msg) {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                result(c, pkg, ok, msg, "firma di sistema");
            }
        });
    }

    private static void result(Context c, String pkg, boolean ok, String msg, String how) {
        CharSequence label = pkg != null && pkg.equals(pendingPkg) && pendingLabel != null ? pendingLabel : pkg;
        pendingPkg = null;
        String who = pkg != null && Protect.loggable(c, pkg) ? pkg : "un'app installata dall'utente";
        Diag.event(c, "disinstallazione: " + (ok ? "riuscita" : "non riuscita") + " (" + how + ") · " + who
                + (msg == null || msg.isEmpty() ? "" : " · " + msg));
        if (ok) {
            Toast.makeText(c, L.f(S.t_uninstalled, label), Toast.LENGTH_SHORT).show();
            java.util.Set<String> prot = Adb.protectedApps(c);
            if (prot.remove(pkg)) Adb.prefs(c).edit().putStringSet("protected", prot).apply();
        } else {
            Toast.makeText(c, L.f(S.t_not_uninstalled, label) + (msg == null || msg.isEmpty() ? "" : ": " + msg),
                    Toast.LENGTH_LONG).show();
        }
        UninstallListener l = listener;
        if (l != null) l.onUninstalled(pkg, ok);
    }

    // ============================================================================================ tasto al volante

    static void learnKey(final Ctx x, final Runnable after) {
        if (Officina.attiva(x.a)) {   // 1.5.4: in officina il tasto resta all'auto
            x.toast(L.s(S.off_key_note));
            return;
        }
        final Dlg wait = Dlg.ask(x.a, x.p, L.s(S.k_set_title), L.s(S.k_preparing), null, false, null, L.s(S.b_cancel), new Runnable() {
            @Override
            public void run() {
                KeyHub.cancelLearning();
                if (!KeyMonitorService.needed(x.a)) KeyMonitorService.stop(x.a);
                if (after != null) after.run();
            }
        });
        final Runnable timeout = new Runnable() {
            @Override
            public void run() {
                if (!KeyHub.isLearning()) return;
                KeyHub.cancelLearning();
                if (!KeyMonitorService.needed(x.a)) KeyMonitorService.stop(x.a);
                wait.setMessage(L.s(S.k_none_detected));
                Diag.event(x.a, "tasto: nessun tasto rilevato in 20 s");
            }
        };
        x.bg.execute(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    enableAccessibility(x.a.getApplicationContext(), x.auth);
                } catch (IOException e) {
                    err = e.getMessage();
                }
                final String error = err;
                x.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (error != null && !KeyService.running) {
                            wait.setMessage(L.s(S.k_need_a11y));
                            KeyService.openAccessibilitySettings(x.a);
                            return;
                        }
                        KeyHub.startLearning(new KeyHub.LearnCallback() {
                            @Override
                            public void onLearned(String src, String id, String d) {
                                x.main.removeCallbacks(timeout);
                                KeyHub.save(x.a, src, id, d);
                                if (KeyHub.SRC_RAW.equals(src)) KeyMonitorService.start(x.a);
                                else KeyMonitorService.stop(x.a);
                                wait.setMessage(L.f(S.k_set, d) + "\n\n"
                                        + (KeyHub.SRC_A11Y.equals(src) ? L.s(S.k_toggles) : L.s(S.k_toggles_keeps)));
                                wait.setCancelText(L.s(S.b_ok));
                            }
                        });
                        KeyMonitorService.start(x.a);
                        wait.setMessage(L.s(S.k_press_now));
                        x.main.postDelayed(timeout, 20000);
                    }
                });
            }
        });
    }

    /** All'apertura: se il tasto è configurato, si assicura che l'ascolto sia attivo. */
    static void ensureKeyListeners(final Ctx x) {
        final Context c = x.a.getApplicationContext();
        String src = Adb.prefs(c).getString("key_src", null);
        if (Officina.on) return;   // 1.5.4: in officina niente ascolto del tasto
        if (KeyHub.SRC_RAW.equals(src)) {
            KeyMonitorService.start(c);
        } else if (KeyHub.SRC_A11Y.equals(src) && !KeyService.running) {
            x.bg.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        enableAccessibility(c, null);
                    } catch (IOException ignored) {
                    }
                }
            });
        }
    }

    /** Disinstallazione del Task Manager stesso (Impostazioni → Sistema, in fondo, in rosso). */
    static void uninstallSelf(final Ctx x) {
        Dlg.ask(x.a, x.p, L.s(S.q_uninstall_self), L.s(S.s_uninstall_self_sub), L.s(S.b_uninstall), true, new Runnable() {
            @Override
            public void run() {
                Diag.eventQuiet(x.a, "disinstallazione: Task Manager (chiesta dall'utente)");
                try {
                    x.a.startActivity(new Intent(Intent.ACTION_UNINSTALL_PACKAGE,
                            android.net.Uri.parse("package:" + x.a.getPackageName())));
                } catch (Exception e) {
                    x.toast(L.f(S.t_not_uninstalled, L.s(S.app_name)));
                }
            }
        }, L.s(S.b_cancel), null);
    }
}
