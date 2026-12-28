// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Finestra con la palette MG4 (1.5): titolo, messaggio e fino a due bottoni a destra. Grande da toccare in auto. */
final class Dlg {
    private final Dialog d;
    private final TextView msg;
    private final TextView ok, cancel;

    private Dlg(Activity a, Pal p, String title, String message, String okText, boolean danger, final Runnable onOk,
                String cancelText, final Runnable onCancel) {
        this(a, p, title, message, okText, danger, onOk, cancelText, onCancel, 1100);
    }

    private Dlg(Activity a, Pal p, String title, String message, String okText, boolean danger, final Runnable onOk,
                String cancelText, final Runnable onCancel, int width) {
        d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(p.round(p.panel, 28));
        box.setPadding(p.px(48), p.px(40), p.px(48), p.px(36));
        TextView t = p.text(title, 32, p.text, Pal.MED);
        box.addView(t);
        msg = p.text(message == null ? "" : message, 24, p.sub, Pal.REG);
        msg.setLineSpacing(p.px(6), 1f);
        ScrollView sv = new ScrollView(a);
        sv.addView(msg);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = p.px(20);
        box.addView(sv, sp);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.END);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = p.px(32);
        box.addView(row, rp);
        cancel = cancelText == null ? null : p.plain(cancelText, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
                if (onCancel != null) onCancel.run();
            }
        });
        if (cancel != null) row.addView(cancel);
        ok = okText == null ? null : (danger ? p.danger(okText, null) : p.filled(okText, null));
        if (ok != null) {
            ok.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    d.dismiss();
                    if (onOk != null) onOk.run();
                }
            });
            LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-2, -2);
            op.leftMargin = p.px(20);
            row.addView(ok, op);
        }
        d.setContentView(box);
        d.setCancelable(cancelText != null || okText == null);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(p.px(width), -2);
        }
    }

    static Dlg ask(Activity a, Pal p, String title, String message, String okText, boolean danger, Runnable onOk,
                   String cancelText, Runnable onCancel) {
        Dlg g = new Dlg(a, p, title, message, okText, danger, onOk, cancelText, onCancel);
        if (!a.isFinishing()) g.d.show();
        return g;
    }

    /**
     * 1.5.4, regola «Novità» comune (modello Confirm.notice del launcher): riquadro da 1000 al centro su sfondo
     * scurito, fondo panel, angoli 28, titolo, elenco a punti che scorre, solo il tasto OK.
     */
    static Dlg news(Activity a, Pal p, String title, String bullets, String okText) {
        Dlg g = new Dlg(a, p, title, bullets, okText, false, null, null, null, 1000);
        g.d.setCancelable(true);
        Window w = g.d.getWindow();
        if (w != null) {
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.6f);
        }
        if (!a.isFinishing()) g.d.show();
        return g;
    }

    /** Solo messaggio, con un bottone per chiudere. */
    static Dlg info(Activity a, Pal p, String title, String message, String closeText) {
        return ask(a, p, title, message, null, false, null, closeText, null);
    }

    void setMessage(String m) {
        msg.setText(m);
    }

    void setCancelText(String s) {
        if (cancel != null) cancel.setText(s);
    }

    void dismiss() {
        try {
            d.dismiss();
        } catch (Throwable ignored) {
        }
    }

    boolean showing() {
        return d.isShowing();
    }
}
