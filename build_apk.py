#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Impacchetta l'APK senza Android SDK/aapt: genera manifest e risorse in formato binario Android,
li unisce a classes.dex e all'icona. La firma si fa poi con jarsigner (schema v1, ok per Android 9)."""
import json
import os
import struct
import sys
import zipfile

from PIL import Image, ImageDraw

NS = "http://schemas.android.com/apk/res/android"
PKG = "it.mg4.taskmanager"

# ID degli attributi android:* (presi da android.R.attr di android-28)
ATTR = {
    "theme": 16842752, "label": 16842753, "icon": 16842754, "name": 16842755, "permission": 16842758,
    "enabled": 16842766, "exported": 16842768, "taskAffinity": 16842770, "excludeFromRecents": 16842775,
    "launchMode": 16842781, "configChanges": 16842783, "description": 16842784, "value": 16842788,
    "resource": 16842789, "versionCode": 16843291, "versionName": 16843292, "minSdkVersion": 16843276,
    "targetSdkVersion": 16843376, "accessibilityEventTypes": 16843648, "accessibilityFeedbackType": 16843650,
    "notificationTimeout": 16843651, "accessibilityFlags": 16843652, "canRequestFilterKeyEvents": 16843737,
    "canRetrieveWindowContent": 16843653,
}

T_REF, T_STRING, T_INT_DEC, T_INT_HEX, T_BOOL = 0x01, 0x03, 0x10, 0x11, 0x12

ID_DRAWABLE_IC = 0x7F010000
ID_DRAWABLE_IC_DAY = 0x7F010001   # 1.5.3: icona chiara (meta-data mg4.icona_giorno)
ID_XML_KEYS = 0x7F020000
THEME_DEVICE_DEFAULT_NO_ACTION_BAR = 0x01030129


class Ref(int):
    pass


class Hex(int):
    pass


class E:
    def __init__(self, tag, attrs=(), children=()):
        self.tag, self.attrs, self.children = tag, list(attrs), list(children)


# ------------------------------------------------------------------ string pool

def utf8_len(n):
    """Lunghezza in formato ResStringPool UTF-8: 1 byte fino a 127, altrimenti 2 byte con bit alto."""
    assert n < 0x8000
    return bytes([n]) if n < 0x80 else bytes([0x80 | (n >> 8), n & 0xFF])


def string_pool(strings, utf8):
    count = len(strings)
    data = b""
    offsets = []
    for s in strings:
        offsets.append(len(data))
        if utf8:
            b = s.encode("utf-8")
            data += utf8_len(len(s)) + utf8_len(len(b)) + b + b"\x00"
        else:
            u = s.encode("utf-16-le")
            assert len(s) < 0x8000
            data += struct.pack("<H", len(s)) + u + b"\x00\x00"
    while len(data) % 4:
        data += b"\x00"
    header_size = 28
    strings_start = header_size + 4 * count
    size = strings_start + len(data)
    out = struct.pack("<HHIIIIII", 0x0001, header_size, size, count, 0, 0x100 if utf8 else 0, strings_start, 0)
    out += b"".join(struct.pack("<I", o) for o in offsets) + data
    assert len(out) == size
    return out


# ------------------------------------------------------------------ XML binario (AXML)

