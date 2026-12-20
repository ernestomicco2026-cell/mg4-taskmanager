#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Disegna docs/hero.png per il README: il Task Manager aperto sopra la home MG4 (tema notte, palette MG4).
Uso: python3 tools/hero.py   (serve Pillow e un font sans: Inter, Roboto o DejaVu)
È un'illustrazione, non uno screenshot: niente loghi, solo i colori della palette del launcher SWI68."""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "docs", "hero.png")

# palette notte (Pal.java)
BG, PANEL, CHIP, TRACK = "#0A0B0D", "#15171B", "#1E2126", "#262A30"
TEXT, SUB, GLOW, WARM, WARMBG, BATT = "#F2F3F5", "#9BA1A9", "#1F2A3A", "#FF7A3D", "#2E241F", "#34C77B"

W, H = 1920, 720
MX = 150  # margine: ai lati si vede la home
SS = 2  # disegno a doppia risoluzione e poi riduco: bordi morbidi


def font(size, weight="Regular"):
    for p in ("/usr/share/fonts/opentype/inter/Inter-%s.otf" % weight,
              "/usr/share/fonts/truetype/roboto/Roboto-%s.ttf" % weight,
              "/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf" % ("" if weight == "Regular" else "-Bold")):
        if os.path.exists(p):
            return ImageFont.truetype(p, size * SS)
    return ImageFont.load_default()


def s(v):
    return int(v * SS)


def rrect(d, box, r, fill, outline=None, width=0):
    d.rounded_rectangle([s(box[0]), s(box[1]), s(box[2]), s(box[3])], radius=s(r), fill=fill,
                        outline=outline, width=s(width) if width else 0)


def text(d, xy, t, f, fill, anchor="la"):
    d.text((s(xy[0]), s(xy[1])), t, font=f, fill=fill, anchor=anchor)


# ---------------------------------------------------------------------------------------- home MG4 sotto
home = Image.new("RGB", (s(W), s(H)), BG)
d = ImageDraw.Draw(home)
text(d, (90, 120), "10:42", font(150, "Light"), TEXT)
text(d, (96, 300), "Domenica 6 dicembre", font(34), SUB)
for i, (x, w) in enumerate(((760, 520), (1310, 520))):
    rrect(d, (x, 90, x + w, 420), 32, PANEL)
rrect(d, (800, 300, 1240, 324), 12, TRACK)
rrect(d, (800, 300, 1130, 324), 12, BATT)
text(d, (800, 140), "78 %", font(90, "Light"), TEXT)
text(d, (1350, 140), "21,5 °C", font(90, "Light"), TEXT)
for i in range(8):
    x = 120 + i * 215
    rrect(d, (x, 500, x + 150, 650), 36, CHIP)
home = home.filter(ImageFilter.GaussianBlur(s(6)))
dim = Image.new("RGB", home.size, BG)
home = Image.blend(home, dim, 0.2)

# ---------------------------------------------------------------------------------------- Task Manager sopra
img = home.copy()
shadow = Image.new("L", img.size, 0)
ImageDraw.Draw(shadow).rounded_rectangle([s(MX + 10), s(46), s(W - MX - 10), s(H - 22)], radius=s(40), fill=150)
shadow = shadow.filter(ImageFilter.GaussianBlur(s(24)))
img.paste(Image.new("RGB", img.size, "#000000"), (0, 0), shadow)
d = ImageDraw.Draw(img)
rrect(d, (MX, 30, W - MX, H - 40), 40, BG, TRACK, 2)

L, T = MX + 50, 66
text(d, (L, T), "Task Manager", font(50, "Medium"), TEXT)
text(d, (L, T + 70), "6 app aperte · modalità Sistema", font(24), SUB)


def button(x1, label, kind):
    f = font(26, "Medium")
    w = d.textlength(label, font=f) / SS + 64
    x0 = x1 - w
    if kind == "filled":
        rrect(d, (x0, T + 6, x1, T + 78), 36, TEXT)
        col = BG
    else:
        rrect(d, (x0, T + 6, x1, T + 78), 36, CHIP)
        col = TEXT
    text(d, ((x0 + x1) / 2, T + 42), label, f, col, "mm")
    return x0


x = W - L
rrect(d, (x - 72, T + 6, x, T + 78), 36, CHIP)
d.line([s(x - 47), s(T + 31), s(x - 25), s(T + 53)], fill=TEXT, width=s(3))
d.line([s(x - 47), s(T + 53), s(x - 25), s(T + 31)], fill=TEXT, width=s(3))
x = button(x - 88, "Impostazioni", "plain")
x = button(x - 16, "Chiudi tutto", "filled")
button(x - 16, "Aggiorna", "plain")

apps = [
    ("E", "MG4 Energia", "in primo piano · 142 MB", True, False),
    ("B", "MG4 Browser", "aperta da 12 min · 318 MB", False, False),
    ("G", "MG4 Games", "aperta da 40 min · 96 MB", False, False),
    ("M", "Musica", "in riproduzione · 120 MB", False, False),
    ("P", "Podcast", "aperta da 1 h · 88 MB", False, False),
    ("H", "Launcher MG4", "home dell'auto", False, True),
]
cw, ch, gap = (W - 2 * L - 2 * 16) / 3, 196, 16
top = T + 130
for i, (ic, name, sub, fg, prot) in enumerate(apps):
    cx = L + (i % 3) * (cw + gap)
    cy = top + (i // 3) * (ch + gap)
    rrect(d, (cx, cy, cx + cw, cy + ch), 28, GLOW if fg else PANEL)
    rrect(d, (cx + 24, cy + 22, cx + 96, cy + 94), 20, TRACK)
    text(d, (cx + 60, cy + 58), ic, font(34, "Medium"), TEXT, "mm")
    text(d, (cx + 116, cy + 28), name, font(30, "Medium"), TEXT)
    text(d, (cx + 116, cy + 70), sub, font(22), SUB)
    if prot:
        text(d, (cx + 24, cy + 132), "App dell'auto sempre protette", font(22), SUB)
        continue
    f = font(26, "Medium")
    bx1 = cx + cw - 22
    bw = d.textlength("Chiudi", font=f) / SS + 64
    rrect(d, (bx1 - bw, cy + 112, bx1, cy + 174), 31, WARMBG)
    text(d, (bx1 - bw / 2, cy + 143), "Chiudi", f, WARM, "mm")
    if name in ("Musica", "Podcast"):
        x0 = bx1 - bw - 14 - 96
        rrect(d, (x0, cy + 112, x0 + 96, cy + 174), 31, CHIP)
        # cestino disegnato a mano (il font potrebbe non avere l'emoji)
        bx, by = x0 + 48, cy + 143
        d.rectangle([s(bx - 11), s(by - 8), s(bx + 11), s(by + 16)], outline=TEXT, width=s(2.5))
        d.line([s(bx - 16), s(by - 10), s(bx + 16), s(by - 10)], fill=TEXT, width=s(2.5))
        d.line([s(bx - 5), s(by - 16), s(bx + 5), s(by - 16)], fill=TEXT, width=s(2.5))

img = img.resize((W, H), Image.LANCZOS)
os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT, optimize=True)
print("creato", os.path.relpath(OUT, ROOT), img.size)
