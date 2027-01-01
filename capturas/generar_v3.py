#!/usr/bin/env python3
"""Capturas v3 EXACTAS a referencia 926x681 (render fiel, no dispositivo).
Medidas: barra 132px, 5 filas pitch 109.8px, tecla 79x92, gap 12.5, radio 18."""
import random, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter
W,H=926,681
FONT="/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf"
FONTB="/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"
MONO="/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf"
OUT=os.path.dirname(os.path.abspath(__file__))
def _pick(paths):
    for p in paths:
        if os.path.exists(p): return p
    return paths[-1]
FONT=_pick([FONT,"/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"])
FONTB=_pick([FONTB,"/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"])
def font(s,b=False): return ImageFont.truetype(FONTB if b else FONT,s)
KEY=(125,165,130,145); SPECIAL=(18,58,32,115); PANEL=(4,38,16,215); CHIP=(46,90,58,130)
WHITE=(255,255,255,255); MUTED=(225,245,230,220); GREEN=(46,230,107,255); BLUE=(91,156,245,255)
def bg():
    img=Image.new("RGB",(W,H),(3,36,15)); d=ImageDraw.Draw(img,"RGBA")
    top,bot=(9,105,36),(2,24,9)
    for y in range(H):
        t=y/H; d.line([(0,y),(W,y)],fill=tuple(int(top[i]+(bot[i]-top[i])*t) for i in range(3)))
    glow=Image.new("RGBA",(W,H),(0,0,0,0)); gd=ImageDraw.Draw(glow)
    gd.ellipse([W*0.63-520,-300,W*0.63+520,340],fill=(25,232,92,115))
    img=Image.alpha_composite(img.convert("RGBA"),glow.filter(ImageFilter.GaussianBlur(110)))
    d=ImageDraw.Draw(img,"RGBA"); rnd=random.Random(20270101); f=ImageFont.truetype(MONO,24)
    for x in range(8,W,34):
        y=rnd.random()*H*0.5
        for _ in range(6+rnd.randrange(16)):
            if y>=H: break
            d.text((x,y),rnd.choice("01"),font=f,fill=(125,255,158,4+rnd.randrange(11))); y+=34
    return img
