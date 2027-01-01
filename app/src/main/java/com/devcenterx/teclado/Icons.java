package com.devcenterx.teclado;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Iconos vectoriales propios (equivalente SVG dibujado en Canvas):
 * trazos nítidos, grosor y redondeo consistentes. Nunca emojis ni glifos.
 * Cada icono vive en una caja 24x24 y escala a cualquier tamaño.
 */
final class Icons {
    enum Kind {
        GRID, CLIPBOARD, TRANSLATE, CURSOR, MIC, SHIFT, CAPS, DELETE, EMOJI,
        ENTER, PIN, TRASH, CLOSE, CHECK, SETTINGS, HIDE, GLOBE, LOCK, COPY,
        CUT, PASTE, SELECT_ALL, ARROW_LEFT, ARROW_RIGHT, ARROW_UP, ARROW_DOWN,
        KEYBOARD, SHIELD, SPARKLE, LOGO, RETURN, SEARCH, HAND, SOUND,
        BACK, PENCIL, LINK, SWAP, TOGGLE_ON, TOGGLE_OFF
    }

    static final class IconView extends View {
        private final Kind kind;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int color;
        private int accent;

        IconView(Context ctx, Kind kind, int color) {
            super(ctx);
            this.kind = kind;
            this.color = color;
            this.accent = color;
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            fill.setStyle(Paint.Style.FILL);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void setColors(int color, int accent) {
            this.color = color;
            this.accent = accent;
            invalidate();
        }

        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight()) / 24f;
            cv.save();
            cv.translate((getWidth() - 24f * s) / 2f, (getHeight() - 24f * s) / 2f);
            cv.scale(s, s);
            stroke.setColor(color);
            stroke.setAlpha(255);
            stroke.setStrokeWidth(1.9f);
            fill.setColor(color);
            fill.setAlpha(255);
            drawIcon(cv);
            cv.restore();
        }

        private void line(Canvas cv, float x1, float y1, float x2, float y2) {
            cv.drawLine(x1, y1, x2, y2, stroke);
        }

        private void rrect(Canvas cv, float l, float t, float r, float b, float rad, boolean filled) {
            cv.drawRoundRect(new RectF(l, t, r, b), rad, rad, filled ? fill : stroke);
        }

