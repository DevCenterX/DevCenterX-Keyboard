package com.devcenterx.teclado;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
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
 * Fondo Matrix: la imagen oficial DevCenterX (lluvia binaria 0/1,
 * brillos arriba, oscuro abajo) incrustada en el APK, recortada tipo
 * fill sin deformar y oscurecida lo justo para leer teclas y texto.
 * Se cachea en un Bitmap para no gastar batería en cada tecla.
 * En tema claro se conserva el fondo luminoso dibujado.
 */
final class MatrixLayout extends LinearLayout {
    /**
     * Medida exacta de las capturas de referencia (926x2048): el teclado ocupa
     * y=1254..1934 => 681 px de alto sobre 926 de ancho = 0,7355 del ancho.
     * Barra superior 122/681 y 5 filas de ~112/681 (medido captura Gboard). Altura FIJA: nunca
     * cambia al escribir, abrir paneles o presionar teclas.
     */
    static final float HEIGHT_RATIO = 0.7355f;
    interface TouchHook { boolean handle(MotionEvent e); }
    TouchHook touchHook;
    /** true solo en el teclado (altura exacta captura). En configuración
     *  debe ser false: si no, la raíz se mide como teclado (0,7355 del
     *  ancho) y las tarjetas quedan recortadas fuera de pantalla. */
    boolean exactKeyboardHeight = true;
    float heightFactor = 1f; // 0,92 / 1,00 exacto captura / 1,08
    float panelRatio = 1f; // v5: traductor/emojis crecen, nada aplastado
    /** Alto de la franja de navegación del sistema bajo el teclado. */
    int bottomInset = 0;
    final List<PointF> trail = new ArrayList<>();
    private final Theme theme;
    private Bitmap cache;
    private static Bitmap fondo; // imagen oficial DevCenterX, decodificada una vez
    private final Paint trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    @Override protected void onMeasure(int wSpec, int hSpec) {
        if (!exactKeyboardHeight) { super.onMeasure(wSpec, hSpec); return; }
        int w = MeasureSpec.getSize(wSpec);
        float density = getResources().getDisplayMetrics().density;
        float widthDp = w / density;
        float screenHeightDp = getResources().getDisplayMetrics().heightPixels / density;
        // v6.1: geometría responsive probada en miles de tamaños
        // (Geometry + MegaTest): chicos con mínimo tocable, grandes
        // centrados, horizontal/partida sin tapar la pantalla.
        float heightDp = Geometry.heightDp(widthDp, screenHeightDp,
                heightFactor, panelRatio);
        int h = Math.round(heightDp * density) + bottomInset;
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
        if (bottomInset > 0) {
            // Franja del sistema oscura, como Gboard: ahí van el chevrones
            // de ocultar, la raya de gesto y el icono de cambiar teclado,
            // sin encimarse en ?123, el espacio ni el enter.
            // Mismo verde oscuro del fondo del teclado, con degradado
            // suave desde el borde de las teclas: sin corte brusco.
            Paint strip = new Paint();
            int top = getHeight() - bottomInset;
            // Sobre la foto: velo oscuro translúcido para que la franja
            // del sistema se integre sin tapar el fondo de golpe.
            strip.setShader(new LinearGradient(0, top, 0, getHeight(),
                    theme.dark ? 0x66021a0a : theme.bgBottom,
                    theme.dark ? 0xd9021a0a : theme.bgBottom,
                    Shader.TileMode.CLAMP));
            canvas.drawRect(0, top, getWidth(), getHeight(), strip);
        }
        super.onDraw(canvas);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        // Estela luminosa Matrix del glide: halo suave + núcleo brillante
        // que se desvanece hacia la cola. Sin arcoíris, sin mover teclas.
        if (trail.size() > 1) {
            float d = getResources().getDisplayMetrics().density;
            trailPaint.setStyle(Paint.Style.STROKE);
            trailPaint.setStrokeCap(Paint.Cap.ROUND);
            trailPaint.setStrokeJoin(Paint.Join.ROUND);
            int n = trail.size();
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 1; i < n; i++) {
                    float t = i / (float) n; // cola tenue, cabeza brillante
                    trailPaint.setStrokeWidth((pass == 0 ? 11f : 4.5f) * d * (0.5f + 0.5f * t));
                    trailPaint.setColor(theme.primary);
                    trailPaint.setAlpha((int) ((pass == 0 ? 55 : 215) * t));
                    canvas.drawLine(trail.get(i - 1).x, trail.get(i - 1).y,
                            trail.get(i).x, trail.get(i).y, trailPaint);
                }
            }
            // Cabeza luminosa en el dedo.
            PointF head = trail.get(n - 1);
            trailPaint.setStyle(Paint.Style.FILL);
            trailPaint.setColor(theme.primary);
            trailPaint.setAlpha(70);
            canvas.drawCircle(head.x, head.y, 13f * d, trailPaint);
            trailPaint.setAlpha(230);
            canvas.drawCircle(head.x, head.y, 4.5f * d, trailPaint);
        }
    }

    private Bitmap render(int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        float d = getResources().getDisplayMetrics().density;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        if (theme.dark) {
            // Fondo oficial DevCenterX, fill sin deformar, anclado arriba
            // para conservar los brillos; recorte centrado en horizontal.
            if (fondo == null) {
                fondo = BitmapFactory.decodeResource(getResources(),
                        R.drawable.fondo_matrix);
            }
            if (fondo != null) {
                float scale = Math.max((float) w / fondo.getWidth(),
                        (float) h / fondo.getHeight());
                int sw = Math.round(w / scale), sh = Math.round(h / scale);
                int sx = Math.max(0, (fondo.getWidth() - sw) / 2);
                Rect src = new Rect(sx, 0, sx + sw, Math.min(sh, fondo.getHeight()));
                Paint fp = new Paint(Paint.FILTER_BITMAP_FLAG);
                cv.drawBitmap(fondo, src, new Rect(0, 0, w, h), fp);
                // Velo: leve arriba, más oscuro abajo, para leer todo
                // igual que en su captura sin apagar la lluvia binaria.
                p.setShader(new LinearGradient(0, 0, 0, h,
                        0x1a021a0a, 0x59021a0a, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, p);
                p.setShader(null);
                return bmp;
            }
        }

        // Tema claro (o si faltara la imagen): degradado dibujado.
        p.setShader(new LinearGradient(0, 0, 0, h, theme.bgTop, theme.bgBottom,
                Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // Resplandor verde arriba (centro-derecha, como la captura).
        float gx = w * 0.62f, gy = h * 0.10f;
        int glowCore = (theme.glow & 0x00ffffff) | (theme.dark ? 0x80000000 : 0x59000000);
        int glowEdge = theme.glow & 0x00ffffff;
        p.setShader(new RadialGradient(gx, gy, w * 0.88f, glowCore, glowEdge,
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
                rain.setAlpha(7 + rnd.nextInt(15));
                cv.drawText(rnd.nextBoolean() ? "1" : "0", x, y, rain);
            }
        }
        return bmp;
    }
}
