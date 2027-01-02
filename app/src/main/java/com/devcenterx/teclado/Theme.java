package com.devcenterx.teclado;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;

/**
 * Tema Matrix DevCenterX v2 (captura de referencia): verde oscuro con resplandor,
 * teclas translúcidas verde-grisáceas, enter azul vivo.
 * Variante clara opcional en Ajustes; Matrix es el principal.
 */
final class Theme {
    final boolean dark; // true = Matrix
    final int primary, onPrimary, primaryContainer, onPrimaryContainer;
    final int secondary, secondaryContainer, onSecondaryContainer;
    final int tertiary, tertiaryContainer, onTertiaryContainer;
    final int surface, surfaceLow, surfaceContainer, surfaceHigh, surfaceHighest;
    final int onSurface, onSurfaceVariant, outlineVariant;
    // Roles propios del teclado Matrix
    final int bgTop, bgBottom, glow, rain;
    final int keyFill, keyPressed, keySpecial, keySpecialPressed;
    final int panelFill, chipFill, chipActive, enterFill, enterPressed;
    final int iconTint, iconMuted;

    private Theme(boolean matrix) { this(matrix, false); }
    private Theme(boolean matrix, boolean soft) {
        this.dark = matrix;
        if (matrix) {
            primary = c("#2ee66b"); onPrimary = c("#03240f");
            primaryContainer = argb(0x66, "#1d7a3d"); onPrimaryContainer = c("#d8ffe2");
            secondary = c("#5b9cf5"); secondaryContainer = argb(0x59, "#1a4d7a");
            onSecondaryContainer = c("#d3e4ff");
            tertiary = c("#c99578"); tertiaryContainer = argb(0x59, "#6b4429");
            onTertiaryContainer = c("#ffdbc9");
            surface = c("#03240f"); surfaceLow = argb(0x8c, "#4d6b52");
            surfaceContainer = argb(0x66, "#2e4a33"); surfaceHigh = argb(0x80, "#3c5c40");
            surfaceHighest = argb(0x99, "#527a58");
            onSurface = c("#ffffff"); onSurfaceVariant = argb(0xd9, "#e6f5e9");
            outlineVariant = argb(0x40, "#9fe8b0");
            bgTop = soft ? c("#0a4d24") : c("#076324");
            bgBottom = soft ? c("#05240f") : c("#032b12");
            glow = soft ? c("#18d656") : c("#25f56a");
            rain = argb(0x38, "#7dff9e");
            keyFill = argb(0xb3, "#8fbf97"); keyPressed = argb(0xd9, "#b5dcba");
            keySpecial = argb(0x59, "#2e5c38"); keySpecialPressed = argb(0x8c, "#3d7a4a");
            panelFill = argb(0xcc, "#062b12"); chipFill = argb(0x73, "#3c6b47");
            chipActive = argb(0x99, "#1d7a3d");
            enterFill = c("#6ea8ff"); enterPressed = c("#4a90f5");
            iconTint = c("#eaffef"); iconMuted = argb(0xcc, "#cfeeda");
        } else {
            // Claro verdoso: misma identidad, fondo luminoso.
            primary = c("#0d7a35"); onPrimary = c("#ffffff");
            primaryContainer = c("#c9f2d4"); onPrimaryContainer = c("#04300f");
            secondary = c("#1f66a8"); secondaryContainer = c("#d3e4ff");
            onSecondaryContainer = c("#001c38");
            tertiary = c("#8a5a3e"); tertiaryContainer = c("#ffdbc9");
            onTertiaryContainer = c("#2e1500");
            surface = c("#e4f2e6"); surfaceLow = c("#ffffff");
            surfaceContainer = c("#d5e8d8"); surfaceHigh = c("#c8ddcb");
            surfaceHighest = c("#b9d2bd");
            onSurface = c("#10261a"); onSurfaceVariant = c("#3d5a46");
            outlineVariant = c("#b9d2bd");
            bgTop = c("#cdeeda"); bgBottom = c("#eef7ef"); glow = c("#8fe6ab");
            rain = argb(0x26, "#0d7a35");
            keyFill = argb(0xe6, "#ffffff"); keyPressed = c("#c9f2d4");
            keySpecial = argb(0xd9, "#cfe4d2"); keySpecialPressed = c("#a9d8b2");
            panelFill = argb(0xf2, "#f4fbf4"); chipFill = argb(0xd9, "#d5e8d8");
            chipActive = c("#9fe0ae");
            enterFill = c("#2f74dd"); enterPressed = c("#1f5cb8");
            iconTint = c("#14402a"); iconMuted = argb(0xcc, "#2c5c40");
        }
    }

    static Theme of(Context ctx) {
        String pref = Store.prefs(ctx).getString("theme", "matrix");
        // Migración v1: auto/dark -> Matrix; light se conserva.
        return new Theme(!"light".equals(pref), "matrix_soft".equals(pref));
    }

    static boolean isMatrix(Context ctx) {
        return !"light".equals(Store.prefs(ctx).getString("theme", "matrix"));
    }

    private static int c(String hex) { return Color.parseColor(hex); }

    private static int argb(int alpha, String hex) {
        int col = Color.parseColor(hex);
        return Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col));
    }

    GradientDrawable rounded(int fill, float radiusDp, Context ctx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusDp * ctx.getResources().getDisplayMetrics().density);
        return d;
    }

    /** Fondo de tecla con estado presionado más luminoso. */
    StateListDrawable keyBg(int fill, int pressed, float radiusDp, Context ctx) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, rounded(pressed, radiusDp, ctx));
        s.addState(new int[]{}, rounded(fill, radiusDp, ctx));
        return s;
    }
}
