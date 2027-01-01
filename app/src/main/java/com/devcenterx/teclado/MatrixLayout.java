package com.devcenterx.teclado;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.PointF;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;

import java.util.Random;

/**
 * Fondo Matrix: degradado verde oscuro, resplandor arriba al centro y
 * lluvia binaria 0/1 sutil, como la captura. Se cachea en un Bitmap para
 * no gastar batería redibujando en cada tecla.
 */
final class MatrixLayout extends LinearLayout {
    /**
     * Medida exacta de las capturas de referencia (926x2048): el teclado ocupa
     * y=1254..1934 => 681 px de alto sobre 926 de ancho = 0,7355 del ancho.
     * Barra superior 132/681 y 5 filas de ~110/681. Altura FIJA: nunca
     * cambia al escribir, abrir paneles o presionar teclas.
     */
    static final float HEIGHT_RATIO = 0.7355f;
    interface TouchHook { boolean handle(MotionEvent e); }
    TouchHook touchHook;
    float heightFactor = 1f; // 0,92 / 1,00 exacto captura / 1,08
    final List<PointF> trail = new ArrayList<>();
    private final Theme theme;
    private Bitmap cache;
    private final Paint trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        float density = getResources().getDisplayMetrics().density;
        float widthDp = w / density;
        float heightDp = Math.max(235f, Math.min(360f, widthDp * HEIGHT_RATIO)) * heightFactor;
        int h = Math.round(heightDp * density);
        super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        setMeasuredDimension(w, h);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (touchHook != null && touchHook.handle(e)) return true;
        return super.dispatchTouchEvent(e);
    }

    /** Cancela el toque en las teclas hijas al empezar glide/borrado deslizando. */
    void dispatchCancel(MotionEvent e) {
        MotionEvent cancel = MotionEvent.obtain(e);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
    }

    MatrixLayout(Context ctx, Theme theme) {
        super(ctx);
        this.theme = theme;
        setWillNotDraw(false);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (w > 0 && h > 0) cache = render(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        if (cache != null) canvas.drawBitmap(cache, 0, 0, null);
        super.onDraw(canvas);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        // Estela glide por encima, sin mover ninguna tecla.
        if (trail.size() > 1) {
            float d = getResources().getDisplayMetrics().density;
            trailPaint.setStyle(Paint.Style.STROKE);
            trailPaint.setStrokeCap(Paint.Cap.ROUND);
            trailPaint.setStrokeJoin(Paint.Join.ROUND);
            trailPaint.setStrokeWidth(5f * d);
            trailPaint.setColor(theme.primary);
            trailPaint.setAlpha(190);
            android.graphics.Path path = new android.graphics.Path();
            path.moveTo(trail.get(0).x, trail.get(0).y);
            for (int i = 1; i < trail.size(); i++) path.lineTo(trail.get(i).x, trail.get(i).y);
            canvas.drawPath(path, trailPaint);
        }
    }

    private Bitmap render(int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        float d = getResources().getDisplayMetrics().density;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Degradado vertical verde oscuro.
        p.setShader(new LinearGradient(0, 0, 0, h, theme.bgTop, theme.bgBottom,
                Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // Resplandor verde arriba (centro-derecha, como la captura).
        float gx = w * 0.62f, gy = h * 0.10f;
        int glowCore = (theme.glow & 0x00ffffff) | (theme.dark ? 0x8c000000 : 0x59000000);
        int glowEdge = theme.glow & 0x00ffffff;
        p.setShader(new RadialGradient(gx, gy, w * 0.75f, glowCore, glowEdge,
                Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // Lluvia binaria determinista y sutil.
        Paint rain = new Paint(Paint.ANTI_ALIAS_FLAG);
        rain.setColor(theme.rain);
        rain.setTypeface(Typeface.MONOSPACE);
        rain.setTextSize(11f * d);
        Random rnd = new Random(20270101L);
        float colW = 15f * d, rowH = 15f * d;
        for (float x = 4f * d; x < w; x += colW) {
            float y = rnd.nextFloat() * h * 0.5f;
            int len = 6 + rnd.nextInt(18);
            for (int i = 0; i < len && y < h; i++, y += rowH) {
                rain.setAlpha(4 + rnd.nextInt(12));
                cv.drawText(rnd.nextBoolean() ? "1" : "0", x, y, rain);
            }
        }
        return bmp;
    }
}
