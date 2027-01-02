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
import android.net.Uri;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Inicio y configuración v6 remodelados: logo protagonista, estado del
 * teclado de un vistazo, probar aquí, apariencia con vista previa,
 * Inteligencia (cuánto aprendió), diccionario personal y atajos, placer
 * al escribir y respaldo local. Poco texto, iconos Phosphor grandes.
 * Nada se mueve al cambiar opciones: scroll y texto se conservan.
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
        root.addView(intelligenceCard());
        root.addView(dictionaryCard());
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
        box.setPadding(dp(18), dp(28), dp(18), dp(26));
        Icons.IconView logo = new Icons.IconView(this, Icons.Kind.LOGO, theme.onSurface);
        logo.setContentDescription("Logo: teclado completo en miniatura, tecla central verde con la X de DevCenterX, espacio y enter azul");
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(196), dp(196));
        logoLp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(logo, logoLp);
        TextView title = text("Teclado DevCenterX", 34, theme.onSurface, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView sub = text("Matrix · aprende de ti · todo local y privado", 15,
                theme.onSurfaceVariant, false);
        sub.setGravity(Gravity.CENTER);
        box.addView(sub);
        // Chips de un vistazo: idioma, aprendizaje, sin internet.
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setGravity(Gravity.CENTER);
        String lang = Store.prefs(this).getString("kb_lang", "es");
        String langName = "en".equals(lang) ? "English" : "pt".equals(lang)
                ? "Português" : "fr".equals(lang) ? "Français" : "Español";
        for (String chipText : new String[]{langName,
                Store.model(this).learnedWords() + " aprendidas",
                "Sin internet"}) {
            TextView chip = text(chipText, 12, theme.onSurface, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(theme.rounded(theme.chipFill, 999, this));
            chip.setPadding(dp(12), dp(7), dp(12), dp(7));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.setMargins(dp(4), dp(12), dp(4), 0);
            chip.setLayoutParams(cp);
            chips.addView(chip);
        }
        box.addView(chips);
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


    // ---------- Inteligencia: cuánto aprendió, nivel, respaldo ----------
    private View intelligenceCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.SPARKLE, "Inteligencia"));
        Learn.Model m = Store.model(this);
        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(statBox(String.valueOf(m.learnedWords()), "palabras"));
        stats.addView(statBox(String.valueOf(m.learnedPhrases()), "frases"));
        stats.addView(statBox(String.valueOf(m.learnedCorrections()), "correcciones"));
        c.addView(stats);
        double acc = m.accuracy();
        c.addView(hint(acc < 0
                ? "Se entrena solo con lo que confirmas. Si deshaces una "
                        + "corrección, aprende a no repetirla."
                : "Aciertos de corrección: " + Math.round(acc * 100)
                        + "% · entrenamientos: " + m.trained));
        c.addView(label("Nivel de autocorrección"));
        c.addView(segmented("autocorrect_level", "normal",
                new String[][]{{"suave", "Suave"}, {"normal", "Normal"}, {"fuerte", "Fuerte"}}));
        c.addView(toggle(Icons.Kind.SHIELD, "Aprender de mi escritura",
                "Palabras, frases y emojis solo en tu teléfono", "learn_on", true));
        c.addView(toggle(Icons.Kind.LOCK, "Modo incógnito",
                "No aprende ni guarda copias mientras esté activo", "incognito", false));
        Button exportBtn = pill("Exportar respaldo local", false);
        exportBtn.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TITLE, "teclado-devcenterx-respaldo.txt");
            try { startActivityForResult(i, 41); }
            catch (Exception e) { Toast.makeText(this,
                    "No hay app para guardar el archivo", Toast.LENGTH_SHORT).show(); }
        });
        c.addView(exportBtn);
        Button importBtn = pill("Importar respaldo local", false);
        importBtn.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            try { startActivityForResult(i, 42); }
            catch (Exception e) { Toast.makeText(this,
                    "No hay app para abrir el archivo", Toast.LENGTH_SHORT).show(); }
        });
        c.addView(importBtn);
        c.addView(hint("El respaldo guarda ajustes, diccionario, atajos y "
                + "aprendizaje en un archivo tuyo. Sin portapapeles, sin nube."));
        Button clearLearn = pill("Borrar solo lo aprendido", false);
        clearLearn.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("¿Borrar lo aprendido?")
                .setMessage("Se borran palabras, frases y correcciones "
                        + "aprendidas. Tu diccionario y atajos se quedan.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Borrar", (d, w) -> {
                    Store.clearLearningOnly(this);
                    Toast.makeText(this, "Aprendizaje borrado", Toast.LENGTH_SHORT).show();
                    build();
                }).show());
        c.addView(clearLearn);
        return c;
    }
    private View statBox(String value, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(theme.rounded(theme.chipFill, 18, this));
        box.setPadding(dp(8), dp(12), dp(8), dp(12));
        TextView v = text(value, 24, theme.onSurface, true);
        v.setGravity(Gravity.CENTER);
        box.addView(v);
        TextView l = text(label, 12, theme.onSurfaceVariant, false);
        l.setGravity(Gravity.CENTER);
        box.addView(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(4), dp(10), dp(4), 0);
        box.setLayoutParams(p);
        return box;
    }

    // ---------- Diccionario personal y atajos editables ----------
    private View dictionaryCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.PENCIL, "Diccionario y atajos"));
        Learn.Model m = Store.model(this);
        c.addView(hint("Tus palabras nunca se corrigen. Un atajo se expande "
                + "al pulsar espacio: dcx → DevCenterX."));
        if (m.personal.isEmpty()) c.addView(hint("Sin palabras personales todavía."));
        for (String w : new java.util.ArrayList<>(m.personal)) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(48));
            TextView t = text(w, 16, theme.onSurface, false);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            Button del = pill("Borrar", false);
            del.setLayoutParams(new LinearLayout.LayoutParams(dp(104), dp(44)));
            del.setOnClickListener(v -> {
                Store.model(this).removePersonal(w);
                Store.saveModel(this);
                build();
            });
            row.addView(del);
            c.addView(row);
        }
        EditText wordField = editField("Palabra personal, ej. Xochimilco");
        c.addView(wordField);
        Button addWord = pill("Añadir palabra", true);
        addWord.setOnClickListener(v -> {
            String w = wordField.getText().toString().trim();
            if (Store.model(this).addPersonal(w)) {
                Store.saveModel(this);
                Toast.makeText(this, "«" + w + "» añadida", Toast.LENGTH_SHORT).show();
                build();
            } else Toast.makeText(this, "Palabra no válida o repetida",
                    Toast.LENGTH_SHORT).show();
        });
        c.addView(addWord);
        if (!m.shortcuts.isEmpty()) c.addView(label("Atajos"));
        for (java.util.Map.Entry<String, String> e
                : new java.util.ArrayList<>(m.shortcuts.entrySet())) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(48));
            TextView t = text(e.getKey() + " → " + e.getValue(), 15, theme.onSurface, false);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            Button del = pill("Borrar", false);
            del.setLayoutParams(new LinearLayout.LayoutParams(dp(104), dp(44)));
            String key = e.getKey();
            del.setOnClickListener(v -> {
                Store.model(this).removeShortcut(key);
                Store.saveModel(this);
                build();
            });
            row.addView(del);
            c.addView(row);
        }
        EditText shortField = editField("Atajo, ej. dcx");
        c.addView(shortField);
        EditText expField = editField("Se expande a, ej. DevCenterX");
        c.addView(expField);
        Button addShort = pill("Añadir atajo", true);
        addShort.setOnClickListener(v -> {
            if (Store.model(this).addShortcut(shortField.getText().toString(),
                    expField.getText().toString())) {
                Store.saveModel(this);
                Toast.makeText(this, "Atajo añadido", Toast.LENGTH_SHORT).show();
                build();
            } else Toast.makeText(this, "Atajo no válido", Toast.LENGTH_SHORT).show();
        });
        c.addView(addShort);
        return c;
    }
    private EditText editField(String hintText) {
        EditText f = new EditText(this);
        f.setHint(hintText);
        f.setHintTextColor(theme.onSurfaceVariant);
        f.setTextColor(theme.onSurface);
        f.setTextSize(16);
        f.setBackground(theme.rounded(theme.chipFill, 16, this));
        f.setPadding(dp(16), dp(12), dp(16), dp(12));
        f.setSingleLine(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(10), 0, 0);
        f.setLayoutParams(p);
        return f;
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == 41) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new java.io.IOException("sin salida");
                out.write(Store.exportBackup(this).getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, "Respaldo guardado", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "No se pudo guardar el respaldo",
                        Toast.LENGTH_SHORT).show();
            }
        } else if (request == 42) {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new java.io.IOException("sin entrada");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line).append('\n');
                        if (sb.length() > 4_000_000) break;
                    }
                }
                if (Store.importBackup(this, sb.toString())) {
                    Toast.makeText(this, "Respaldo importado", Toast.LENGTH_SHORT).show();
                    build();
                } else Toast.makeText(this,
                        "Ese archivo no es un respaldo válido; no se tocó nada",
                        Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "No se pudo leer el archivo",
                        Toast.LENGTH_SHORT).show();
            }
        }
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
        c.addView(label("Altura del teclado"));
        c.addView(segmented("kb_height", "normal",
                new String[][]{{"xsmall", "Mini"}, {"small", "Pequeño"},
                        {"normal", "Exacto"}, {"large", "Grande"}, {"xlarge", "XL"}}));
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
        c.addView(toggle(Icons.Kind.CHECK, "Autocorrección inteligente",
                "Acentos, vecinas y pegadas · borra para deshacer", "autocorrect", true));
        c.addView(toggle(Icons.Kind.SPARKLE, "Predicción siguiente palabra",
                "Por contexto, todo local sin internet", "prediction", true));
        c.addView(toggle(Icons.Kind.EMOJI, "Emoji sugerido",
                "Según la palabra que escribes", "emoji_suggest", true));
        c.addView(toggle(Icons.Kind.SPARKLE, "Burbuja de tecla",
                "La letra grande sobre el dedo al presionar", "key_popup", true));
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
                new String[][]{{"es-en", "ES→EN"}, {"en-es", "EN→ES"},
                        {"es-pt", "ES→PT"}, {"pt-es", "PT→ES"},
                        {"es-fr", "ES→FR"}, {"fr-es", "FR→ES"}}));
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
                new String[][]{{"es", "Español"}, {"en", "English"},
                        {"pt", "Português"}, {"fr", "Français"}}));
        c.addView(toggle(Icons.Kind.FLOATING, "Teclado flotante",
                "Compacto y centrado, como Gboard", "floating", false));
        c.addView(featureRow(Icons.Kind.GIF, "GIF y pegatinas locales",
                "Generados en el teléfono, sin internet"));
        return c;
    }

    private View soundCard() {
        LinearLayout c = card();
        c.addView(sectionTitle(Icons.Kind.SPARKLE, "Placer al escribir"));
        c.addView(label("Tecla que se hunde y regresa"));
        c.addView(segmented("feel_level", "normal",
                new String[][]{{"off", "Apagado"}, {"suave", "Suave"}, {"normal", "Normal"}}));
        c.addView(toggle(Icons.Kind.HAND, "Vibración al tocar",
                "Háptica fina en cada tecla", "vibration", true));
        c.addView(label("Intensidad de vibración"));
        c.addView(segmented("vib_level", "normal",
                new String[][]{{"suave", "Suave"}, {"normal", "Normal"}, {"fuerte", "Fuerte"}}));
        c.addView(toggle(Icons.Kind.SOUND, "Sonido al tocar",
                "Clic agradable y bajito", "sound", false));
        c.addView(label("Volumen del clic"));
        c.addView(segmented("sound_level", "normal",
                new String[][]{{"suave", "Suave"}, {"normal", "Normal"}, {"fuerte", "Fuerte"}}));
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
        c.addView(hint("Lo que escribes no sale de tu teléfono: sin internet, la "
                + "inteligencia es local. En contraseñas, enlaces, correos, números "
                + "e incógnito no corrige, no sugiere ni aprende. Lo de servidor de "
                + "Google (GIF en la nube, traducción neuronal, sincronización) no "
                + "se finge: aquí todo es equivalente local o no está."));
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
        texts.addView(text("Versión 6.1.0 · Gratis y de código abierto", 13,
                theme.onSurfaceVariant, false));
        texts.addView(text("Diccionarios locales: ES " + Smart.dictSizeEs()
                + " · EN " + Smart.dictSizeEn() + " formas", 12,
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