def rr(d,box,rad,fill): d.rounded_rectangle(box,rad,fill=fill)
def icon(d,kind,cx,cy,s,color=WHITE,accent=BLUE):
    def X(v): return cx+(v-12)*s/24
    def Y(v): return cy+(v-12)*s/24
    wdt=max(3,int(s*1.9/24))
    def line(x1,y1,x2,y2,c=color,w=wdt):
        d.line([(X(x1),Y(y1)),(X(x2),Y(y2))],fill=c,width=w)
        for px,py in [(x1,y1),(x2,y2)]: d.ellipse([X(px)-w/2,Y(py)-w/2,X(px)+w/2,Y(py)+w/2],fill=c)
    def rect(x1,y1,x2,y2,r=2.2,fill=None,outline=color):
        d.rounded_rectangle([X(x1),Y(y1),X(x2),Y(y2)],max(1,min(r*s/24,(X(x2)-X(x1))/2-1,(Y(y2)-Y(y1))/2-1)),fill=fill,outline=outline,width=wdt if outline else 1)
    if kind=="grid":
        for x in (4,13.4):
            for y in (4,13.4): rect(x,y,x+6.6,y+6.6,fill=color,outline=None)
    elif kind=="clip":
        rect(5.5,4.5,18.5,20.5,2.4); rect(9,2.8,15,6.4,1.6)
        line(8.6,11,15.4,11); line(8.6,14.4,15.4,14.4); line(8.6,17.8,13,17.8)
    elif kind=="translate":
        rect(2.6,3.4,15.4,16.2,2.6); line(5.6,13.4,9,6.2); line(9,6.2,12.4,13.4); line(6.8,11,11.2,11)
        rect(11.4,11.4,21.4,20.6,2.4,fill=accent,outline=None)
        line(14.2,14.4,18.6,14.4,WHITE); line(16.4,14.4,16.4,18.2,WHITE); line(14.8,16.8,18,16.8,WHITE)
    elif kind=="cursor":
        line(12,4.5,12,19.5); line(9.2,4.5,14.8,4.5); line(9.2,19.5,14.8,19.5)
        d.polygon([(X(6.4),Y(9.4)),(X(3.4),Y(12)),(X(6.4),Y(14.6))],fill=color)
        d.polygon([(X(17.6),Y(9.4)),(X(20.6),Y(12)),(X(17.6),Y(14.6))],fill=color)
    elif kind=="mic":
        rect(9.2,3,14.8,13.4,2.8); d.arc([X(5.8),Y(6),X(18.2),Y(18.6)],0,180,fill=color,width=wdt)
        line(12,18.6,12,21.4); line(8.8,21.4,15.2,21.4)
    elif kind=="shift":
        pts=[(12,4.2),(19.4,11.6),(15.2,11.6),(15.2,19.6),(8.8,19.6),(8.8,11.6),(4.6,11.6)]
        pp=[(X(x),Y(y)) for x,y in pts]; d.line(pp+[pp[0]],fill=color,width=wdt,joint="curve")
    elif kind=="delete":
        pts=[(9.2,5.4),(19.6,5.4),(21.2,7.2),(21.2,16.8),(19.6,18.6),(9.2,18.6),(3.4,12)]
        pp=[(X(x),Y(y)) for x,y in pts]; d.line(pp+[pp[0]],fill=color,width=wdt,joint="curve")
        line(12.2,9.6,17,14.4); line(17,9.6,12.2,14.4)
    elif kind=="emoji":
        d.ellipse([X(3.4),Y(3.4),X(20.6),Y(20.6)],outline=color,width=wdt)
        for ex in (8.7,15.3): d.ellipse([X(ex)-s*0.05,Y(10)-s*0.05,X(ex)+s*0.05,Y(10)+s*0.05],fill=color)
        d.arc([X(7.4),Y(10.8),X(16.6),Y(18.4)],15,165,fill=color,width=wdt)
    elif kind=="enter":
        line(4.5,12,18.6,12); line(13.4,6.2,19.4,12); line(13.4,17.8,19.4,12)
    elif kind=="return":
        line(19.5,5.4,19.5,13.2); line(19.5,15.6,6.2,15.6); line(10.4,10.6,5.2,15.6); line(10.4,20.6,5.2,15.6)
    elif kind=="search":
        d.ellipse([X(4.2),Y(4.2),X(17),Y(17)],outline=color,width=wdt); line(15.4,15.4,20.4,20.4)
    elif kind=="settings":
        d.ellipse([X(8.8),Y(8.8),X(15.2),Y(15.2)],outline=color,width=wdt)
        import math
        for i in range(8):
            a=i*math.pi/4; line(12+math.cos(a)*5.6,12+math.sin(a)*5.6,12+math.cos(a)*8.2,12+math.sin(a)*8.2)
    elif kind=="pin":
        d.polygon([(X(9),Y(3.6)),(X(20.4),Y(3.6)),(X(20.4),Y(10)),(X(15.8),Y(13.4)),(X(15.8),Y(20.4)),(X(12.6),Y(20.4)),(X(12.6),Y(13.4)),(X(9),Y(10))],fill=color)
    elif kind=="back":
        line(19,12,5.4,12); line(11,5.4,4.6,12); line(11,18.6,4.6,12)
    elif kind=="pencil":
        pts=[(14.8,4.6),(19.4,9.2),(9.8,18.8),(4.6,19.4),(5.2,14.2)]
        pp=[(X(x),Y(y)) for x,y in pts]; d.line(pp+[pp[0]],fill=color,width=wdt,joint="curve")
        line(12.6,6.8,17.2,11.4); line(5.6,15.2,8.8,18.4)
    elif kind=="toggle":
        rect(2.8,7.4,21.2,16.6,4.6)
        d.ellipse([X(16.6)-s*0.12,Y(12)-s*0.12,X(16.6)+s*0.12,Y(12)+s*0.12],fill=accent)
    elif kind=="link":
        line(10.4,13.6,13.6,10.4)
        d.arc([X(3),Y(3),X(13),Y(13)],90,330,fill=color,width=wdt)
        d.arc([X(11),Y(11),X(21),Y(21)],270,150,fill=color,width=wdt)
    elif kind=="swap":
        line(4.6,8.6,17.8,8.6); line(14.4,5.2,18.2,8.6); line(14.4,12,18.2,8.6)
        line(19.4,15.4,6.2,15.4); line(9.6,12,5.8,15.4); line(9.6,18.8,5.8,15.4)
    elif kind=="check":
        line(4.8,12.6,9.8,17.4); line(9.8,17.4,19.2,6.6)
    elif kind=="trash":
        line(4.5,6.4,19.5,6.4); line(9.8,4.2,14.2,4.2); line(6.2,6.4,7.2,19.4); line(17.8,6.4,16.8,19.4); line(7.2,19.8,16.8,19.8)