def axml(root):
    # 1) raccolta stringhe: prima i nomi di attributo con ID (allineati alla resource map)
    id_names, other = [], []

    def walk(e):
        for k, v in e.attrs:
            n = k.split(":", 1)[1] if k.startswith("android:") else k
            if k.startswith("android:"):
                if n not in id_names:
                    id_names.append(n)
            elif n not in other:
                other.append(n)
            if isinstance(v, str) and v not in other:
                other.append(v)
        if e.tag not in other:
            other.append(e.tag)
        for c in e.children:
            walk(c)

    walk(root)
    for s in ("android", NS):
        if s not in other:
            other.append(s)
    other = [s for s in other if s not in id_names]
    strings = id_names + other
    idx = {s: i for i, s in enumerate(strings)}

    pool = string_pool(strings, utf8=False)
    resmap = struct.pack("<HHI", 0x0180, 8, 8 + 4 * len(id_names)) + b"".join(
        struct.pack("<I", ATTR[n]) for n in id_names)

    body = b""
    line = [1]

    def node_hdr(t, size):
        line[0] += 1
        return struct.pack("<HHIII", t, 16, size, line[0], 0xFFFFFFFF)

    body += node_hdr(0x0100, 24) + struct.pack("<II", idx["android"], idx[NS])

    def emit(e):
        nonlocal body
        attrs = []
        for k, v in e.attrs:
            if k.startswith("android:"):
                n = k.split(":", 1)[1]
                ns, rid = idx[NS], ATTR[n]
            else:
                n, ns, rid = k, 0xFFFFFFFF, 0
            if isinstance(v, bool):
                raw, typ, data = 0xFFFFFFFF, T_BOOL, 0xFFFFFFFF if v else 0
            elif isinstance(v, Ref):
                raw, typ, data = 0xFFFFFFFF, T_REF, int(v)
            elif isinstance(v, Hex):
                raw, typ, data = 0xFFFFFFFF, T_INT_HEX, int(v)
            elif isinstance(v, int):
                raw, typ, data = 0xFFFFFFFF, T_INT_DEC, v
            else:
                raw, typ, data = idx[v], T_STRING, idx[v]
            attrs.append((rid, ns, idx[n], raw, typ, data))
        attrs.sort(key=lambda a: a[0])  # il framework richiede attributi ordinati per ID risorsa
        size = 16 + 20 + 20 * len(attrs)
        body += node_hdr(0x0102, size) + struct.pack(
            "<IIHHHHHH", 0xFFFFFFFF, idx[e.tag], 20, 20, len(attrs), 0, 0, 0)
        for rid, ns, name, raw, typ, data in attrs:
            body += struct.pack("<IIIHBBI", ns, name, raw, 8, 0, typ, data)
        for c in e.children:
            emit(c)
        body += node_hdr(0x0103, 24) + struct.pack("<II", 0xFFFFFFFF, idx[e.tag])

    emit(root)
    body += node_hdr(0x0101, 24) + struct.pack("<II", idx["android"], idx[NS])

    content = pool + resmap + body
    return struct.pack("<HHI", 0x0003, 8, 8 + len(content)) + content


# ------------------------------------------------------------------ resources.arsc

def res_config(q=None):
    """ResTable_config di 64 byte: la lingua (es. "it"), la densità (numero, es. 240 = hdpi) o tutto zero = default."""
    c = bytearray(64)
    struct.pack_into("<I", c, 0, 64)
    if isinstance(q, int):
        struct.pack_into("<H", c, 14, q)  # screenType: orientation, touchscreen, density[2]
    elif q:
        c[8:10] = q.encode("ascii")  # imsi (4 byte) poi locale: language[2], country[2]
    return bytes(c)


def arsc(types):
    """types: lista di (type_name, keys, [(lingua|densità|None, {key: valore stringa})]).
    I tipi prendono gli id 1.. nell'ordine dato, le voci 0.. nell'ordine di keys.
    Ogni configurazione deve definire tutte le chiavi; le stringhe variano per lingua."""
    values = []
    for _, _, configs in types:
        for _, vals in configs:
            for v in vals.values():
                if v not in values:
                    values.append(v)
    keys = []
    for _, ks, _ in types:
        for k in ks:
            if k not in keys:
                keys.append(k)
    gpool = string_pool(values, utf8=True)
    tpool = string_pool([t for t, _, _ in types], utf8=True)
    kpool = string_pool(keys, utf8=True)

    chunks = b""
    for ti, (t, ks, configs) in enumerate(types):
        n = len(ks)
        qs = [q for q, _ in configs if q is not None]
        if any(isinstance(q, int) for q in qs):
            spec_flags = 0x0100  # ACONFIGURATION_DENSITY: la voce cambia con la densità
        elif qs:
            spec_flags = 0x0004  # ACONFIGURATION_LOCALE: la voce cambia con la lingua
        else:
            spec_flags = 0
        chunks += struct.pack("<HHIBBHI", 0x0202, 16, 16 + 4 * n, ti + 1, 0, 0, n)
        chunks += b"".join(struct.pack("<I", spec_flags) for _ in ks)
        for lang, vals in configs:
            assert set(vals) == set(ks), (t, lang)
            config = res_config(lang)
            header_size = 20 + len(config)
            entries_start = header_size + 4 * n
            offs, data = b"", b""
            for k in ks:
                offs += struct.pack("<I", len(data))
                data += struct.pack("<HHI", 8, 0, keys.index(k)) + struct.pack("<HBBI", 8, 0, T_STRING, values.index(vals[k]))
            size = entries_start + len(data)
            chunks += struct.pack("<HHIBBHII", 0x0201, header_size, size, ti + 1, 0, 0, n, entries_start) + config
            chunks += offs + data

    name = PKG.encode("utf-16-le").ljust(256, b"\x00")
    pkg_header_size = 288
    type_strings_off = pkg_header_size
    key_strings_off = pkg_header_size + len(tpool)
    pkg_body = tpool + kpool + chunks
    pkg = struct.pack("<HHII", 0x0200, pkg_header_size, pkg_header_size + len(pkg_body), 0x7F) + name
    pkg += struct.pack("<IIIII", type_strings_off, len(types), key_strings_off, len(keys), 0)
    assert len(pkg) == pkg_header_size
    pkg += pkg_body

    table_body = gpool + pkg
    return struct.pack("<HHII", 0x0002, 12, 12 + len(table_body), 1) + table_body


