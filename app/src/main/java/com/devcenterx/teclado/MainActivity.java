package com.devcenterx.teclado;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Configuración v3.3: simple a la vista, poco texto, iconos vectoriales,
 * cada ajuste funciona de verdad en el teclado. Nada se mueve al cambiar
 * opciones: se conserva el scroll y el texto de prueba al reconstruir.
 */
public class MainActivity extends Activity {
    private Theme theme;
    private ScrollView scroll;
    private String builtSignature = "";
    private String testText = "";
    private int savedScrollY;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) {
            testText = saved.getString("testText", "");
            savedScrollY = saved.getInt("scrollY", 0);
        }
        build();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        captureState();
        out.putString("testText", testText);
        out.putInt("scrollY", savedScrollY);
    }

    @Override protected void onResume() {
        super.onResume();
        // Al volver de Ajustes de Android el estado puede haber cambiado.
        if (!signature().equals(builtSignature)) build();
    }

    private void captureState() {
        if (scroll != null) savedScrollY = scroll.getScrollY();
        View field = scroll == null ? null : scroll.findViewWithTag("testField");
        if (field instanceof EditText) testText = ((EditText) field).getText().toString();
    }

    private boolean imeEnabled() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm == null) return false;
        for (InputMethodInfo info : imm.getEnabledInputMethodList())
            if (getPackageName().equals(info.getPackageName())) return true;
        return false;
    }

    private boolean imeSelected() {
        String def = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.DEFAULT_INPUT_METHOD);
        return def != null && def.startsWith(getPackageName());
    }

    private boolean micGranted() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private String signature() {
        return Store.prefs(this).getString("theme", "matrix") + "|" + imeEnabled()
                + "|" + imeSelected() + "|" + micGranted();
    }

    private void build() {
        captureState();
        theme = Theme.of(this);
        builtSignature = signature();
        scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setBackgroundColor(theme.bgBottom);
        // Raíz normal (NO MatrixLayout): MatrixLayout se mide con la altura
        // exacta del teclado y recortaba todas las tarjetas en dispositivo.
        // El fondo Matrix va solo en el encabezado.
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, 0, 0, dp(36));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));

        root.addView(header());
        root.addView(activationCard());
        root.addView(testCard());
        root.addView(appearanceCard());
        root.addView(writingCard());
        root.addView(featuresCard());
        root.addView(soundCard());
        root.addView(privacyCard());
        root.addView(aboutCard());

        setContentView(scroll);
        scroll.post(() -> scroll.scrollTo(0, savedScrollY));
    }

    // ---------- Secciones ----------

    private View header() {
        MatrixLayout box = new MatrixLayout(this, theme);
        box.exactKeyboardHeight = false;
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(18), dp(20), dp(18), dp(22));
        Icons.IconView logo = new Icons.IconView(this, Icons.Kind.LOGO, theme.onSurface);
        logo.setContentDescription("Logo: teclado completo en miniatura, tecla central verde con la X de DevCenterX, espacio y enter azul");
        box.addView(logo, new LinearLayout.LayoutParams(dp(148), dp(148)));
        TextView title = text("Teclado DevCenterX", 28, theme.onSurface, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView sub = text("Español · Matrix · todo local y privado", 14,
                theme.onSurfaceVariant, false);
        sub.setGravity(Gravity.CENTER);
        box.addView(sub);
        boolean ready = imeEnabled() && imeSelected();
        TextView status = text(ready ? "✓  Listo para escribir" : "Falta activarlo abajo",
                13, ready ? theme.primary : theme.onSurfaceVariant, true);
        status.setGravity(Gravity.CENTER);
        status.setBackground(theme.rounded(theme.chipFill, 999, this));
        status.setIncludeFontPadding(true);
        status.setMinHeight(dp(38));
        status.setPadding(dp(18), dp(9), dp(18), dp(9));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.setMargins(0, dp(12), 0, 0);
        status.setLayoutParams(sp);
        box.addView(status);
        return box;
    }

    private View activationCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.KEYBOARD, "Activar teclado"));
        c.addView(stepRow(1, "Actívalo en Android", imeEnabled()));
        Button enable = pill(imeEnabled() ? "1 · Activado ✓" : "1 · Activar teclado",
                !imeEnabled());
        enable.setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        c.addView(enable);
        c.addView(stepRow(2, "Elígelo como tu teclado", imeSelected()));
        Button pick = pill(imeSelected() ? "2 · Elegido ✓" : "2 · Elegir teclado",
                imeEnabled() && !imeSelected());
        pick.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        c.addView(pick);
        return c;
    }

    private View stepRow(int n, String label, boolean done) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, 0);
        TextView badge = text(done ? "✓" : String.valueOf(n), 14,
                done ? 0xffffffff : theme.onSurface, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(theme.rounded(done ? theme.primary : theme.chipFill, 999, this));
        row.addView(badge, new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView t = text("  " + label, 15, theme.onSurface, false);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        TextView state = text(done ? "Hecho" : "Pendiente", 13,
                done ? theme.primary : theme.onSurfaceVariant, true);
        row.addView(state);
        return row;
    }

    private View testCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.CURSOR, "Pruébalo aquí"));
        EditText field = new EditText(this);
        field.setTag("testField");
        field.setHint("Escribe algo bonito…");
        field.setHintTextColor(theme.onSurfaceVariant);
        field.setTextColor(theme.onSurface);
        field.setTextSize(17);
        field.setBackground(theme.rounded(theme.chipFill, 16, this));
        field.setPadding(dp(16), dp(14), dp(16), dp(14));
        field.setMinLines(2);
        // Campo de texto normal multilínea: enter de retorno familiar,
        // sin acción Enviar/Hecho que lo vuelva flecha derecha.
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NONE
                | android.view.inputmethod.EditorInfo.IME_FLAG_NO_ENTER_ACTION);
        field.setText(testText);
        field.setSelection(field.getText().length());
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.setMargins(0, dp(10), 0, 0);
        field.setLayoutParams(fp);
        c.addView(field);
        c.addView(hint("Desliza para escribir · mantén una letra para acentos"));
        return c;
    }

    private View appearanceCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.SPARKLE, "Apariencia"));
        // Vista previa de alto fijo: refleja tema/tamaño/números sin mover nada.
        PreviewView preview = new PreviewView(this);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(148));
        pp.setMargins(0, dp(10), 0, dp(4));
        preview.setLayoutParams(pp);
        c.addView(preview);
        c.addView(label("Tema"));
        c.addView(segmented("theme", "matrix",
                new String[][]{{"matrix", "Matrix"}, {"matrix_soft", "Suave"}, {"light", "Claro"}}));
        c.addView(label("Tamaño"));
        c.addView(segmented("kb_height", "normal",
                new String[][]{{"small", "Pequeño"}, {"normal", "Exacto"}, {"large", "Grande"}}));
        c.addView(hint("Exacto = el tamaño de tu captura. Nunca salta al escribir."));
        c.addView(label("Una mano"));
        c.addView(segmented("one_hand", "off",
                new String[][]{{"off", "Completo"}, {"left", "Izquierda"}, {"right", "Derecha"}}));
        c.addView(toggle(Icons.Kind.KEYBOARD, "Fila de números",
                "123… siempre visible arriba", "number_row", true));
        return c;
    }

    private View writingCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.CURSOR, "Escritura"));
        c.addView(toggle(Icons.Kind.SPARKLE, "Sugerencias",
                "3 palabras arriba, aprende de ti", "suggestions", true));
        c.addView(toggle(Icons.Kind.CHECK, "Autocorrección",
                "Corrige al dar espacio", "autocorrect", true));
        c.addView(toggle(Icons.Kind.SHIFT, "Mayúscula automática",
                "Al empezar y tras punto", "autocap", true));
        c.addView(toggle(Icons.Kind.HAND, "Deslizar para escribir",
                "Pasa el dedo por las letras", "glide", true));
        c.addView(toggle(Icons.Kind.ENTER, "Doble espacio = punto",
                "Dos toques y pone «. »", "double_space", true));
        return c;
    }

    private View featuresCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.GRID, "Funciones"));
        c.addView(toggle(Icons.Kind.CLIPBOARD, "Portapapeles",
                "Historial local con fijados", "clipboard_on", true));
        c.addView(featureRow(Icons.Kind.TRANSLATE, "Traductor",
                "Sin internet, desde la barra de arriba"));
        c.addView(label("Idioma del traductor"));
        c.addView(segmented("translate_pair", "es-en",
                new String[][]{{"es-en", "ES→EN"}, {"es-pt", "ES→PT"},
                        {"es-fr", "ES→FR"}, {"en-es", "EN→ES"}}));
        c.addView(featureRow(Icons.Kind.MIC, "Dictado por voz",
                micGranted() ? "Micrófono permitido ✓" : "Permite el micrófono con el botón"));
        if (!micGranted()) {
            Button mic = pill("Permitir micrófono", true);
            mic.setOnClickListener(v -> requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO}, 7));
            c.addView(mic);
        }
        c.addView(featureRow(Icons.Kind.EMOJI, "Emojis y kaomoji",
                "Categorías, recientes y buscador"));
        c.addView(featureRow(Icons.Kind.CURSOR, "Editar texto",
                "Cursor, seleccionar, copiar y pegar"));
        c.addView(label("Idioma del teclado"));
        c.addView(segmented("kb_lang", "es",
                new String[][]{{"es", "Español"}, {"en", "English"}}));
        c.addView(toggle(Icons.Kind.FLOATING, "Teclado flotante",
                "Compacto y centrado, como Gboard", "floating", false));
        c.addView(featureRow(Icons.Kind.GIF, "GIF y pegatinas locales",
                "Generados en el teléfono, sin internet"));
        return c;
    }

    private View soundCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.SOUND, "Sonido y vibración"));
        c.addView(toggle(Icons.Kind.HAND, "Vibración al tocar",
                "Un toque suave en cada tecla", "vibration", true));
        c.addView(toggle(Icons.Kind.SOUND, "Sonido al tocar",
                "Clic de tecla del teléfono", "sound", false));
        return c;
    }

    private View privacyCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.SHIELD, "Privacidad"));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (String s : new String[]{"Sin internet", "Sin cuenta", "Sin anuncios"}) {
            TextView chip = text(s, 12, theme.onSurface, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(theme.rounded(theme.chipFill, 999, this));
            chip.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
            cp.setMargins(dp(3), dp(10), dp(3), 0);
            chip.setLayoutParams(cp);
            chips.addView(chip);
        }
        c.addView(chips);
        c.addView(hint("Lo que escribes no sale de tu teléfono. En contraseñas no aprende ni sugiere."));
        Button clear = pill("Borrar datos aprendidos y copias", false);
        clear.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("¿Borrar datos locales?")
                .setMessage("Se borran palabras aprendidas, copias y emojis recientes. "
                        + "Tus ajustes se quedan.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Borrar", (d, w) -> {
                    Store.clearPersonal(this);
                    Toast.makeText(this, "Datos locales borrados", Toast.LENGTH_SHORT).show();
                })
                .show());
        c.addView(clear);
        return c;
    }

    private View aboutCard() {
        LinearLayout c = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Icons.IconView logo = new Icons.IconView(this, Icons.Kind.LOGO, theme.onSurface);
        row.addView(logo, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(14), 0, 0, 0);
        texts.addView(text("Teclado DevCenterX", 17, theme.onSurface, true));
        texts.addView(text("Versión 5.0.0 · Gratis y de código abierto", 13,
                theme.onSurfaceVariant, false));
        texts.addView(text("Iconos Phosphor Fill (MIT) · phosphoricons.com", 12,
                theme.onSurfaceVariant, false));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(row);
        return c;
    }

    // ---------- Piezas reutilizables ----------

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(theme.rounded(theme.panelFill, 24, this));
        c.setPadding(dp(20), dp(18), dp(20), dp(18));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(18), dp(14), dp(18), 0);
        c.setLayoutParams(p);
        return c;
    }

    private View sectionTitle(Icons.Kind kind, String title) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout chip = new LinearLayout(this);
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(theme.rounded(theme.chipActive, 14, this));
        Icons.IconView icon = new Icons.IconView(this, kind, theme.onSurface);
        icon.setColors(theme.onSurface, theme.secondary);
        chip.addView(icon, new LinearLayout.LayoutParams(dp(26), dp(26)));
        row.addView(chip, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView t = text("  " + title, 19, theme.onSurface, true);
        row.addView(t);
        return row;
    }

    private View toggle(Icons.Kind kind, String title, String desc, String key, boolean def) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(64));
        row.setPadding(0, dp(6), 0, dp(6));
        Icons.IconView icon = new Icons.IconView(this, kind, theme.primary);
        icon.setColors(theme.primary, theme.secondary);
        row.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);
        texts.addView(text(title, 16, theme.onSurface, true));
        texts.addView(text(desc, 13, theme.onSurfaceVariant, false));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        Switch sw = new Switch(this);
        sw.setContentDescription(title);
        sw.setChecked(Store.bool(this, key, def));
        sw.setThumbTintList(ColorStateList.valueOf(theme.primary));
        sw.setTrackTintList(ColorStateList.valueOf(theme.chipActive));
        sw.setOnCheckedChangeListener((v, checked) -> {
            Store.setBool(this, key, checked);
            if ("number_row".equals(key)) build(); // vista previa, mismo scroll
        });
        row.addView(sw);
        row.setOnClickListener(v -> sw.setChecked(!sw.isChecked()));
        return row;
    }

    private View featureRow(Icons.Kind kind, String title, String desc) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(56));
        row.setPadding(0, dp(6), 0, dp(6));
        Icons.IconView icon = new Icons.IconView(this, kind, theme.primary);
        icon.setColors(theme.primary, theme.secondary);
        row.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, 0, 0);
        texts.addView(text(title, 16, theme.onSurface, true));
        texts.addView(text(desc, 13, theme.onSurfaceVariant, false));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private View segmented(String key, String def, String[][] options) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String current = Store.prefs(this).getString(key, def);
        for (String[] o : options) {
            Button b = pill(o[1], o[0].equals(current));
            b.setTextSize(14);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(50), 1);
            p.setMargins(dp(3), dp(8), dp(3), 0);
            b.setLayoutParams(p);
            b.setOnClickListener(v -> {
                Store.prefs(this).edit().putString(key, o[0]).apply();
                build();
            });
            row.addView(b);
        }
        return row;
    }

    private TextView label(String s) {
        TextView t = text(s, 14, theme.onSurface, true);
        t.setPadding(0, dp(14), 0, 0);
        return t;
    }

    private TextView hint(String s) {
        TextView t = text(s, 13, theme.onSurfaceVariant, false);
        t.setPadding(0, dp(10), 0, 0);
        return t;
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

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** Mini vista previa del teclado: alto fijo, refleja tema/tamaño/números. */
    private final class PreviewView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PreviewView(Context ctx) {
            super(ctx);
            setContentDescription("Vista previa del teclado");
        }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            String height = Store.prefs(getContext()).getString("kb_height", "normal");
            float scale = "small".equals(height) ? 0.86f : "large".equals(height) ? 1.0f : 0.94f;
            float kbH = h * scale, top = h - kbH;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(theme.bgBottom);
            cv.drawRoundRect(new RectF(0, top, w, h), dp(18), dp(18), paint);
            boolean numbers = Store.bool(getContext(), "number_row", true);
            String[] rows = numbers
                    ? new String[]{"1234567890", "qwertyuiop", "asdfghjklñ"}
                    : new String[]{"qwertyuiop", "asdfghjklñ", "zxcvbnm"};
            float pad = dp(8), gap = dp(4);
            float rowH = (kbH - pad * 2 - gap * 3) / 4f;
            paint.setTextAlign(Paint.Align.CENTER);
            for (int r = 0; r < rows.length; r++) {
                String row = rows[r];
                float keyW = (w - pad * 2 - gap * (row.length() - 1)) / row.length();
                float y = top + pad + r * (rowH + gap);
                for (int i = 0; i < row.length(); i++) {
                    float x = pad + i * (keyW + gap);
                    paint.setColor(theme.keyFill);
                    cv.drawRoundRect(new RectF(x, y, x + keyW, y + rowH),
                            dp(7), dp(7), paint);
                    paint.setColor(theme.onSurface);
                    paint.setTextSize(rowH * 0.44f);
                    cv.drawText(String.valueOf(row.charAt(i)), x + keyW / 2,
                            y + rowH / 2 + rowH * 0.16f, paint);
                }
            }
            // Fila inferior: ?123 · espacio Español · enter azul
            float y = top + pad + 3 * (rowH + gap);
            float[] widths = {0.16f, 0.58f, 0.18f};
            String[] labels = {"?123", "Español", "⏎"};
            float x = pad;
            for (int i = 0; i < 3; i++) {
                float keyW = (w - pad * 2 - gap * 2) * widths[i];
                paint.setColor(i == 2 ? theme.enterFill : i == 1 ? theme.keyFill
                        : theme.keySpecial);
                cv.drawRoundRect(new RectF(x, y, x + keyW, y + rowH),
                        i == 2 ? rowH / 2 : dp(7), i == 2 ? rowH / 2 : dp(7), paint);
                paint.setColor(0xffffffff);
                paint.setTextSize(rowH * (i == 1 ? 0.36f : 0.42f));
                cv.drawText(labels[i], x + keyW / 2, y + rowH / 2 + rowH * 0.15f, paint);
                x += keyW + gap;
            }
        }
    }
}