def toolbar(d,mode="idle"):
    cy=66
    icon(d,"grid",57,cy,54)
    if mode=="suggest":
        for x,w in [(214,"b"),(463,"bien"),(688,"ni")]:
            d.text((x,cy),w,font=font(44),fill=WHITE,anchor="mm")
        for x in (340,586): d.line([(x,cy-34),(x,cy+34)],fill=(200,255,215,90),width=2)
    elif mode=="translate":
        d.text((463,cy),"ES→EN  hola  →  hello",font=font(36),fill=WHITE,anchor="mm")
    else:
        icon(d,"clip",260,cy,54); icon(d,"translate",463,cy,56); icon(d,"cursor",666,cy,54)
    d.ellipse([868-42,cy-42,868+42,cy+42],fill=KEY); icon(d,"mic",868,cy,52)
def key(d,box,label,size=52,fill=KEY,color=WHITE,rad=18):
    rr(d,box,rad,fill); d.text(((box[0]+box[2])/2,(box[1]+box[3])/2),label,font=font(size),fill=color,anchor="mm")
def keyboard(mode="idle"):
    img=bg(); d=ImageDraw.Draw(img,"RGBA")
    toolbar(d,"suggest" if mode=="typing" else "translate" if mode=="translate" else "idle")
    rows=["1234567890","qwertyuiop","asdfghjklñ"]
    y=132
    for row in rows:
        for i,ch in enumerate(row):
            x=12+i*91.5; key(d,[x,y+9,x+79,y+101],ch,50 if ch.isdigit() else 52)
        y+=109.8
    # z row
    rr(d,[12,y+9,135,y+101],18,SPECIAL); icon(d,"shift",73,y+55,56)
    for i,ch in enumerate("zxcvbnm"):
        x=148+i*91.5; key(d,[x,y+9,x+79,y+101],ch)
    rr(d,[789,y+9,914,y+101],18,SPECIAL); icon(d,"delete",851,y+55,56)
    y+=109.8
    # bottom exact weights
    boxes=[(12,135),(148,228),(240,320),(331,685),(697,777),(789,914)]
    key(d,[boxes[0][0],y+9,boxes[0][1],y+101],"?123",36,SPECIAL,rad=46)
    ctx="/" if mode=="idle" else ","
    key(d,[boxes[1][0],y+9,boxes[1][1],y+101],ctx,48,SPECIAL)
    rr(d,[boxes[2][0],y+9,boxes[2][1],y+101],18,SPECIAL); icon(d,"emoji",280,y+55,56)
    key(d,[boxes[3][0],y+9,boxes[3][1],y+101],"Español",36,KEY,MUTED)
    key(d,[boxes[4][0],y+9,boxes[4][1],y+101],".",52,SPECIAL)
    rr(d,[boxes[5][0],y+9,boxes[5][1],y+101],46,BLUE)
    icon(d,"enter" if mode=="idle" else "return",851,y+55,58)
    return img.convert("RGB")
def panel(kind,title):
    img=bg(); d=ImageDraw.Draw(img,"RGBA"); toolbar(d)
    rr(d,[8,140,W-8,H-8],28,PANEL)
    icon(d,kind,58,192,48,GREEN); d.text((96,192),title,font=font(36,True),fill=WHITE,anchor="lm")
    key(d,[W-140,162,W-32,222],"ABC",30,CHIP,rad=30)
    return img,d
