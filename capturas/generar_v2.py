#!/usr/bin/env python3
"""Capturas fieles v2 Matrix (render del layout real; no es captura de dispositivo)."""
import math, random
from PIL import Image, ImageDraw, ImageFont, ImageFilter

W = 1080
import os
def _pick(*paths):
    for x in paths:
        if os.path.exists(x):
            return x
    return paths[-1]
FONT = _pick("/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf",
             "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
             "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf")
FONTB = _pick("/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf",
              "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
              "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf")
MONO = _pick("/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf",
             "/usr/share/fonts/truetype/liberation/LiberationMono-Regular.ttf")

def font(size, bold=False):
    return ImageFont.truetype(FONTB if bold else FONT, size)

def bg(h, light=False):
    img = Image.new("RGB", (W, h), (3, 36, 15))
    d = ImageDraw.Draw(img, "RGBA")
    top, bot = ((205, 238, 218), (238, 247, 239)) if light else ((10, 92, 34), (2, 26, 10))
    for y in range(h):
        t = y / h
        d.line([(0, y), (W, y)], fill=tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3)))
    glow = Image.new("RGBA", (W, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([W*0.62-620, h*0.10-460, W*0.62+620, h*0.10+460],
               fill=(25, 232, 92, 90 if light else 120))
    img = Image.alpha_composite(img.convert("RGBA"), glow.filter(ImageFilter.GaussianBlur(160)))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(20270101)
    f = ImageFont.truetype(MONO, 30)
    for x in range(10, W, 42):
        y = rnd.random() * h * 0.5
        for _ in range(6 + rnd.randrange(18)):
            if y >= h: break
            a = 6 + rnd.randrange(20)
            d.text((x, y), rnd.choice("01"), font=f,
                   fill=(13, 122, 53, a) if light else (125, 255, 158, a))
            y += 42
    return img

KEY = (95, 127, 99, 140); SPECIAL = (29, 58, 36, 90); PANEL = (6, 43, 18, 204)
CHIP = (46, 74, 51, 90); WHITE = (255, 255, 255, 255); MUTED = (230, 245, 233, 217)
GREEN = (46, 230, 107, 255); BLUE = (74, 144, 245, 255)

def rr(d, box, rad, fill):
    d.rounded_rectangle(box, rad, fill=fill)

def icon(d, kind, cx, cy, s, color=WHITE, accent=BLUE):
    """Iconos vectoriales espejo de Icons.java (caja 24)."""
    def X(v): return cx + (v - 12) * s / 24
    def Y(v): return cy + (v - 12) * s / 24
    wdt = max(3, int(s * 1.9 / 24))
    def line(x1, y1, x2, y2, c=color, w=wdt):
        d.line([(X(x1), Y(y1)), (X(x2), Y(y2))], fill=c, width=w)
        for px, py in [(x1, y1), (x2, y2)]:
            d.ellipse([X(px)-w/2, Y(py)-w/2, X(px)+w/2, Y(py)+w/2], fill=c)
    def rect(x1, y1, x2, y2, r=2.2, fill=None, outline=color):
        d.rounded_rectangle([X(x1), Y(y1), X(x2), Y(y2)], max(1,min(r*s/24,(X(x2)-X(x1))/2-1,(Y(y2)-Y(y1))/2-1)), fill=fill,
                            outline=outline, width=wdt if outline else 1)
    if kind == "grid":
        for x in (4, 13.4):
            for y in (4, 13.4):
                rect(x, y, x+6.6, y+6.6, fill=color, outline=None)
    elif kind == "clip":
        rect(5.5, 4.5, 18.5, 20.5, 2.4); rect(9, 2.8, 15, 6.4, 1.6)
        line(8.6, 11, 15.4, 11); line(8.6, 14.4, 15.4, 14.4); line(8.6, 17.8, 13, 17.8)
    elif kind == "translate":
        rect(2.6, 3.4, 15.4, 16.2, 2.6)
        line(5.6, 13.4, 9, 6.2); line(9, 6.2, 12.4, 13.4); line(6.8, 11, 11.2, 11)
        rect(11.4, 11.4, 21.4, 20.6, 2.4, fill=accent, outline=None)
        line(14.2, 14.4, 18.6, 14.4, WHITE); line(16.4, 14.4, 16.4, 18.2, WHITE)
        line(14.8, 16.8, 18, 16.8, WHITE)
    elif kind == "cursor":
        line(12, 4.5, 12, 19.5); line(9.2, 4.5, 14.8, 4.5); line(9.2, 19.5, 14.8, 19.5)
        d.polygon([(X(6.4), Y(9.4)), (X(3.4), Y(12)), (X(6.4), Y(14.6))], fill=color)
        d.polygon([(X(17.6), Y(9.4)), (X(20.6), Y(12)), (X(17.6), Y(14.6))], fill=color)
    elif kind == "mic":
        rect(9.2, 3, 14.8, 13.4, 2.8)
        d.arc([X(5.8), Y(6), X(18.2), Y(18.6)], 0, 180, fill=color, width=wdt)
        line(12, 18.6, 12, 21.4); line(8.8, 21.4, 15.2, 21.4)
    elif kind in ("shift", "caps"):
        pts = [(12,4.2),(19.4,11.6),(15.2,11.6),(15.2,19.6),(8.8,19.6),(8.8,11.6),(4.6,11.6)]
        pp = [(X(x), Y(y)) for x, y in pts]
        if kind == "caps":
            d.polygon(pp, fill=color); line(8.8, 21.6, 15.2, 21.6, GREEN)
        else:
            d.line(pp + [pp[0]], fill=color, width=wdt, joint="curve")
    elif kind == "delete":
        pts = [(9.2,5.4),(19.6,5.4),(21.2,7.2),(21.2,16.8),(19.6,18.6),(9.2,18.6),(3.4,12)]
        pp = [(X(x), Y(y)) for x, y in pts]
        d.line(pp + [pp[0]], fill=color, width=wdt, joint="curve")
        line(12.2, 9.6, 17, 14.4); line(17, 9.6, 12.2, 14.4)
    elif kind == "emoji":
        d.ellipse([X(3.4), Y(3.4), X(20.6), Y(20.6)], outline=color, width=wdt)
        for ex in (8.7, 15.3):
            d.ellipse([X(ex)-s*0.05, Y(10)-s*0.05, X(ex)+s*0.05, Y(10)+s*0.05], fill=color)
        d.arc([X(7.4), Y(10.8), X(16.6), Y(18.4)], 15, 165, fill=color, width=wdt)
    elif kind == "enter":
        line(4.5, 12, 18.6, 12); line(13.4, 6.2, 19.4, 12); line(13.4, 17.8, 19.4, 12)
    elif kind == "pin":
        d.ellipse([X(11), Y(3.8), X(20.2), Y(13)], fill=color)
        line(12.4, 11.6, 4.4, 19.6); line(9.6, 14.4, 13.8, 10.2)
    elif kind == "trash":
        line(4.5, 6.4, 19.5, 6.4); line(9.8, 4.2, 14.2, 4.2)
        line(6.2, 6.4, 7.2, 19.4); line(17.8, 6.4, 16.8, 19.4); line(7.2, 19.8, 16.8, 19.8)
        line(10, 10, 10.3, 17); line(14, 10, 13.7, 17)
    elif kind == "shield":
        pts = [(12,3.2),(19,5.6),(19,11.4),(16,18),(12,20.8),(8,18),(5,11.4),(5,5.6)]
        pp = [(X(x), Y(y)) for x, y in pts]
        d.line(pp + [pp[0]], fill=color, width=wdt, joint="curve")
        line(8.8, 12, 11.2, 14.4); line(11.2, 14.4, 15.4, 9.4)
    elif kind == "sparkle":
        pts = [(12,3.4),(13.8,9.4),(19.4,10.6),(13.8,12),(12,17.8),(10.2,12),(4.6,10.6),(10.2,9.4)]
        pp = [(X(x), Y(y)) for x, y in pts]
        d.line(pp + [pp[0]], fill=color, width=wdt, joint="curve")
        d.ellipse([X(18.6)-6, Y(17.6)-6, X(18.6)+6, Y(17.6)+6], fill=accent)

def toolbar(d, y=78):
    kinds = ["grid", "clip", "translate", "cursor"]
    for i, k in enumerate(kinds):
        icon(d, k, W*(i+0.5)/5, y, 78)
    cx = W*4.5/5
    d.ellipse([cx-66, y-66, cx+66, y+66], fill=KEY)
    icon(d, "mic", cx, y, 74)

def key(d, box, label, size=58, fill=KEY, color=WHITE, rad=26, bold=False):
    rr(d, box, rad, fill)
    d.text(((box[0]+box[2])/2, (box[1]+box[3])/2), label, font=font(size, bold),
           fill=color, anchor="mm")

def rows(d, y0, letters_rows, kh=134):
    m, gap = 14, 16
    y = y0
    for rowtxt in letters_rows:
        n = len(rowtxt); kw = (W - 2*m - (n-1)*gap) / n
        for i, ch in enumerate(rowtxt):
            x = m + i*(kw+gap)
            key(d, [x, y, x+kw, y+kh], ch)
        y += kh + gap
    return y

def bottom(d, y, kh=134):
    m, gap = 14, 16
    weights = [1.35, 0.8, 0.95, 3.6, 0.8, 1.45]
    unit = (W - 2*m - 5*gap) / sum(weights)
    x = m; boxes = []
    for wgt in weights:
        boxes.append([x, y, x+unit*wgt, y+kh]); x += unit*wgt + gap
    key(d, boxes[0], "?123", 46, SPECIAL, rad=74)
    key(d, boxes[1], "/", 54, SPECIAL)
    rr(d, boxes[2], 26, SPECIAL)
    icon(d, "emoji", (boxes[2][0]+boxes[2][2])/2, y+kh/2, 74)
    key(d, boxes[3], "Español", 46, KEY, MUTED)
    key(d, boxes[4], ".", 58, SPECIAL)
    rr(d, boxes[5], 74, BLUE)
    icon(d, "enter", (boxes[5][0]+boxes[5][2])/2, y+kh/2, 76, WHITE)
    return y + kh

def keyboard(suggest=False):
    h = 924 + (116 if suggest else 0)
    img = bg(h); d = ImageDraw.Draw(img, "RGBA")
    toolbar(d)
    y = 168
    if suggest:
        m, gap = 14, 16; kw = (W - 2*m - 2*gap) / 3
        for i, w in enumerate(["gracias", "grande", "gratis"]):
            x = m + i*(kw+gap)
            key(d, [x, y, x+kw, y+100], w, 42, CHIP, rad=50)
        y += 116
    y = rows(d, y, ["1234567890", "qwertyuiop", "asdfghjklñ"])
    # fila z con shift/borrar anchos oscuros
    m, gap, kh = 14, 16, 134
    weights = [1.45] + [1]*7 + [1.45]
    unit = (W - 2*m - 8*gap) / sum(weights)
    x = m
    rr(d, [x, y, x+unit*1.45, y+kh], 30, SPECIAL)
    icon(d, "shift", x+unit*1.45/2, y+kh/2, 74); x += unit*1.45 + gap
    for ch in "zxcvbnm":
        key(d, [x, y, x+unit, y+kh], ch); x += unit + gap
    rr(d, [x, y, x+unit*1.45, y+kh], 30, SPECIAL)
    icon(d, "delete", x+unit*1.45/2, y+kh/2, 74)
    y += kh + gap
    bottom(d, y)
    return img.convert("RGB")

def panel(title_kind, title):
    h = 980
    img = bg(h); d = ImageDraw.Draw(img, "RGBA")
    toolbar(d)
    rr(d, [20, 168, W-20, 940], 54, PANEL)
    icon(d, title_kind, 84, 238, 66, GREEN)
    d.text((132, 238), title, font=font(46, True), fill=WHITE, anchor="lm")
    key(d, [W-190, 196, W-52, 280], "ABC", 38, CHIP, rad=42)
    return img, d

def clipboard():
    img, d = panel("clip", "Portapapeles local")
    rr(d, [W-430, 196, W-210, 280], 42, CHIP)
    icon(d, "trash", W-384, 238, 44)
    d.text((W-348, 238), "Limpiar", font=font(36), fill=WHITE, anchor="lm")
    items = [("Hola, ¿cómo estás?", True), ("DevCenterX · herramientas gratis", False),
             ("https://devcenterx.vercel.app", False)]
    y = 316
    for txt, pinned in items:
        rr(d, [48, y, W-48, y+128], 42, CHIP)
        d.text((84, y+64), txt, font=font(40), fill=WHITE, anchor="lm")
        rr(d, [W-360, y+24, W-190, y+104], 40, (29, 122, 61, 153) if pinned else CHIP)
        icon(d, "pin", W-318, y+64, 42, GREEN if pinned else WHITE)
        d.text((W-288, y+64), "Fijado" if pinned else "Fijar", font=font(34), fill=WHITE, anchor="lm")
        icon(d, "trash", W-118, y+64, 48)
        y += 152
    d.text((W/2, y+70), "Toca una copia para pegarla · todo local",
           font=font(34), fill=MUTED, anchor="mm")
    return img.convert("RGB")

def translator():
    img, d = panel("translate", "Traductor local")
    pairs = ["ES\u2192EN", "EN\u2192ES", "ES\u2192PT", "ES\u2192FR"]
    x = 52
    for i, p in enumerate(pairs):
        rr(d, [x, 316, x+220, 400], 42, (29, 122, 61, 153) if i == 0 else CHIP)
        d.text((x+110, 358), p, font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 38), fill=WHITE, anchor="mm")
        x += 240
    d.text((56, 486), "hola, muchas gracias", font=font(46), fill=MUTED, anchor="lm")
    d.text((56, 576), "hello, thank you very much", font=font(52, True), fill=WHITE, anchor="lm")
    rr(d, [52, 660, 560, 752], 46, (29, 122, 61, 153))
    icon(d, "enter", 108, 706, 48, GREEN)
    d.text((148, 706), "Insertar traducción", font=font(38), fill=WHITE, anchor="lm")
    rr(d, [584, 660, 800, 752], 46, CHIP)
    icon(d, "trash", 632, 706, 44)
    d.text((668, 706), "Borrar", font=font(38), fill=WHITE, anchor="lm")
    d.text((W/2, 850), "Diccionario local · sin internet", font=font(34), fill=MUTED, anchor="mm")
    return img.convert("RGB")

def emojis():
    img, d = panel("emoji", "Emojis")
    cats = [("Caras", "😀 😁 😂 🤣 😊 😍 😘 😎"), ("Manos", "👍 👏 🙏 💪 👌 ✌️ 👋 ❤️")]
    y = 316
    try:
        ef = ImageFont.truetype("/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf", 109)
        color = True
    except Exception:
        ef = font(64); color = False
    for name, items in cats:
        d.text((56, y), name, font=font(38, True), fill=WHITE, anchor="lm")
        y += 56
        m, gap = 48, 14; kw = (W - 2*m - 7*gap) / 8
        for i, e in enumerate(items.split(" ")):
            x = m + i*(kw+gap)
            rr(d, [x, y, x+kw, y+118], 36, CHIP)
            d.text((x+kw/2, y+62), e, font=ef, anchor="mm", embedded_color=color)
        y += 152
    return img.convert("RGB")

def logo(size=720):
    img = Image.new("RGB", (size, size), (3, 36, 15))
    d = ImageDraw.Draw(img, "RGBA")
    s = size / 108
    def P(x, y): return (x*s, y*s)
    d.rounded_rectangle([P(4, 28), P(104, 80)], 12*s, fill=(10, 61, 26, 204),
                        outline=GREEN, width=int(2.4*s))
    for x, y in [(9,38),(80,38),(9,56),(80,56)]:
        d.rounded_rectangle([P(x, y), P(x+19, y+13)], 4*s, fill=(95, 127, 99, 140))
    d.line([P(41, 37), P(67, 63)], fill=GREEN, width=int(8*s))
    d.line([P(67, 37), P(41, 63)], fill=WHITE, width=int(8*s))
    for px, py in [(41,37),(67,63),(67,37),(41,63)]:
        r = 4*s
        d.ellipse([px*s-r, py*s-r, px*s+r, py*s+r], fill=GREEN if (px,py) in [(41,37),(67,63)] else WHITE)
    d.rounded_rectangle([P(38, 68), P(70, 76)], 4*s, fill=BLUE)
    return img

def settings():
    h = 2060
    img = bg(h); d = ImageDraw.Draw(img, "RGBA")
    lg = logo(170)
    img.paste(lg, (56, 70))
    d = ImageDraw.Draw(img, "RGBA")
    d.text((258, 128), "Teclado DevCenterX", font=font(62, True), fill=WHITE, anchor="lm")
    d.text((258, 196), "Matrix · local · privado · sin anuncios", font=font(36), fill=MUTED, anchor="lm")
    y = 292
    def card(hh):
        nonlocal y
        rr(d, [48, y, W-48, y+hh], 60, PANEL)
        top = y; y += hh + 36
        return top
    t = card(360)
    d.text((96, t+72), "Empieza en 2 toques", font=font(50, True), fill=WHITE, anchor="lm")
    d.text((96, t+140), "1. Actívalo en Android.  2. Elígelo como teclado.",
           font=font(36), fill=MUTED, anchor="lm")
    key(d, [96, t+186, W-96, t+262], "1 · Activar teclado", 40, BLUE, rad=38)
    key(d, [96, t+278, W-96, t+354], "2 · Elegir teclado", 40, CHIP, rad=38)
    t = card(620)
    d.text((96, t+66), "Todo incluido", font=font(46, True), fill=WHITE, anchor="lm")
    feats = [("clip", "Portapapeles", "Historial local, fijar y borrar"),
             ("translate", "Traductor", "ES a EN/PT/FR y EN a ES, sin internet"),
             ("mic", "Voz", "Dictado en español del teléfono"),
             ("sparkle", "Sugerencias", "Aprende solo en tu teléfono"),
             ("emoji", "Emojis", "Categorías y recientes")]
    fy = t + 150
    for k, name, desc in feats:
        icon(d, k, 130, fy, 66, GREEN)
        d.text((188, fy-24), name, font=font(40, True), fill=WHITE, anchor="lm")
        d.text((188, fy+28), desc, font=font(33), fill=MUTED, anchor="lm")
        fy += 92
    t = card(300)
    d.text((96, t+66), "Tema", font=font(46, True), fill=WHITE, anchor="lm")
    key(d, [96, t+126, W/2-16, t+226], "Matrix", 42, BLUE, rad=50)
    key(d, [W/2+16, t+126, W-96, t+226], "Claro", 42, CHIP, rad=50)
    t = card(300)
    icon(d, "shield", 130, t+76, 66, GREEN)
    d.text((188, t+76), "Privacidad de verdad", font=font(46, True), fill=WHITE, anchor="lm")
    d.text((96, t+160), "Sin internet, sin cuenta, sin anuncios.", font=font(37), fill=MUTED, anchor="lm")
    d.text((96, t+222), "Lo que escribes no sale de tu teléfono.", font=font(37), fill=MUTED, anchor="lm")
    d.text((W/2, h-56), "DevCenterX · Teclado 2.0.0", font=font(32), fill=MUTED, anchor="mm")
    return img.convert("RGB")

if __name__ == "__main__":
    import os
    out = os.path.dirname(os.path.abspath(__file__))
    keyboard().save(f"{out}/teclado-matrix.png")
    keyboard(True).save(f"{out}/teclado-sugerencias.png")
    clipboard().save(f"{out}/portapapeles-matrix.png")
    translator().save(f"{out}/traductor-matrix.png")
    emojis().save(f"{out}/emojis-matrix.png")
    settings().save(f"{out}/ajustes-matrix.png")
    logo().save(f"{out}/logo-v2.png")
    print("capturas v2 listas")
