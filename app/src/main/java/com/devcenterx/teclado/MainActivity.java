package com.devcenterx.teclado;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** Ajustes y activación v2: Matrix DevCenterX, iconos vectoriales, poco texto. */
public class MainActivity extends Activity {
    private Theme theme;
    private LinearLayout content;
    private String builtTheme;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        build();
    }

    @Override protected void onResume() {
        super.onResume();
        String current = Store.prefs(this).getString("theme", "matrix");
        if (content == null || !current.equals(builtTheme)) build();
    }

    private void build() {
        theme = Theme.of(this);
        builtTheme = Store.prefs(this).getString("theme", "matrix");
        ScrollView scroll = new ScrollView(this);
        MatrixLayout root = new MatrixLayout(this, theme);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(30), dp(20), dp(34));
        content = root;
        scroll.addView(root);

        // Encabezado con logo vectorial.
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Icons.IconView logo = new Icons.IconView(this, Icons.Kind.LOGO, theme.onSurface);
        logo.setColors(theme.onSurface, theme.primary);
        logo.setContentDescription("Logo Teclado DevCenterX");
        header.addView(logo, new LinearLayout.LayoutParams(dp(64), dp(64)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);
        titles.addView(text("Teclado DevCenterX", 27, theme.onSurface, true));
        titles.addView(text("Matrix · local · privado · sin anuncios", 14,
                theme.onSurfaceVariant, false));
        header.addView(titles);
        content.addView(header);

        // Activación
        LinearLayout hero = card(theme.panelFill);
        hero.addView(text("Empieza en 2 toques", 20, theme.onSurface, true));
        hero.addView(text("1. Actívalo en Android.  2. Elígelo como teclado.", 14,
                theme.onSurfaceVariant, false));
        Button enable = pill("1 · Activar teclado", true);
        enable.setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        hero.addView(enable);
        Button pick = pill("2 · Elegir teclado", false);
        pick.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        hero.addView(pick);
        content.addView(hero);

        // Prueba
        LinearLayout test = card(theme.panelFill);
        test.addView(text("Pruébalo aquí", 18, theme.onSurface, true));
        EditText field = new EditText(this);
        field.setHint("Escribe algo bonito…");
        field.setHintTextColor(theme.onSurfaceVariant);
        field.setTextColor(theme.onSurface);
        field.setTextSize(17);
        field.setBackground(theme.rounded(theme.chipFill, 16, this));
        field.setPadding(dp(16), dp(14), dp(16), dp(14));
        field.setMinLines(2);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.setMargins(0, dp(10), 0, 0);
        field.setLayoutParams(fp);
        test.addView(field);
        content.addView(test);

        // Funciones con iconos vectoriales (nunca emojis ni glifos).
        LinearLayout features = card(theme.panelFill);
        features.addView(text("Todo incluido", 18, theme.onSurface, true));
        Object[][] feats = {
            {Icons.Kind.CLIPBOARD, "Portapapeles", "Historial local, fijar y borrar. Sin códigos de un solo uso."},
            {Icons.Kind.TRANSLATE, "Traductor", "ES→EN/PT/FR y EN→ES, diccionario local sin internet."},
            {Icons.Kind.MIC, "Voz", "Dictado en español con el reconocimiento del teléfono."},
            {Icons.Kind.SPARKLE, "Sugerencias", "Aprende tus palabras solo en tu teléfono."},
            {Icons.Kind.EMOJI, "Emojis", "Categorías y recientes."},
            {Icons.Kind.CURSOR, "Editar texto", "Cursor, seleccionar, copiar y pegar desde la barra."},
            {Icons.Kind.KEYBOARD, "Números y símbolos", "Fila de números, acentos con toque largo, ñ siempre."}
        };
        for (Object[] f : feats) {
            LinearLayout rowF = new LinearLayout(this);
            rowF.setOrientation(LinearLayout.HORIZONTAL);
            rowF.setGravity(Gravity.CENTER_VERTICAL);
            rowF.setPadding(0, dp(7), 0, dp(7));
            Icons.IconView icon = new Icons.IconView(this, (Icons.Kind) f[0], theme.primary);
            icon.setColors(theme.primary, theme.secondary);
            rowF.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(12), 0, 0, 0);
            texts.addView(text((String) f[1], 15, theme.onSurface, true));
            texts.addView(text((String) f[2], 13, theme.onSurfaceVariant, false));
            rowF.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
            features.addView(rowF);
        }
        content.addView(features);

        // Tema: Matrix principal, claro opcional.
        LinearLayout themeCard = card(theme.panelFill);
        themeCard.addView(text("Tema", 18, theme.onSurface, true));
        themeCard.addView(text("Matrix es el diseño de tu captura. Claro es opcional.", 13,
                theme.onSurfaceVariant, false));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        boolean matrix = Theme.isMatrix(this);
        String[][] themes = {{"matrix", "Matrix"}, {"light", "Claro"}};
        for (String[] t : themes) {
            boolean active = ("matrix".equals(t[0]) && matrix) || ("light".equals(t[0]) && !matrix);
            Button b = pill(t[1], active);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(50), 1);
            p.setMargins(dp(4), dp(10), dp(4), 0);
            b.setLayoutParams(p);
            b.setOnClickListener(v -> {
                Store.prefs(this).edit().putString("theme", t[0]).apply();
                build();
            });
            row.addView(b);
        }
        themeCard.addView(row);
        content.addView(themeCard);

        // Ajustes
        LinearLayout settings = card(theme.panelFill);
        settings.addView(text("Ajustes", 18, theme.onSurface, true));
        settings.addView(toggle("Sugerencias locales", "suggestions", true));
        settings.addView(toggle("Autocorrección segura", "autocorrect", true));
        settings.addView(toggle("Mayúscula automática", "autocap", true));
        settings.addView(toggle("Doble espacio = punto", "double_space", true));
        settings.addView(toggle("Fila de números", "number_row", true));
        settings.addView(toggle("Historial de portapapeles", "clipboard_on", true));
        settings.addView(toggle("Vibración al tocar", "vibration", true));
        content.addView(settings);

        // Voz + privacidad
        LinearLayout privacy = card(theme.panelFill);
        LinearLayout privHead = new LinearLayout(this);
        privHead.setOrientation(LinearLayout.HORIZONTAL);
        privHead.setGravity(Gravity.CENTER_VERTICAL);
        Icons.IconView shield = new Icons.IconView(this, Icons.Kind.SHIELD, theme.primary);
        shield.setColors(theme.primary, theme.secondary);
        privHead.addView(shield, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView privTitle = text("  Privacidad de verdad", 18, theme.onSurface, true);
        privHead.addView(privTitle);
        privacy.addView(privHead);
        privacy.addView(text("Sin internet, sin cuenta, sin anuncios. "
                + "Lo que escribes no sale de tu teléfono. En contraseñas no aprende ni sugiere.",
                14, theme.onSurfaceVariant, false));
        boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        Button micBtn = pill(mic ? "Micrófono permitido" : "Permitir micrófono para dictado", !mic);
        micBtn.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7);
        });
        privacy.addView(micBtn);
        Button clear = pill("Borrar datos aprendidos y copias", false);
        clear.setOnClickListener(v -> {
            Store.clearPersonal(this);
            Toast.makeText(this, "Datos locales borrados", Toast.LENGTH_SHORT).show();
        });
        privacy.addView(clear);
        content.addView(privacy);

        TextView footer = text("DevCenterX · Teclado 2.0.0 · Iconos vectoriales propios",
                12, theme.onSurfaceVariant, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(18), 0, 0);
        content.addView(footer);
        setContentView(scroll);
    }

    private LinearLayout card(int fill) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(theme.rounded(fill, 24, this));
        c.setPadding(dp(20), dp(18), dp(20), dp(18));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(14), 0, 0);
        c.setLayoutParams(p);
        return c;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(2), 0, dp(2));
        return t;
    }

    private Button pill(String label, boolean filled) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTextColor(filled ? 0xffffffff : theme.onSurface);
        b.setBackground(theme.keyBg(filled ? theme.enterFill : theme.chipFill,
                filled ? theme.enterPressed : theme.keyPressed, 999, this));
        b.setMinHeight(dp(52));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52));
        p.setMargins(0, dp(10), 0, 0);
        b.setLayoutParams(p);
        return b;
    }

    private View toggle(String label, String key, boolean def) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        TextView t = text(label, 15, theme.onSurface, false);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        Switch sw = new Switch(this);
        sw.setContentDescription(label);
        sw.setChecked(Store.bool(this, key, def));
        sw.setThumbTintList(ColorStateList.valueOf(theme.primary));
        sw.setTrackTintList(ColorStateList.valueOf(theme.chipActive));
        sw.setOnCheckedChangeListener((v, checked) -> Store.setBool(this, key, checked));
        row.addView(sw);
        return row;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