def _wrap(d,text,f,maxw):
    words=[]
    for w in text.split():
        while d.textlength(w,font=f)>maxw and len(w)>4:
            cut=len(w)
            while cut>4 and d.textlength(w[:cut],font=f)>maxw: cut-=1
            words.append(w[:cut]); w=w[cut:]
        words.append(w)
    lines=[]; cur=""
    for w in words:
        t=(cur+" "+w).strip()
        if d.textlength(t,font=f)<=maxw or not cur: cur=t
        else: lines.append(cur); cur=w
    if cur: lines.append(cur)
    return lines
def clipboard():
    # Estilo captura Justin: cabecera con círculos translúcidos, título
    # grande, tarjetas verde-grisáceas muy redondeadas en 2 columnas.
    # Datos de ejemplo genéricos.
    img=bg(); d=ImageDraw.Draw(img,"RGBA")
    d.ellipse([14,14,118,118],fill=KEY); icon(d,"back",66,66,56)
    d.text((146,66),"Portapapeles",font=font(54),fill=WHITE,anchor="lm")
    d.ellipse([684,14,788,118],fill=KEY); icon(d,"toggle",736,66,56,WHITE,GREEN)
    d.ellipse([808,14,912,118],fill=KEY); icon(d,"pencil",860,66,54)
    cards=[("Hola, ¿cómo estás? Nos vemos mañana en la oficina.","ahora",True,False),
           ("https://ejemplo.com/devcenterx","hace 12 min",False,True),
           ("Recuerda comprar café y pan para toda la semana","hace 2 h",False,False),
           ("Herramientas gratis para todos, sin cuenta","hace 1 d",False,False)]
    cw,ch=438,332
    for i,(txt,when,pinned,isurl) in enumerate(cards):
        col,row=i%2,i//2; x=14+col*(cw+12); y=142+row*(ch+14)
        rr(d,[x,y,x+cw,y+ch],44,(95,127,99,150))
        ty=y+34
        if isurl:
            icon(d,"link",x+44,ty+16,40); ty+=58
        if pinned:
            icon(d,"pin",x+cw-42,y+46,38,GREEN)
        f=font(40)
        for line in _wrap(d,txt,f,cw-64)[:5]:
            d.text((x+32,ty),line,font=f,fill=WHITE); ty+=52
        d.text((x+32,y+ch-42),when,font=font(26),fill=MUTED)
    return img.convert("RGB")
def translator():
    # Estilo captura: píldoras idioma + campo borde azul + toolbar con
    # traductor en píldora azul + teclado comprimido, enter azul con check.
    # Pesos app: cabecera 176, toolbar 92, teclas 413 (total 681).
    img=bg(); d=ImageDraw.Draw(img,"RGBA")
    d.ellipse([14,10,102,98],fill=KEY); icon(d,"back",58,54,48)
    rr(d,[196,12,438,96],42,KEY); d.text((317,54),"Español",font=font(42),fill=WHITE,anchor="mm")
    icon(d,"swap",463,54,46)
    rr(d,[488,12,730,96],42,KEY); d.text((609,54),"Inglés",font=font(42),fill=WHITE,anchor="mm")
    rr(d,[14,104,912,174],35,(95,127,99,140))
    d.rounded_rectangle([14,104,912,174],35,outline=BLUE,width=4)
    d.text((44,126),"hola, gracias",font=font(36),fill=WHITE,anchor="lm")
    d.line([(306,112),(306,140)],fill=(255,150,140,255),width=4)
    d.text((44,156),"hello, thank you",font=font(27),fill=(170,205,255,255),anchor="lm")
    cy=222
    icon(d,"grid",66,cy,50)
    icon(d,"clip",278,cy,50)
    rr(d,[392,cy-34,534,cy+34],34,BLUE); icon(d,"translate",463,cy,50,WHITE,WHITE)
    icon(d,"cursor",648,cy,50)
    d.ellipse([818,cy-40,898,cy+40],fill=KEY); icon(d,"mic",858,cy,48)
    rows=["1234567890","qwertyuiop","asdfghjklñ"]
    y=268
    for row in rows:
        for i,ch in enumerate(row):
            x=12+i*91.5; key(d,[x,y,x+79,y+70],ch,42,rad=16)
        y+=82.6
    rr(d,[12,y,135,y+70],16,SPECIAL); icon(d,"shift",73,y+35,48)
    for i,ch in enumerate("zxcvbnm"):
        x=148+i*91.5; key(d,[x,y,x+79,y+70],ch,42,rad=16)
    rr(d,[789,y,914,y+70],16,SPECIAL); icon(d,"delete",851,y+35,48)
    y+=82.6
    boxes=[(12,135),(148,228),(240,320),(331,685),(697,777),(789,914)]
    key(d,[boxes[0][0],y,boxes[0][1],y+70],"?123",32,SPECIAL,rad=35)
    key(d,[boxes[1][0],y,boxes[1][1],y+70],",",42,SPECIAL,rad=16)
    rr(d,[boxes[2][0],y,boxes[2][1],y+70],16,SPECIAL); icon(d,"emoji",280,y+35,48)
    key(d,[boxes[3][0],y,boxes[3][1],y+70],"Español",32,KEY,MUTED,rad=16)
    key(d,[boxes[4][0],y,boxes[4][1],y+70],".",42,SPECIAL,rad=16)
    rr(d,[boxes[5][0],y,boxes[5][1],y+70],35,BLUE); icon(d,"check",851,y+35,50)
    return img.convert("RGB")
