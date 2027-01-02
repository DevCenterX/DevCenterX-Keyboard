package com.devcenterx.teclado;

/**
 * Geometría responsive del teclado (v6.1), pura y testeable en JVM.
 * Referencia: capturas 926x2048, teclado 681px = 0,7355 del ancho.
 * En pantallas grandes el contenido se centra con ancho máximo para
 * que las teclas no se vuelvan gigantes (plegable abierto/tableta),
 * en horizontal/pantalla partida la altura se limita a una fracción
 * de la pantalla y en teléfonos chicos hay un mínimo para que cada
 * fila siga siendo tocable. Nada aplastado en ningún tamaño.
 */
final class Geometry {
    static final float HEIGHT_RATIO = 0.7355f;
    static final float MAX_CONTENT_DP = 760f;
    static final float MIN_HEIGHT_DP = 248f;
    static final float MAX_HEIGHT_DP = 340f;

    private Geometry() { }

    /** Ancho útil del teclado en dp (centrado en pantallas grandes). */
    static float contentWidthDp(float widthDp) {
        if (widthDp <= 0) return 360f;
        return Math.min(widthDp, MAX_CONTENT_DP);
    }

    /** Margen lateral en dp para centrar en pantallas grandes. */
    static float sideMarginDp(float widthDp) {
        return Math.max(0f, (widthDp - contentWidthDp(widthDp)) / 2f);
    }

    /**
     * Alto del teclado en dp sin la franja del sistema.
     * widthDp/screenHeightDp en dp; heightFactor 0,85-1,16 (5 niveles);
     * panelRatio 1 normal, ~1,32 traductor, ~1,04 emojis/GIF.
     */
    static float heightDp(float widthDp, float screenHeightDp,
                          float heightFactor, float panelRatio) {
        float w = contentWidthDp(widthDp);
        float base = Math.max(MIN_HEIGHT_DP,
                Math.min(MAX_HEIGHT_DP, w * HEIGHT_RATIO));
        float h = base * clamp(heightFactor, 0.8f, 1.2f)
                * clamp(panelRatio, 0.9f, 1.45f);
        if (screenHeightDp > 0) {
            // Horizontal / pantalla partida: nunca tapar casi todo.
            float cap = screenHeightDp * (panelRatio > 1.1f ? 0.82f : 0.66f);
            if (h > cap) h = Math.max(176f, cap);
        }
        return h;
    }

    /** Alto de cada fila de letras (5 filas en 559/681 del total). */
    static float keyRowDp(float widthDp, float screenHeightDp,
                          float heightFactor, boolean numberRow) {
        float total = heightDp(widthDp, screenHeightDp, heightFactor, 1f);
        float content = total * 559f / 681f;
        return content / (numberRow ? 5f : 4f);
    }

    /** Ancho de tecla de letra (10 columnas, márgenes ~1,3% total). */
    static float keyWidthDp(float widthDp, float oneHandFraction) {
        float w = contentWidthDp(widthDp) * (1f - clamp(oneHandFraction, 0f, 0.3f));
        return w * 0.987f / 10f;
    }

    /** Escala de texto/iconos según ancho útil, acotada. */
    static float unit(float widthDp) {
        return clamp(contentWidthDp(widthDp) / 412f, 0.85f, 1.15f);
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
