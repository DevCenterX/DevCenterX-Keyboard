package com.devcenterx.teclado;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.widget.LinearLayout;

import java.util.Random;

/**
 * Fondo Matrix: degradado verde oscuro, resplandor arriba al centro y
 * lluvia binaria 0/1 sutil, como la captura. Se cachea en un Bitmap para
 * no gastar batería redibujando en cada tecla.
 */
final class MatrixLayout extends LinearLayout {
    private final Theme theme;
    private Bitmap cache;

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
                rain.setAlpha(6 + rnd.nextInt(20));
                cv.drawText(rnd.nextBoolean() ? "1" : "0", x, y, rain);
            }
        }
        return bmp;
    }
}