def menu():
    img,d=panel("grid","Menú DevCenterX")
    items=[("clip","Portapapeles"),("translate","Traductor"),("cursor","Editar texto"),("emoji","Emojis"),("search","Buscar emoji"),("settings","Ajustes")]
    for i,(k,label) in enumerate(items):
        col,row=i%3,i//3; x=28+col*294; y=244+row*196
        rr(d,[x,y,x+274,y+176],26,CHIP); icon(d,k,x+137,y+68,62)
        d.text((x+137,y+132),label,font=font(30),fill=WHITE,anchor="mm")
    return img.convert("RGB")
def emojis():
    img,d=panel("emoji","Emojis")
    cats=["Recientes","Caras","Manos","Cosas","Símbolos","Kaomoji"]; x=28
    for i,c in enumerate(cats):
        w=44+len(c)*17; rr(d,[x,240,x+w,296],28,(29,122,61,170) if i==1 else CHIP)
        d.text((x+w/2,268),c,font=font(27),fill=WHITE,anchor="mm"); x+=w+14
    items="😀 😁 😂 🤣 😊 😍 😘 😎 🤔 😴 😢 😭 😡 🥳 😇 🤩 😜 🙃 😌 🤗 🫡 🤯 🥹 😏".split()
    for i,e in enumerate(items):
        col,row=i%8,i//8; x=28+col*109; y=320+row*112
        rr(d,[x,y,x+96,y+96],20,CHIP)
        ef=ImageFont.truetype("/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf",109)
        layer=Image.new("RGBA",(140,140),(0,0,0,0))
        ImageDraw.Draw(layer).text((70,70),e,font=ef,anchor="mm",embedded_color=True)
        layer=layer.resize((64,64)); img.paste(layer,(x+16,y+16),layer); d=ImageDraw.Draw(img,"RGBA")
    return img.convert("RGB")