        private void drawIcon(Canvas cv) {
            switch (kind) {
                case GRID:
                    fill.setColor(color);
                    rrect(cv, 4, 4, 10.6f, 10.6f, 2.2f, true);
                    rrect(cv, 13.4f, 4, 20, 10.6f, 2.2f, true);
                    rrect(cv, 4, 13.4f, 10.6f, 20, 2.2f, true);
                    rrect(cv, 13.4f, 13.4f, 20, 20, 2.2f, true);
                    break;
                case CLIPBOARD:
                    rrect(cv, 5.5f, 4.5f, 18.5f, 20.5f, 2.4f, false);
                    rrect(cv, 9, 2.8f, 15, 6.4f, 1.6f, false);
                    line(cv, 8.6f, 11, 15.4f, 11);
                    line(cv, 8.6f, 14.4f, 15.4f, 14.4f);
                    line(cv, 8.6f, 17.8f, 13, 17.8f);
                    break;
                case TRANSLATE: {
                    // Dos paneles con «A» y caracteres: traducir entre idiomas.
                    rrect(cv, 2.6f, 3.4f, 15.4f, 16.2f, 2.6f, false);
                    Path a = new Path();
                    a.moveTo(5.6f, 13.4f); a.lineTo(9, 6.2f); a.lineTo(12.4f, 13.4f);
                    a.moveTo(6.8f, 11f); a.lineTo(11.2f, 11f);
                    cv.drawPath(a, stroke);
                    fill.setColor(accent);
                    rrect(cv, 11.4f, 11.4f, 21.4f, 20.6f, 2.4f, true);
                    stroke.setColor(0xffffffff);
                    line(cv, 14.2f, 14.4f, 18.6f, 14.4f);
                    line(cv, 16.4f, 14.4f, 16.4f, 18.2f);
                    line(cv, 14.8f, 16.8f, 18f, 16.8f);
                    break;
                }
                case CURSOR:
                    // Cursor de texto con flechas laterales (editar texto).
                    line(cv, 12, 4.5f, 12, 19.5f);
                    line(cv, 9.2f, 4.5f, 14.8f, 4.5f);
                    line(cv, 9.2f, 19.5f, 14.8f, 19.5f);
                    Path l = new Path();
                    l.moveTo(6.4f, 9.4f); l.lineTo(3.4f, 12); l.lineTo(6.4f, 14.6f); l.close();
                    cv.drawPath(l, fill);
                    Path r = new Path();
                    r.moveTo(17.6f, 9.4f); r.lineTo(20.6f, 12); r.lineTo(17.6f, 14.6f); r.close();
                    cv.drawPath(r, fill);
                    break;
                case MIC:
                    rrect(cv, 9.2f, 3, 14.8f, 13.4f, 2.8f, false);
                    Path arc = new Path();
                    arc.moveTo(5.8f, 11.4f);
                    arc.cubicTo(5.8f, 16.4f, 8.4f, 18.6f, 12, 18.6f);
                    arc.cubicTo(15.6f, 18.6f, 18.2f, 16.4f, 18.2f, 11.4f);
                    cv.drawPath(arc, stroke);
                    line(cv, 12, 18.6f, 12, 21.4f);
                    line(cv, 8.8f, 21.4f, 15.2f, 21.4f);
                    break;
                case SHIFT:
                case CAPS: {
                    Path p = new Path();
                    p.moveTo(12, 4.2f); p.lineTo(19.4f, 11.6f); p.lineTo(15.2f, 11.6f);
                    p.lineTo(15.2f, 19.6f); p.lineTo(8.8f, 19.6f); p.lineTo(8.8f, 11.6f);
                    p.lineTo(4.6f, 11.6f); p.close();
                    if (kind == Kind.CAPS) { fill.setColor(color); cv.drawPath(p, fill); }
                    else cv.drawPath(p, stroke);
                    if (kind == Kind.CAPS) {
                        stroke.setColor(accent);
                        line(cv, 8.8f, 21.6f, 15.2f, 21.6f);
                    }
                    break;
                }
                case DELETE: {
                    Path p = new Path();
                    p.moveTo(9.2f, 5.4f); p.lineTo(19.6f, 5.4f);
                    p.quadTo(21.2f, 5.4f, 21.2f, 7.2f);
                    p.lineTo(21.2f, 16.8f);
                    p.quadTo(21.2f, 18.6f, 19.6f, 18.6f);
                    p.lineTo(9.2f, 18.6f); p.lineTo(3.4f, 12); p.close();
                    cv.drawPath(p, stroke);
                    line(cv, 12.2f, 9.6f, 17, 14.4f);
                    line(cv, 17, 9.6f, 12.2f, 14.4f);
                    break;
                }
                case EMOJI:
                    cv.drawCircle(12, 12, 8.6f, stroke);
                    fill.setColor(color);
                    cv.drawCircle(8.7f, 10, 1.25f, fill);
                    cv.drawCircle(15.3f, 10, 1.25f, fill);
                    Path smile = new Path();
                    smile.moveTo(7.6f, 14.2f);
                    smile.cubicTo(9.4f, 16.6f, 14.6f, 16.6f, 16.4f, 14.2f);
                    cv.drawPath(smile, stroke);
                    break;
                case ENTER:
                    line(cv, 4.5f, 12, 18.6f, 12);
                    Path ah = new Path();
                    ah.moveTo(13.4f, 6.2f); ah.lineTo(19.4f, 12); ah.lineTo(13.4f, 17.8f);
                    cv.drawPath(ah, stroke);
                    break;
                case RETURN: {
                    // Enter de texto normal (captura escribiendo): flecha que vuelve.
                    Path rp = new Path();
                    rp.moveTo(19.5f, 5.4f); rp.lineTo(19.5f, 13.2f);
                    rp.quadTo(19.5f, 15.6f, 17.1f, 15.6f);
                    rp.lineTo(6.2f, 15.6f);
                    cv.drawPath(rp, stroke);
                    Path rh = new Path();
                    rh.moveTo(10.4f, 10.6f); rh.lineTo(5.2f, 15.6f); rh.lineTo(10.4f, 20.6f);
                    cv.drawPath(rh, stroke);
                    break;
                }
                case SEARCH:
                    cv.drawCircle(10.6f, 10.6f, 6.4f, stroke);
                    line(cv, 15.4f, 15.4f, 20.4f, 20.4f);
                    break;
                case HAND: {
                    Path hp = new Path();
                    hp.moveTo(8, 20.4f); hp.lineTo(8, 11.4f);
                    hp.cubicTo(8, 9.6f, 10.6f, 9.4f, 11, 11);
                    hp.lineTo(11, 6.2f);
                    hp.cubicTo(11, 4.4f, 13.8f, 4.4f, 13.8f, 6.2f);
                    hp.lineTo(13.8f, 10.4f);
                    hp.cubicTo(15.4f, 8.8f, 18.6f, 9.8f, 18.4f, 12.4f);
                    hp.cubicTo(18.2f, 16.8f, 16, 20.4f, 13, 20.4f);
                    hp.close();
                    cv.drawPath(hp, stroke);
                    break;
                }
                case SOUND:
                    Path sp2 = new Path();
                    sp2.moveTo(4.4f, 9.6f); sp2.lineTo(8.4f, 9.6f); sp2.lineTo(14, 5.2f);
                    sp2.lineTo(14, 18.8f); sp2.lineTo(8.4f, 14.4f); sp2.lineTo(4.4f, 14.4f);
                    sp2.close();
                    cv.drawPath(sp2, stroke);
                    Path sw = new Path();
                    sw.moveTo(16.8f, 9.2f);
                    sw.cubicTo(18.6f, 10.8f, 18.6f, 13.2f, 16.8f, 14.8f);
                    cv.drawPath(sw, stroke);
                    break;
                case PIN: {
                    // Chincheta clásica rellena, legible en pequeño.
                    Path pin = new Path();
                    pin.moveTo(9, 3.6f); pin.lineTo(20.4f, 3.6f); pin.lineTo(20.4f, 10);
                    pin.lineTo(15.8f, 13.4f); pin.lineTo(15.8f, 20.4f);
                    pin.lineTo(12.6f, 20.4f); pin.lineTo(12.6f, 13.4f);
                    pin.lineTo(9, 10); pin.close();
                    fill.setColor(color);
                    cv.drawPath(pin, fill);
                    break;
                }
                case TRASH:
                    line(cv, 4.5f, 6.4f, 19.5f, 6.4f);
                    line(cv, 9.4f, 6.4f, 9.8f, 4.2f);
                    line(cv, 14.6f, 6.4f, 14.2f, 4.2f);
                    line(cv, 9.8f, 4.2f, 14.2f, 4.2f);
                    Path bin = new Path();
                    bin.moveTo(6.2f, 6.4f); bin.lineTo(7.2f, 19.4f);
                    bin.quadTo(7.4f, 20.6f, 8.6f, 20.6f);
                    bin.lineTo(15.4f, 20.6f);
                    bin.quadTo(16.6f, 20.6f, 16.8f, 19.4f);
                    bin.lineTo(17.8f, 6.4f);
                    cv.drawPath(bin, stroke);
                    line(cv, 10, 10, 10.3f, 17);
                    line(cv, 14, 10, 13.7f, 17);
                    break;
                case CLOSE:
                    line(cv, 6, 6, 18, 18);
                    line(cv, 18, 6, 6, 18);
                    break;
                case CHECK: {
                    Path ck = new Path();
                    ck.moveTo(4.8f, 12.6f); ck.lineTo(9.8f, 17.4f); ck.lineTo(19.2f, 6.6f);
                    cv.drawPath(ck, stroke);
                    break;
                }
                case SETTINGS: {
                    cv.drawCircle(12, 12, 3.2f, stroke);
                    for (int i = 0; i < 8; i++) {
                        double ang = i * Math.PI / 4;
                        float x1 = 12 + (float) Math.cos(ang) * 5.6f;
                        float y1 = 12 + (float) Math.sin(ang) * 5.6f;
                        float x2 = 12 + (float) Math.cos(ang) * 8.2f;
                        float y2 = 12 + (float) Math.sin(ang) * 8.2f;
                        line(cv, x1, y1, x2, y2);
                    }
                    break;
                }
                case HIDE: {
                    Path ch = new Path();
                    ch.moveTo(5, 9.5f); ch.lineTo(12, 16.5f); ch.lineTo(19, 9.5f);
                    cv.drawPath(ch, stroke);
                    break;
                }
                case GLOBE:
                    cv.drawCircle(12, 12, 8.6f, stroke);
                    cv.drawOval(new RectF(7.6f, 3.4f, 16.4f, 20.6f), stroke);
                    line(cv, 3.8f, 9.2f, 20.2f, 9.2f);
                    line(cv, 3.8f, 14.8f, 20.2f, 14.8f);
                    break;
                case LOCK:
                    rrect(cv, 5.4f, 10.4f, 18.6f, 20.4f, 2.4f, false);
                    Path sh = new Path();
                    sh.moveTo(8.4f, 10.4f); sh.lineTo(8.4f, 7.6f);
                    sh.cubicTo(8.4f, 4.8f, 15.6f, 4.8f, 15.6f, 7.6f);
                    sh.lineTo(15.6f, 10.4f);
                    cv.drawPath(sh, stroke);
                    fill.setColor(color);
                    cv.drawCircle(12, 15.4f, 1.7f, fill);
                    break;
                case COPY:
                    rrect(cv, 8.6f, 8.6f, 20, 20, 2.2f, false);
                    Path cp = new Path();
                    cp.moveTo(15.4f, 8.6f); cp.lineTo(15.4f, 6.2f);
                    cp.quadTo(15.4f, 4.6f, 13.8f, 4.6f);
                    cp.lineTo(6.2f, 4.6f);
                    cp.quadTo(4.6f, 4.6f, 4.6f, 6.2f);
                    cp.lineTo(4.6f, 13.8f);
                    cp.quadTo(4.6f, 15.4f, 6.2f, 15.4f);
                    cp.lineTo(8.6f, 15.4f);
                    cv.drawPath(cp, stroke);
                    break;
                case CUT:
                    cv.drawCircle(6.4f, 6.4f, 2.8f, stroke);
                    cv.drawCircle(6.4f, 17.6f, 2.8f, stroke);
                    line(cv, 8.6f, 8.2f, 19.6f, 18.6f);
                    line(cv, 8.6f, 15.8f, 19.6f, 5.4f);
                    break;
                case PASTE:
                    rrect(cv, 5.5f, 4.5f, 18.5f, 20.5f, 2.4f, false);
                    rrect(cv, 9, 2.8f, 15, 6.4f, 1.6f, false);
                    line(cv, 12, 10.4f, 12, 16.4f);
                    Path pa = new Path();
                    pa.moveTo(9.2f, 13.8f); pa.lineTo(12, 16.8f); pa.lineTo(14.8f, 13.8f);
                    cv.drawPath(pa, stroke);
                    break;
                case SELECT_ALL:
                    rrect(cv, 4, 4, 20, 20, 2.6f, false);
                    line(cv, 8, 9, 16, 9);
                    line(cv, 8, 12.6f, 16, 12.6f);
                    line(cv, 8, 16.2f, 13, 16.2f);
                    break;
                case BACK: case ARROW_LEFT: case ARROW_RIGHT: case ARROW_UP: case ARROW_DOWN: {
                    cv.save();
                    cv.translate(12, 12);
                    float rot = kind == Kind.ARROW_RIGHT ? 0
                            : kind == Kind.ARROW_DOWN ? 90
                            : kind == Kind.ARROW_UP ? 270 : 180;
                    cv.rotate(rot);
                    line(cv, -7.4f, 0, 6.6f, 0);
                    Path ah2 = new Path();
                    ah2.moveTo(1.6f, -5.4f); ah2.lineTo(7.4f, 0); ah2.lineTo(1.6f, 5.4f);
                    cv.drawPath(ah2, stroke);
                    cv.restore();
                    break;
                }
                case KEYBOARD:
                    rrect(cv, 2.8f, 6, 21.2f, 18, 2.6f, false);
                    fill.setColor(color);
                    float[] xs = {6, 9.4f, 12.8f, 16.2f};
                    for (float x : xs) cv.drawCircle(x, 10, 1.05f, fill);
                    for (float x : xs) cv.drawCircle(x, 13.4f, 1.05f, fill);
                    rrect(cv, 8.4f, 15.6f, 15.6f, 16.9f, 0.65f, true);
                    break;
                case SHIELD: {
                    Path sd = new Path();
                    sd.moveTo(12, 3.2f); sd.lineTo(19, 5.6f); sd.lineTo(19, 11.4f);
                    sd.cubicTo(19, 16.4f, 15.8f, 19.4f, 12, 20.8f);
                    sd.cubicTo(8.2f, 19.4f, 5, 16.4f, 5, 11.4f);
                    sd.lineTo(5, 5.6f); sd.close();
                    cv.drawPath(sd, stroke);
                    Path ck2 = new Path();
                    ck2.moveTo(8.8f, 12); ck2.lineTo(11.2f, 14.4f); ck2.lineTo(15.4f, 9.4f);
                    cv.drawPath(ck2, stroke);
                    break;
                }
                case SPARKLE: {
                    Path sp = new Path();
                    sp.moveTo(12, 3.4f);
                    sp.quadTo(13.4f, 9.2f, 19.4f, 10.6f);
                    sp.quadTo(13.4f, 12, 12, 17.8f);
                    sp.quadTo(10.6f, 12, 4.6f, 10.6f);
                    sp.quadTo(10.6f, 9.2f, 12, 3.4f);
                    cv.drawPath(sp, stroke);
                    fill.setColor(accent);
                    cv.drawCircle(18.6f, 17.6f, 1.5f, fill);
                    break;
                }
                case PENCIL: {
                    // Lápiz diagonal como captura: cuerpo, punta y borrador.
                    Path body = new Path();
                    body.moveTo(14.8f, 4.6f); body.lineTo(19.4f, 9.2f);
                    body.lineTo(9.8f, 18.8f); body.lineTo(4.6f, 19.4f);
                    body.lineTo(5.2f, 14.2f); body.close();
                    cv.drawPath(body, stroke);
                    line(cv, 12.6f, 6.8f, 17.2f, 11.4f);
                    line(cv, 5.6f, 15.2f, 8.8f, 18.4f);
                    break;
                }
                case LINK: {
                    // Eslabones de enlace (tarjetas URL del portapapeles).
                    Path a1 = new Path();
                    a1.moveTo(10.4f, 13.6f); a1.lineTo(13.6f, 10.4f);
                    cv.drawPath(a1, stroke);
                    Path left = new Path();
                    left.moveTo(11.8f, 8.2f); left.lineTo(9.4f, 5.8f);
                    left.cubicTo(7.6f, 4f, 4.6f, 4.6f, 3.4f, 6.6f);
                    left.cubicTo(2.2f, 8.6f, 2.8f, 11.4f, 4.8f, 12.4f);
                    left.lineTo(7.2f, 13.6f);
                    cv.drawPath(left, stroke);
                    Path right = new Path();
                    right.moveTo(12.2f, 15.8f); right.lineTo(14.6f, 18.2f);
                    right.cubicTo(16.4f, 20f, 19.4f, 19.4f, 20.6f, 17.4f);
                    right.cubicTo(21.8f, 15.4f, 21.2f, 12.6f, 19.2f, 11.6f);
                    right.lineTo(16.8f, 10.4f);
                    cv.drawPath(right, stroke);
                    break;
                }
                case SWAP: {
                    // Intercambio ⇄ entre píldoras de idioma.
                    line(cv, 4.6f, 8.6f, 17.8f, 8.6f);
                    Path h1 = new Path();
                    h1.moveTo(14.4f, 5.2f); h1.lineTo(18.2f, 8.6f); h1.lineTo(14.4f, 12f);
                    cv.drawPath(h1, stroke);
                    line(cv, 19.4f, 15.4f, 6.2f, 15.4f);
                    Path h2 = new Path();
                    h2.moveTo(9.6f, 12f); h2.lineTo(5.8f, 15.4f); h2.lineTo(9.6f, 18.8f);
                    cv.drawPath(h2, stroke);
                    break;
                }
                case TOGGLE_ON: case TOGGLE_OFF: {
                    // Interruptor del historial: pista píldora + perilla.
                    boolean on = kind == Kind.TOGGLE_ON;
                    rrect(cv, 2.8f, 7.4f, 21.2f, 16.6f, 4.6f, false);
                    fill.setColor(on ? accent : color);
                    cv.drawCircle(on ? 16.6f : 7.4f, 12f, 2.9f, fill);
                    break;
                }
                case LOGO: {
                    // Logo v3.2 detallado, igual al launcher (caja 108 / 4.5):
                    // teclado miniatura, X verde central, espacio, enter azul
                    // con flecha, binario sutil y resplandor arriba.
                    fill.setColor(0xff2ee66b); fill.setAlpha(36);
                    cv.drawOval(new RectF(4, 3.78f, 20, 11.33f), fill);
                    fill.setAlpha(30);
                    cv.drawCircle(12, 12.44f, 3.78f, fill);
                    stroke.setColor(0xff7dff9e); stroke.setAlpha(102);
                    stroke.setStrokeWidth(0.34f);
                    float[][] ceros = {{7.78f, 2.89f}, {5.33f, 5.56f}, {16.22f, 2.89f}};
                    for (float[] c : ceros)
                        cv.drawOval(new RectF(c[0]-0.42f, c[1]-0.64f, c[0]+0.42f, c[1]+0.64f), stroke);
                    float[][] unos = {{5.33f, 3.56f}, {18.67f, 3.56f}, {18.67f, 5.56f}};
                    for (float[] c : unos) {
                        Path uno = new Path();
                        uno.moveTo(c[0]-0.33f, c[1]-0.31f);
                        uno.lineTo(c[0], c[1]-0.64f); uno.lineTo(c[0], c[1]+0.64f);
                        cv.drawPath(uno, stroke);
                    }
                    fill.setColor(0xff0b3d20); fill.setAlpha(255);
                    rrect(cv, 3.56f, 7.11f, 20.44f, 19.11f, 2.44f, true);
                    stroke.setColor(0xff2ee66b); stroke.setAlpha(140);
                    stroke.setStrokeWidth(0.29f);
                    rrect(cv, 3.56f, 7.11f, 20.44f, 19.11f, 2.44f, false);
                    for (int i = 0; i < 6; i++) {
                        float x = 4.67f + i * 2.52f;
                        fill.setColor(0xff8fb996); fill.setAlpha(140);
                        rrect(cv, x, 8.22f, x + 2.04f, 10.22f, 0.58f, true);
                        fill.setColor(0xffdceee2); fill.setAlpha(217);
                        cv.drawCircle(x + 1.02f, 9.22f, 0.24f, fill);
                    }
                    float[] laterales = {4.67f, 7.33f, 14.44f, 17.11f};
                    for (float x : laterales) {
                        fill.setColor(0xff8fb996); fill.setAlpha(176);
                        rrect(cv, x, 10.89f, x + 2.22f, 14.22f, 0.67f, true);
                        stroke.setColor(0xffdceee2); stroke.setAlpha(204);
                        stroke.setStrokeWidth(0.42f);
                        line(cv, x + 0.67f, 12.56f, x + 1.56f, 12.56f);
                    }
                    fill.setColor(0xff2ee66b); fill.setAlpha(255);
                    rrect(cv, 10, 10.89f, 14, 14.22f, 0.76f, true);
                    stroke.setColor(0xffffffff); stroke.setAlpha(255);
                    stroke.setStrokeWidth(1.11f);
                    line(cv, 11.11f, 11.78f, 12.89f, 13.33f);
                    line(cv, 12.89f, 11.78f, 11.11f, 13.33f);
                    fill.setColor(0xff8fb996); fill.setAlpha(176);
                    rrect(cv, 4.67f, 14.89f, 6.89f, 17.56f, 0.67f, true);
                    rrect(cv, 7.33f, 14.89f, 14.44f, 17.56f, 0.67f, true);
                    fill.setColor(0xffdceee2); fill.setAlpha(217);
                    cv.drawCircle(5.78f, 16.22f, 0.29f, fill);
                    stroke.setColor(0xffffffff); stroke.setAlpha(171);
                    stroke.setStrokeWidth(0.49f);
                    line(cv, 9.78f, 16.22f, 12, 16.22f);
                    fill.setColor(0xff4a90f5); fill.setAlpha(255);
                    rrect(cv, 14.89f, 14.89f, 19.33f, 17.56f, 0.67f, true);
                    stroke.setAlpha(255); stroke.setStrokeWidth(0.51f);
                    line(cv, 16.11f, 16.22f, 18, 16.22f);
                    Path flecha = new Path();
                    flecha.moveTo(17.22f, 15.44f); flecha.lineTo(18.22f, 16.22f);
                    flecha.lineTo(17.22f, 17f);
                    cv.drawPath(flecha, stroke);
                    fill.setAlpha(255); stroke.setAlpha(255);
                    break;
                }
            }
        }
    }
}
