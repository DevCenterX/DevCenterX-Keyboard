package com.devcenterx.teclado;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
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

/** Ajustes y activación. Material You DevCenterX, poco texto, iconos grandes. */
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
        String current = Store.prefs(this).getString("theme", "auto");
        if (content == null || !current.equals(builtTheme)) build();
    }

    private void build() {
        theme = Theme.of(this);
        builtTheme = Store.prefs(this).getString("theme", "auto");
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.surface);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(28), dp(20), dp(32));
        scroll.addView(content);

        TextView title = text("Teclado DevCenterX", 30, theme.onSurface, true);
        content.addView(title);
        content.addView(text("Tu súper teclado: local, privado y Material You.", 15,
                theme.onSurfaceVariant, false));

        // Activación
        LinearLayout hero = card(theme.primaryContainer);
        hero.addView(text("Empieza en 2 toques", 20, theme.onPrimaryContainer, true));
        hero.addView(text("1. Actívalo en Android.  2. Elígelo como teclado.", 14,
                theme.onPrimaryContainer, false));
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
        LinearLayout test = card(theme.surfaceLow);
        test.addView(text("Pruébalo aquí", 18, theme.onSurface, true));
        EditText field = new EditText(this);
        field.setHint("Escribe algo bonito…");
        field.setHintTextColor(theme.onSurfaceVariant);
        field.setTextColor(theme.onSurface);
        field.setTextSize(17);
        field.setBackground(theme.rounded(theme.surfaceContainer, 16, this));
        field.setPadding(dp(16), dp(14), dp(16), dp(14));
        field.setMinLines(2);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.setMargins(0, dp(10), 0, 0);
        field.setLayoutParams(fp);
        test.addView(field);
        content.addView(test);

        // Funciones
        LinearLayout features = card(theme.surfaceLow);
        features.addView(text("Todo incluido", 18, theme.onSurface, true));
        String[][] feats = {
            {"▣ Portapapeles", "Historial local, fijar y borrar. Sin códigos de un solo uso."},
            {"⇄ Traductor", "ES→EN/PT/FR y EN→ES, diccionario local sin internet."},
            {"◉ Voz", "Dictado en español con el reconocimiento del teléfono."},
            {"✦ Sugerencias", "Aprende tus palabras solo en tu teléfono."},
            {"☺ Emojis", "Categorías y recientes."},
            {"123 Números", "Fila de números y símbolos, acentos con toque largo."}
        };
        for (String[] f : feats) {
            TextView t = text(f[0] + "  ·  " + f[1], 14, theme.onSurface, false);
            t.setPadding(0, dp(6), 0, 0);
            features.addView(t);
        }
        content.addView(features);

        // Tema
        LinearLayout themeCard = card(theme.surfaceLow);
        themeCard.addView(text("Tema Material You", 18, theme.onSurface, true));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String current = Store.prefs(this).getString("theme", "auto");
        String[][] themes = {{"auto", "Auto"}, {"light", "Claro"}, {"dark", "Oscuro"}};
        for (String[] t : themes) {
            Button b = pill(t[1], t[0].equals(current));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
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
        LinearLayout settings = card(theme.surfaceLow);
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
        LinearLayout privacy = card(theme.secondaryContainer);
        privacy.addView(text("Privacidad de verdad", 18, theme.onSecondaryContainer, true));
        privacy.addView(text("Sin internet, sin cuenta, sin anuncios. "
                + "Lo que escribes no sale de tu teléfono. En contraseñas no aprende ni sugiere.",
                14, theme.onSecondaryContainer, false));
        boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        Button micBtn = pill(mic ? "Micrófono permitido ✓" : "Permitir micrófono para dictado", !mic);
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

        content.addView(text("DevCenterX · Teclado 1.0.0 · Hecho sin copiar assets de Google",
                12, theme.onSurfaceVariant, false));
        setContentView(scroll);
    }

    private LinearLayout card(int fill) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(theme.rounded(fill, 28, this));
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
        b.setTextColor(filled ? theme.onPrimary : theme.onSurface);
        b.setBackground(theme.keyBg(filled ? theme.primary : theme.surfaceHigh,
                theme.secondaryContainer, 999, this));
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
        sw.setChecked(Store.bool(this, key, def));
        sw.setOnCheckedChangeListener((v, checked) -> Store.setBool(this, key, checked));
        row.addView(sw);
        return row;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