def logo(size=512):
    # Logo detallado v3.2: teclado completo en miniatura + X central + enter azul + binario
    img=Image.new("RGB",(size,size),(3,36,15)); d=ImageDraw.Draw(img,"RGBA"); s=size/108
    def P(x,y): return (x*s,y*s)
    rnd=random.Random(32); f=ImageFont.truetype(MONO,max(6,int(7*s)))
    for x in range(6,104,11):
        y=rnd.random()*22
        for _ in range(3):
            d.text(P(x,y),rnd.choice("01"),font=f,fill=(125,255,158,70)); y+=9
    glow=Image.new("RGBA",(size,size),(0,0,0,0)); gd=ImageDraw.Draw(glow)
    gd.ellipse([P(24,8),P(84,44)],fill=(25,232,92,90))
    img=Image.alpha_composite(img.convert("RGBA"),glow.filter(ImageFilter.GaussianBlur(int(6*s))))
    d=ImageDraw.Draw(img,"RGBA")
    d.rounded_rectangle([P(6,26),P(102,84)],11*s,fill=(8,52,22,225),outline=GREEN,width=max(2,int(1.8*s)))
    # fila 1: 5 teclas con punto
    for i in range(5):
        x=11+i*17.6
        d.rounded_rectangle([P(x,31),P(x+14.6,44)],3.5*s,fill=(125,165,130,150))
        d.ellipse([P(x+6.1,36.3),P(x+8.5,38.7)],fill=WHITE)
    # fila 2: teclas laterales + X central
    for x in (11,28.6,62.2,79.8):
        d.rounded_rectangle([P(x,47.5),P(x+14.6,62)],3.5*s,fill=(125,165,130,150))
        d.line([P(x+4.5,54.7),P(x+10.1,54.7)],fill=WHITE,width=max(2,int(1.6*s)))
    d.rounded_rectangle([P(46.2,47.5),P(60.8,62)],3.5*s,fill=GREEN)
    d.line([P(49.6,50.4),P(57.4,59.1)],fill=WHITE,width=max(2,int(3*s)))
    d.line([P(57.4,50.4),P(49.6,59.1)],fill=WHITE,width=max(2,int(3*s)))
    # fila 3: tecla, espacio, enter azul
    d.rounded_rectangle([P(11,65.5),P(25.6,79)],3.5*s,fill=(18,58,32,170))
    d.ellipse([P(17.1,70.8),P(19.5,73.2)],fill=WHITE)
    d.rounded_rectangle([P(28.6,65.5),P(70,79)],3.5*s,fill=(125,165,130,150))
    d.line([P(43,72.2),P(55.6,72.2)],fill=WHITE,width=max(2,int(1.8*s)))
    d.rounded_rectangle([P(73,65.5),P(97.4,79)],3.5*s,fill=BLUE)
    d.line([P(79,72.2),P(90,72.2)],fill=WHITE,width=max(2,int(2.4*s)))
    d.line([P(86.5,68.4),P(90.4,72.2),P(86.5,76)],fill=WHITE,width=max(2,int(2.4*s)),joint="curve")
    return img.convert("RGB")
def configuracion():
    img=Image.new("RGB",(926,1400),(3,36,15)); d=ImageDraw.Draw(img,"RGBA")
    for yy in range(1400):
        t=yy/1400; d.line([(0,yy),(926,yy)],fill=(int(9-7*t),int(105-81*t),int(36-27*t)))
    rnd=random.Random(7); mf=ImageFont.truetype(MONO,24)
    for x in range(8,926,34):
        y=rnd.random()*700
        for _ in range(14):
            if y>=1400: break
            d.text((x,y),rnd.choice("01"),font=mf,fill=(125,255,158,10)); y+=34
    lg=logo(190); img.paste(lg,(368,36)); d=ImageDraw.Draw(img,"RGBA")
    d.text((463,268),"Teclado DevCenterX",font=font(54,True),fill=WHITE,anchor="mm")
    d.text((463,322),"Español · Matrix · todo local y privado",font=font(30),fill=MUTED,anchor="mm")
    secs=[("Activar teclado","1 · Activar   2 · Elegir"),("Pruébalo aquí","Escribe algo bonito…"),
          ("Apariencia","Matrix · tamaño Exacto · fila de números"),("Escritura","Sugerencias · autocorrección · deslizar"),
          ("Funciones","Portapapeles · traductor · voz · emojis"),("Privacidad","Sin internet · sin cuenta · sin anuncios")]
    y=380
    for t,sub in secs:
        rr(d,[46,y,880,y+140],36,(4,38,16,225))
        d.text((86,y+42),t,font=font(38,True),fill=WHITE)
        d.text((86,y+96),sub,font=font(29),fill=MUTED); y+=164
    return img.convert("RGB")
if __name__=="__main__":
    logo().save(f"{OUT}/logo.png")
    keyboard("idle").save(f"{OUT}/teclado-exacto.png")
    keyboard("typing").save(f"{OUT}/teclado-escribiendo.png")
    translator().save(f"{OUT}/teclado-traductor.png")
    clipboard().save(f"{OUT}/teclado-portapapeles.png")
    menu().save(f"{OUT}/teclado-menu.png")
    emojis().save(f"{OUT}/teclado-emojis.png")
    configuracion().save(f"{OUT}/configuracion.png")
    print("capturas 926x681 listas")
