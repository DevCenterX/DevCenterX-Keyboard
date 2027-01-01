package com.devcenterx.teclado;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;

/** Roles Material You DevCenterX (tokens.css 2027-01-01), sin paleta paralela. */
final class Theme {
    final boolean dark;
    final int primary, onPrimary, primaryContainer, onPrimaryContainer;
    final int secondary, secondaryContainer, onSecondaryContainer;
    final int tertiary, tertiaryContainer, onTertiaryContainer;
    final int surface, surfaceLow, surfaceContainer, surfaceHigh, surfaceHighest;
    final int onSurface, onSurfaceVariant, outlineVariant;

    private Theme(boolean dark) {
        this.dark = dark;
        if (dark) {
            primary = c("#ff6257"); onPrimary = c("#5f0f0a");
            primaryContainer = c("#7a1a14"); onPrimaryContainer = c("#ffdad4");
            secondary = c("#6db8ff"); secondaryContainer = c("#1a4d7a"); onSecondaryContainer = c("#d3e4ff");
            tertiary = c("#c99578"); tertiaryContainer = c("#6b4429"); onTertiaryContainer = c("#ffdbc9");
            surface = c("#0a0f16"); surfaceLow = c("#111823"); surfaceContainer = c("#151e2a");
            surfaceHigh = c("#1c2735"); surfaceHighest = c("#243040");
            onSurface = c("#e9eef5"); onSurfaceVariant = c("#9aa6b6"); outlineVariant = c("#273140");
        } else {
            primary = c("#b3261e"); onPrimary = c("#ffffff");
            primaryContainer = c("#ffdad4"); onPrimaryContainer = c("#3d0a07");
            secondary = c("#1f66a8"); secondaryContainer = c("#d3e4ff"); onSecondaryContainer = c("#001c38");
            tertiary = c("#8a5a3e"); tertiaryContainer = c("#ffdbc9"); onTertiaryContainer = c("#2e1500");
            surface = c("#eef1f4"); surfaceLow = c("#f2f5f8"); surfaceContainer = c("#e9edf2");
            surfaceHigh = c("#e2e8ef"); surfaceHighest = c("#dbe2ea");
            onSurface = c("#16212e"); onSurfaceVariant = c("#4a5767"); outlineVariant = c("#d5dce4");
        }
    }

    static Theme of(Context ctx) {
        String pref = Store.prefs(ctx).getString("theme", "auto");
        boolean dark;
        if ("dark".equals(pref)) dark = true;
        else if ("light".equals(pref)) dark = false;
        else dark = (ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        return new Theme(dark);
    }

    private static int c(String hex) { return Color.parseColor(hex); }

    GradientDrawable rounded(int fill, float radiusDp, Context ctx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusDp * ctx.getResources().getDisplayMetrics().density);
        return d;
    }

    /** Fondo de tecla con estado presionado tonal. */
    StateListDrawable keyBg(int fill, int pressed, float radiusDp, Context ctx) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, rounded(pressed, radiusDp, ctx));
        s.addState(new int[]{}, rounded(fill, radiusDp, ctx));
        return s;
    }
}
