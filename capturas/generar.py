#!/usr/bin/env python3
"""Vistas previas fieles al layout/tema del teclado (no son capturas de dispositivo)."""
from PIL import Image, ImageDraw, ImageFont
import os

OUT = os.path.dirname(os.path.abspath(__file__))
W, H = 900, 1600

def font(size, bold=False):
    paths = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    ]
    for p in paths:
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()

DARK = dict(surface="#0a0f16", low="#111823", cont="#151e2a", high="#1c2735", highest="#243040",
            on="#e9eef5", variant="#9aa6b6", primary="#ff6257", on_primary="#5f0f0a",
            pcont="#7a1a14", on_pcont="#ffdad4", scont="#1a4d7a", on_scont="#d3e4ff")
LIGHT = dict(surface="#eef1f4", low="#f2f5f8", cont="#e9edf2", high="#e2e8ef", highest="#dbe2ea",
             on="#16212e", variant="#4a5767", primary="#b3261e", on_primary="#ffffff",
             pcont="#ffdad4", on_pcont="#3d0a07", scont="#d3e4ff", on_scont="#001c38")

def rr(d, box, r, fill):
    d.rounded_rectangle(box, radius=r, fill=fill)

def center(d, box, text, f, fill):
    x0, y0, x1, y1 = box
    bb = d.textbbox((0, 0), text, font=f)
    d.text(((x0 + x1 - (bb[2] - bb[0])) / 2, (y0 + y1 - (bb[3] - bb[1])) / 2 - 2), text, font=f, fill=fill)

def keyboard(t, name, panel=None):
    img = Image.new("RGB", (W, H), t["surface"])
    d = ImageDraw.Draw(img)
    # App de fondo
    d.text((48, 70), "Mensajes", font=font(44, True), fill=t["on"])
    rr(d, (48, 160, 640, 300), 36, t["scont"])
    d.text((80, 195), "¿Ya probaste el teclado", font=font(34), fill=t["on_scont"])
    d.text((80, 240), "DevCenterX?", font=font(34), fill=t["on_scont"])
    rr(d, (48, 560, 852, 680), 32, t["low"])
    d.text((80, 600), "Hola, gracias|", font=font(36), fill=t["on"])
    # Teclado
    y = 700
    d.rectangle((0, y, W, H), fill=t["surface"])
    chips = ["DevCenterX", "▣ Copias", "⇄ Traducir", "◉ Voz", "☺ Emojis", "⚙"]
    x = 16
    for i, c in enumerate(chips):
        w = 170 if i == 0 else (150 if len(c) > 4 else 70)
        if i == 0:
            center(d, (x, y + 8, x + w, y + 72), c, font(26, True), t["primary"])
        else:
            active = (panel == "clip" and i == 1) or (panel == "translate" and i == 2)
            rr(d, (x, y + 8, x + w, y + 72), 32, t["pcont"] if active else t["cont"])
            center(d, (x, y + 8, x + w, y + 72), c, font(25), t["on_pcont"] if active else t["variant"])
        x += w + 10
    y += 84
    for i, s in enumerate(["gracias", "grande", "gratis"]):
        x0 = 16 + i * 292
        rr(d, (x0, y, x0 + 276, y + 72), 36, t["low"])
        center(d, (x0, y, x0 + 276, y + 72), s, font(32, i == 0), t["on"])
    y += 88
    if panel == "translate":
        rr(d, (16, y, W - 16, y + 190), 36, t["scont"])
        for i, p in enumerate(["ES→EN", "EN→ES", "ES→PT", "ES→FR"]):
            x0 = 36 + i * 150
            rr(d, (x0, y + 16, x0 + 136, y + 72), 28, t["pcont"] if i == 0 else t["cont"])
            center(d, (x0, y + 16, x0 + 136, y + 72), p, font(24), t["on_pcont"] if i == 0 else t["variant"])
        d.text((650, y + 28), "Local, sin internet", font=font(22), fill=t["variant"])
        d.text((44, y + 86), "hola, gracias", font=font(32), fill=t["on_scont"])
        d.text((44, y + 130), "Hello thank you", font=font(34, True), fill=t["on_scont"])
        y += 206
    if panel == "clip":
        items = ["★ devcenterx-tools.vercel.app", "Hola, ¿cómo estás?", "Reunión mañana a las 10"]
        for it in items:
            rr(d, (16, y, W - 16, y + 96), 28, t["low"])
            d.text((44, y + 28), it, font=font(30), fill=t["on"])
            y += 112
        y += 8
    rows = ["1234567890", "qwertyuiop", "asdfghjklñ"]
    for r_i, row in enumerate(rows):
        kh = 74 if r_i == 0 else 96
        kw = (W - 32) / len(row)
        for i, ch in enumerate(row):
            x0 = 16 + i * kw
            rr(d, (x0 + 3, y, x0 + kw - 3, y + kh), 20, t["cont"] if r_i == 0 else t["low"])
            center(d, (x0, y, x0 + kw, y + kh), ch, font(30 if r_i == 0 else 38),
                   t["variant"] if r_i == 0 else t["on"])
        y += kh + 10
    # Fila shift
    keys = [("⇧", 1.4, t["cont"])] + [(c, 1, t["low"]) for c in "zxcvbnm"] + [("⌫", 1.4, t["cont"])]
    total = sum(k[1] for k in keys); x = 16
    for label, wt, fill in keys:
        kw = (W - 32) * wt / total
        rr(d, (x + 3, y, x + kw - 3, y + 96), 20, fill)
        center(d, (x, y, x + kw, y + 96), label, font(38), t["on"])
        x += kw
    y += 106
    bottom = [("?123", 1.5, t["cont"], t["on"]), (",", 1, t["cont"], t["on"]),
              ("Español · DevCenterX", 4.2, t["low"], t["variant"]),
              (".", 1, t["cont"], t["on"]), ("↵", 1.5, t["primary"], t["on_primary"])]
    total = sum(k[1] for k in bottom); x = 16
    for label, wt, fill, fg in bottom:
        kw = (W - 32) * wt / total
        rr(d, (x + 3, y, x + kw - 3, y + 96), 48 if wt > 2 or label == "↵" else 20, fill)
        center(d, (x, y, x + kw, y + 96), label, font(26 if len(label) > 3 else 36), fg)
        x += kw
    img.save(os.path.join(OUT, name))
    print(name)

