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
        KEYBOARD, SHIELD, SPARKLE, LOGO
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
            stroke.setStrokeWidth(1.9f);
            fill.setColor(color);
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
                case PIN:
                    // Chincheta: cabeza redonda + aguja diagonal.
                    fill.setColor(color);
                    cv.drawCircle(15.6f, 8.4f, 4.6f, fill);
                    stroke.setStrokeWidth(2.4f);
                    line(cv, 12.4f, 11.6f, 4.4f, 19.6f);
                    line(cv, 9.6f, 14.4f, 13.8f, 10.2f);
                    break;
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
                case ARROW_LEFT: case ARROW_RIGHT: case ARROW_UP: case ARROW_DOWN: {
                    cv.save();
                    cv.translate(12, 12);
                    float rot = kind == Kind.ARROW_RIGHT ? 0
                            : kind == Kind.ARROW_DOWN ? 90
                            : kind == Kind.ARROW_LEFT ? 180 : 270;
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
                case LOGO: {
                    // X DevCenterX sobre teclado: marca legible en chico.
                    fill.setColor(0x33062b12);
                    rrect(cv, 1.6f, 4.6f, 22.4f, 19.4f, 3.4f, true);
                    stroke.setColor(color);
                    rrect(cv, 1.6f, 4.6f, 22.4f, 19.4f, 3.4f, false);
                    stroke.setStrokeWidth(2.9f);
                    stroke.setColor(accent);
                    line(cv, 8.8f, 7.8f, 15.2f, 14.2f);
                    stroke.setColor(color);
                    line(cv, 15.2f, 7.8f, 8.8f, 14.2f);
                    fill.setColor(color);
                    cv.drawCircle(5.6f, 17, 0.95f, fill);
                    cv.drawCircle(18.4f, 17, 0.95f, fill);
                    fill.setColor(0xff4a90f5);
                    rrect(cv, 9.2f, 16.2f, 14.8f, 17.9f, 0.85f, true);
                    break;
                }
            }
        }
    }
}