# Testi dell'app in 8 lingue: res/strings.json, generato da tools/i18n.py (lì si scrivono e si traducono).
# La configurazione predefinita (nessuna lingua) è l'italiano, la lingua di riserva dell'app.
def load_strings():
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "res", "strings.json")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    assert data["first_id"] == 0x7F030000, "il tipo string deve essere il terzo (id 0x7F03xxxx)"
    keys = data["keys"]
    configs = [(None, dict(zip(keys, data["values"][data["default"]])))]
    for lang in data["langs"]:
        configs.append((lang, dict(zip(keys, data["values"][lang]))))
    return keys, configs


STRING_KEYS, STRING_CONFIGS = load_strings()


def sid(key):
    """Id della risorsa string (stesso ordine di S.java)."""
    return 0x7F030000 + STRING_KEYS.index(key)


# ------------------------------------------------------------------ icona

# Icona sul modello di MG4 Energia (regola del 06/12, uguale per tutte le app MG4): riquadro scuro 96 × 96 dp con
# angoli di 20 dp e nessun margine, simbolo bianco grande al centro (riquadro y 14-82), riga del colore dell'app
# sotto (x 20-76, y 86-90). Colori della palette MG4: fondo 15171B, simbolo F2F3F5, riga E5484D (rosso «chiudi» del
# launcher). Simbolo: l'elenco delle app aperte con la X di chiusura.
ICON_BG, ICON_FG, ICON_LINE = (0x15, 0x17, 0x1B, 255), (0xF2, 0xF3, 0xF5, 255), (0xE5, 0x48, 0x4D, 255)
# 1.5.3: icona chiara sul modello dello Store 0.4.5 (regola del 14/12): riquadro E3E8F0, simbolo 111318, riga uguale
ICON_BG_DAY, ICON_FG_DAY = (0xE3, 0xE8, 0xF0, 255), (0x11, 0x13, 0x18, 255)
# densità Android -> lato in pixel (96 dp)
ICON_DENSITIES = [(160, 96), (240, 144), (320, 192), (480, 288), (640, 384)]
DENSITY_NAMES = {160: "mdpi", 240: "hdpi", 320: "xhdpi", 480: "xxhdpi", 640: "xxxhdpi"}


def icon_name(dens, day=False):
    return "res/mipmap-%s-v4/%s.png" % (DENSITY_NAMES[dens], "ic_giorno" if day else "ic")


def icon(path, px, day=False):
    s = 8  # supersampling
    S = px * s
    u = S / 96.0
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)

    def box(b, r, f):
        d.rounded_rectangle([b[0] * u, b[1] * u, b[2] * u, b[3] * u], radius=r * u, fill=f)

    bg, fg = (ICON_BG_DAY, ICON_FG_DAY) if day else (ICON_BG, ICON_FG)
    box((0, 0, 96, 96), 20, bg)
    for y in (14, 33):                       # due righe dell'elenco: icona dell'app e nome
        box((16, y, 30, y + 14), 4, fg)
        box((36, y + 3, 80, y + 11), 4, fg)
    box((16, 52, 30, 66), 4, fg)             # terza riga, più corta: lascia posto alla X
    box((36, 55, 52, 63), 4, fg)
    w = 7.5 * u                              # X di chiusura (x 58-80, y 54-76)
    a, b, c, e = 58 * u, 54 * u, 80 * u, 76 * u
    d.line([a, b, c, e], fill=fg, width=int(w))
    d.line([a, e, c, b], fill=fg, width=int(w))
    for x, y in ((a, b), (c, e), (a, e), (c, b)):
        d.ellipse([x - w / 2, y - w / 2, x + w / 2, y + w / 2], fill=fg)
    d.rectangle([20 * u, 86 * u, 76 * u, 90 * u], fill=ICON_LINE)   # riga del colore dell'app
    im.resize((px, px), Image.LANCZOS).save(path, optimize=True)