def settings():
    t = DARK
    img = Image.new("RGB", (W, H), t["surface"])
    d = ImageDraw.Draw(img)
    d.text((48, 70), "Teclado DevCenterX", font=font(52, True), fill=t["on"])
    d.text((48, 140), "Tu súper teclado: local, privado y Material You.", font=font(28), fill=t["variant"])
    rr(d, (48, 220, 852, 560), 48, t["pcont"])
    d.text((88, 260), "Empieza en 2 toques", font=font(40, True), fill=t["on_pcont"])
    d.text((88, 320), "1. Actívalo en Android.  2. Elígelo.", font=font(28), fill=t["on_pcont"])
    rr(d, (88, 380, 812, 460), 40, t["primary"])
    center(d, (88, 380, 812, 460), "1 · Activar teclado", font(30), t["on_primary"])
    rr(d, (88, 476, 812, 556 - 16), 40, t["high"])
    center(d, (88, 476, 812, 540), "2 · Elegir teclado", font(30), t["on"])
    rr(d, (48, 600, 852, 900), 48, t["low"])
    d.text((88, 640), "Todo incluido", font=font(38, True), fill=t["on"])
    feats = ["▣ Portapapeles local", "⇄ Traductor sin internet", "◉ Dictado por voz",
             "✦ Sugerencias que aprenden", "☺ Emojis y recientes", "123 Números y acentos"]
    for i, f in enumerate(feats):
        d.text((88, 710 + i * 34), f, font=font(28), fill=t["on"])
    rr(d, (48, 940, 852, 1220), 48, t["low"])
    d.text((88, 980), "Tema Material You", font=font(38, True), fill=t["on"])
    for i, label in enumerate(["Auto", "Claro", "Oscuro"]):
        x0 = 88 + i * 248
        rr(d, (x0, 1060, x0 + 224, 1144), 42, t["primary"] if i == 0 else t["high"])
        center(d, (x0, 1060, x0 + 224, 1144), label, font(30),
               t["on_primary"] if i == 0 else t["on"])
    rr(d, (48, 1260, 852, 1500), 48, t["scont"])
    d.text((88, 1300), "Privacidad de verdad", font=font(38, True), fill=t["on_scont"])
    d.text((88, 1360), "Sin internet, sin cuenta, sin anuncios.", font=font(28), fill=t["on_scont"])
    d.text((88, 1404), "Lo que escribes no sale de tu teléfono.", font=font(28), fill=t["on_scont"])
    img.save(os.path.join(OUT, "ajustes-oscuro.png"))
    print("ajustes-oscuro.png")

keyboard(DARK, "teclado-oscuro.png")
keyboard(LIGHT, "teclado-claro.png")
keyboard(DARK, "traductor-oscuro.png", panel="translate")
keyboard(DARK, "portapapeles-oscuro.png", panel="clip")
settings()