# ------------------------------------------------------------------ main

def version_code(name):
    """"1.2.3" -> 10203: stessa formula di Updater.codeFromTag() nell'app."""
    parts = (name.split("-")[0].split(".") + ["0", "0", "0"])[:3]
    code = 0
    for p in parts:
        digits = "".join(ch for ch in p if ch.isdigit()) or "0"
        code = code * 100 + min(int(digits), 99)
    return code


def main(build):
    config_changes = 0x4 | 0x10 | 0x20 | 0x40 | 0x80 | 0x100 | 0x200 | 0x400 | 0x800 | 0x1000 | 0x2000
    version_name = os.environ.get("VERSION_NAME", "").lstrip("vV") or open("VERSION").read().strip()
    manifest = E("manifest", [("package", PKG), ("android:versionCode", version_code(version_name)),
                              ("android:versionName", version_name)], [
        E("uses-sdk", [("android:minSdkVersion", 28), ("android:targetSdkVersion", 28)]),
        E("uses-permission", [("android:name", "android.permission.INTERNET")]),
        E("uses-permission", [("android:name", "android.permission.FOREGROUND_SERVICE")]),
        E("uses-permission", [("android:name", "android.permission.RECEIVE_BOOT_COMPLETED")]),
        E("uses-permission", [("android:name", "android.permission.ACCESS_NETWORK_STATE")]),
        E("uses-permission", [("android:name", "android.permission.KILL_BACKGROUND_PROCESSES")]),
        E("uses-permission", [("android:name", "android.permission.PACKAGE_USAGE_STATS")]),
        E("uses-permission", [("android:name", "android.permission.REQUEST_INSTALL_PACKAGES")]),
        E("uses-permission", [("android:name", "android.permission.REQUEST_DELETE_PACKAGES")]),
        # Concesse solo se l'APK è firmato con la chiave platform (edizione di sistema); altrimenti ignorate.
        E("uses-permission", [("android:name", "android.permission.FORCE_STOP_PACKAGES")]),
        E("uses-permission", [("android:name", "android.permission.REAL_GET_TASKS")]),
        E("uses-permission", [("android:name", "android.permission.DELETE_PACKAGES")]),
        E("uses-permission", [("android:name", "android.permission.WRITE_SECURE_SETTINGS")]),
        E("uses-permission", [("android:name", "android.permission.MANAGE_APP_OPS_MODES")]),
        E("uses-permission", [("android:name", "android.permission.UPDATE_APP_OPS_STATS")]),
        E("application", [("android:name", PKG + ".App"), ("android:label", "Task Manager"),
                          ("android:icon", Ref(ID_DRAWABLE_IC)),
                          ("android:theme", Ref(THEME_DEVICE_DEFAULT_NO_ACTION_BAR))], [
            # 1.5.3: icona chiara per il tema giorno (launcher, Store e Task Manager la leggono da qui)
            E("meta-data", [("android:name", "mg4.icona_giorno"), ("android:resource", Ref(ID_DRAWABLE_IC_DAY))]),
            # 1.5.4: segue l'officina comune di tutte le app MG4 (Android lo salva come numero 1; lo Store lo legge)
            E("meta-data", [("android:name", "mg4.officina_comune"), ("android:value", 1)]),
            E("activity", [("android:name", PKG + ".MainActivity"), ("android:label", "Task Manager"),
                           ("android:exported", True), ("android:launchMode", 2),
                           ("android:excludeFromRecents", True), ("android:configChanges", Hex(config_changes))], [
                E("meta-data", [("android:name", "distractionOptimized"), ("android:value", True)]),
                E("intent-filter", [], [
                    E("action", [("android:name", "android.intent.action.MAIN")]),
                    E("category", [("android:name", "android.intent.category.LAUNCHER")]),
                ]),
            ]),
            E("activity", [("android:name", PKG + ".SettingsActivity"), ("android:label", "Task Manager"),
                           ("android:exported", False), ("android:excludeFromRecents", True),
                           ("android:configChanges", Hex(config_changes))], [
                E("meta-data", [("android:name", "distractionOptimized"), ("android:value", True)]),
            ]),
            E("service", [("android:name", PKG + ".KeyService"),
                          ("android:label", Ref(sid("a11y_label"))),
                          ("android:permission", "android.permission.BIND_ACCESSIBILITY_SERVICE"),
                          ("android:exported", True)], [
                E("intent-filter", [], [
                    E("action", [("android:name", "android.accessibilityservice.AccessibilityService")]),
                ]),
                E("meta-data", [("android:name", "android.accessibilityservice"),
                                ("android:resource", Ref(ID_XML_KEYS))]),
            ]),
            E("service", [("android:name", PKG + ".KeyMonitorService"), ("android:exported", False)]),
            E("service", [("android:name", PKG + ".UpdateJobService"),
                          ("android:permission", "android.permission.BIND_JOB_SERVICE"),
                          ("android:exported", True)]),
            E("receiver", [("android:name", PKG + ".InstallReceiver"), ("android:exported", False)]),
            E("receiver", [("android:name", PKG + ".UninstallReceiver"), ("android:exported", False)]),
            # 1.5.4: allarme alla scadenza dell'officina comune
            E("receiver", [("android:name", PKG + ".OfficinaReceiver"), ("android:exported", False)]),
            E("receiver", [("android:name", PKG + ".BootReceiver"), ("android:exported", True)], [
                E("intent-filter", [], [
                    E("action", [("android:name", "android.intent.action.BOOT_COMPLETED")]),
                    E("action", [("android:name", "android.intent.action.MY_PACKAGE_REPLACED")]),
                ]),
            ]),
        ]),
    ])

    a11y = E("accessibility-service", [
        ("android:description", Ref(sid("a11y_desc"))),
        ("android:accessibilityEventTypes", Hex(0x20)),       # typeWindowStateChanged
        ("android:accessibilityFeedbackType", Hex(0x10)),     # feedbackGeneric
        ("android:notificationTimeout", 100),
        ("android:accessibilityFlags", Hex(0x30)),            # flagRequestFilterKeyEvents | flagReportViewIds
        ("android:canRequestFilterKeyEvents", True),
        ("android:canRetrieveWindowContent", True),           # serve per premere "Forza interruzione"
    ])

    files = {
        "AndroidManifest.xml": axml(manifest),
        "res/xml/tm_keys.xml": axml(a11y),
        "resources.arsc": arsc([
            # tipo 1 (id 0x7F01…, come prima): icona per ogni densità; la predefinita è quella mdpi
            ("mipmap", ["ic", "ic_giorno"],
             [(None, {"ic": icon_name(160), "ic_giorno": icon_name(160, True)})]
             + [(dens, {"ic": icon_name(dens), "ic_giorno": icon_name(dens, True)}) for dens, _ in ICON_DENSITIES]),
            ("xml", ["tm_keys"], [(None, {"tm_keys": "res/xml/tm_keys.xml"})]),
            ("string", STRING_KEYS, STRING_CONFIGS),
        ]),
    }
    for dens, px in ICON_DENSITIES:
        for day in (False, True):
            icon_path = os.path.join(build, "ic%s-%d.png" % ("_giorno" if day else "", dens))
            icon(icon_path, px, day)
            files[icon_name(dens, day)] = open(icon_path, "rb").read()
    # 1.5.3: testo completo della licenza dentro l'APK, letto offline dalla voce Licenza
    files["assets/LICENSE"] = open("LICENSE", "rb").read()
    files["classes.dex"] = open(os.path.join(build, "classes.dex"), "rb").read()

    out = os.path.join(build, "unsigned.apk")
    with zipfile.ZipFile(out, "w") as z:
        for name in ["AndroidManifest.xml", "classes.dex", "resources.arsc"] + [icon_name(d) for d, _ in ICON_DENSITIES] + [
                     icon_name(d, True) for d, _ in ICON_DENSITIES] + ["res/xml/tm_keys.xml", "assets/LICENSE"]:
            stored = name == "resources.arsc" or name.endswith(".png")
            z.writestr(zipfile.ZipInfo(name, (2026, 10, 10, 12, 0, 0)), files[name],
                       compress_type=zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED)
    for name in ("AndroidManifest.xml", "resources.arsc", "res/xml/tm_keys.xml"):
        with open(os.path.join(build, os.path.basename(name) + ".bin"), "wb") as f:
            f.write(files[name])
    print("ok", out)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "build")
