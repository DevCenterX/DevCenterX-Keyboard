package com.devcenterx.teclado;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Teclado DevCenterX v2: Matrix verde translúcido igual a la captura de referencia,
 * iconos vectoriales propios, todo local y sin permiso INTERNET.
 */
public class KeyboardService extends InputMethodService {
    private enum Layout { LETTERS, SYMBOLS, EMOJI, CLIPBOARD, MENU, CURSOR }
    private Layout layout = Layout.LETTERS;
    private Theme theme;
    private MatrixLayout root;
    private LinearLayout toolbarBox, keysBox, panelBox, suggestRow;
    private TextView translateIn, translateOut;
    private boolean shift, capsLock, translateMode, passwordField;
    private int symbolPage;
    private long lastShiftTap, lastSpaceTap;
    private final StringBuilder currentWord = new StringBuilder();
    private final StringBuilder translateBuffer = new StringBuilder();
    private String previousWord = "";
    private SpeechRecognizer recognizer;
    private boolean listening;
    private ClipboardManager clipboard;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable deleteRepeat;

    private static final String[][] EMOJI_CATS = {
        {"Recientes", ""},
        {"Caras", "😀 😁 😂 🤣 😊 😍 😘 😎 🤔 😴 😢 😭 😡 🥳 😇 🤩 😜 🙃 😌 🤗 🫡 🤯 🥹 😏"},
        {"Manos", "👍 👎 👏 🙏 💪 👌 ✌️ 🤞 👋 🤝 👊 ✋ 🖐️ 👆 👇 👈 👉 ❤️ 🔥 ⭐ ✨ 💯 🎉 🚀 💡"},
        {"Cosas", "📱 💻 ⌨️ 🎮 ⚽ 🏀 🎵 🎧 📷 🚗 ✈️ 🏠 🍕 🍔 ☕ 🍺 🎂 🌮 🍎 🐶 🐱 🌙 ☀️ 🌧️"},
        {"Símbolos", "✅ ❌ ⚠️ ℹ️ ➕ ➖ ✖️ ➗ 💲 💰 📈 📉 🔒 🔓 🔑 📌 📎 ✂️ ❗ ❓ 💬 🔔 ⏰ 📅"}
    };

    @Override public void onCreate() {
        super.onCreate();
        clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) clipboard.addPrimaryClipChangedListener(() -> {
            if (!Store.bool(this, "clipboard_on", true) || passwordField) return;
            try {
                ClipData clip = clipboard.getPrimaryClip();
                if (clip == null || clip.getItemCount() == 0) return;
                if (Build.VERSION.SDK_INT >= 33 && clip.getDescription() != null
                        && clip.getDescription().getExtras() != null
                        && clip.getDescription().getExtras().getBoolean("android.content.extra.IS_SENSITIVE"))
                    return;
                CharSequence t = clip.getItemAt(0).coerceToText(this);
                if (t != null) Store.addClip(this, t.toString());
            } catch (Exception ignored) { }
        });
    }

    @Override public View onCreateInputView() {
        theme = Theme.of(this);
        root = new MatrixLayout(this, theme);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(6), dp(4), dp(6), dp(8));
        toolbarBox = new LinearLayout(this);
        root.addView(toolbarBox, lp(-1, dp(56)));
        suggestRow = new LinearLayout(this);
        suggestRow.setOrientation(LinearLayout.HORIZONTAL);
        suggestRow.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(suggestRow, lp(-1, 0));
        panelBox = new LinearLayout(this);
        panelBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(panelBox);
        keysBox = new LinearLayout(this);
        keysBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(keysBox);
        render();
        return root;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        passwordField = isPassword(info);
        currentWord.setLength(0);
        previousWord = "";
        translateMode = false;
        symbolPage = 0;
        layout = isNumeric(info) ? Layout.SYMBOLS : Layout.LETTERS;
        shift = Store.bool(this, "autocap", true) && !passwordField;
        capsLock = false;
        if (root != null) {
            // Tema puede haber cambiado en Ajustes: reconstruir vista.
            Theme fresh = Theme.of(this);
            if (fresh.dark != theme.dark) setInputView(onCreateInputView());
            else render();
        }
    }

    @Override public void onFinishInputView(boolean finishingInput) {
        stopDeleteRepeat();
        stopVoice();
        super.onFinishInputView(finishingInput);
    }

    @Override public void onDestroy() {
        stopDeleteRepeat();
        stopVoice();
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        super.onDestroy();
    }

    private boolean isPassword(EditorInfo info) {
        if (info == null) return false;
        int v = info.inputType & InputType.TYPE_MASK_VARIATION;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        return v == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                || (cls == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD);
    }

    private boolean isNumeric(EditorInfo info) {
        if (info == null) return false;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        return cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE
                || cls == InputType.TYPE_CLASS_DATETIME;
    }

    // ---------------- Barra superior (5 iconos, como la captura) ----------------
    private void buildToolbar() {
        toolbarBox.removeAllViews();
        toolbarBox.setOrientation(LinearLayout.HORIZONTAL);
        toolbarBox.setGravity(Gravity.CENTER_VERTICAL);
        toolbarBox.addView(toolIcon(Icons.Kind.GRID, "Menú del teclado",
                layout == Layout.MENU || layout == Layout.EMOJI, () -> {
                    layout = layout == Layout.MENU ? Layout.LETTERS : Layout.MENU; render();
                }));
        toolbarBox.addView(toolIcon(Icons.Kind.CLIPBOARD, "Portapapeles",
                layout == Layout.CLIPBOARD, () -> {
                    layout = layout == Layout.CLIPBOARD ? Layout.LETTERS : Layout.CLIPBOARD; render();
                }));
        toolbarBox.addView(toolIcon(Icons.Kind.TRANSLATE, "Traductor local",
                translateMode, () -> {
                    if (passwordField) { toast("Traductor desactivado en contraseñas"); return; }
                    translateMode = !translateMode;
                    if (translateMode) { layout = Layout.LETTERS; translateBuffer.setLength(0); }
                    render();
                }));
        toolbarBox.addView(toolIcon(Icons.Kind.CURSOR, "Editar texto y mover cursor",
                layout == Layout.CURSOR, () -> {
                    layout = layout == Layout.CURSOR ? Layout.LETTERS : Layout.CURSOR; render();
                }));
        // Micrófono en círculo translúcido a la derecha, como la captura.
        FrameLayout micCell = new FrameLayout(this);
        micCell.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1));
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(theme.keyBg(listening ? theme.chipActive : theme.keyFill,
                theme.keyPressed, 999, this));
        circle.setContentDescription(listening ? "Escuchando, toca para detener" : "Dictado por voz");
        circle.setClickable(true);
        circle.setFocusable(true);
        Icons.IconView mic = new Icons.IconView(this, Icons.Kind.MIC,
                listening ? theme.primary : theme.iconTint);
        mic.setColors(listening ? theme.primary : theme.iconTint, theme.primary);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(27), dp(27), Gravity.CENTER);
        circle.addView(mic, ip);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(48), dp(48),
                Gravity.CENTER_VERTICAL | Gravity.END);
        cp.setMargins(0, 0, dp(4), 0);
        micCell.addView(circle, cp);
        pressScale(circle);
        circle.setOnClickListener(v -> { buzz(v); toggleVoice(); });
        toolbarBox.addView(micCell);
    }

    private View toolIcon(Icons.Kind kind, String desc, boolean active, Runnable action) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1));
        cell.setContentDescription(desc);
        cell.setClickable(true);
        cell.setFocusable(true);
        if (active) cell.setBackground(theme.rounded(theme.chipActive, 16, this));
        Icons.IconView icon = new Icons.IconView(this, kind,
                active ? theme.primary : theme.iconTint);
        icon.setColors(active ? theme.primary : theme.iconTint, theme.primary);
        cell.addView(icon, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        pressScale(cell);
        cell.setOnClickListener(v -> { buzz(v); action.run(); });
        return cell;
    }

    /** Escala sutil al presionar: respuesta táctil sin perder la estética. */
    private void pressScale(View v) {
        v.setOnTouchListener((view, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(60).start();
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(90).start();
            }
            return false;
        });
    }

    // ---------------- Render ----------------
    private void render() {
        if (root == null) return;
        buildToolbar();
        renderSuggestions();
        panelBox.removeAllViews();
        if (translateMode) panelBox.addView(translatePanel());
        keysBox.removeAllViews();
        switch (layout) {
            case EMOJI: keysBox.addView(emojiPanel()); break;
            case CLIPBOARD: keysBox.addView(clipboardPanel()); break;
            case MENU: keysBox.addView(menuPanel()); break;
            case CURSOR: keysBox.addView(cursorPanel()); break;
            case SYMBOLS: buildSymbols(); break;
            default: buildLetters();
        }
    }

    /**
     * Sugerencias sin tapar la barra de la captura: la fila solo aparece
     * mientras escribes (o hay siguiente palabra) y se oculta en reposo.
     */
    private void renderSuggestions() {
        suggestRow.removeAllViews();
        LinearLayout.LayoutParams rowLp = (LinearLayout.LayoutParams) suggestRow.getLayoutParams();
        if (passwordField) {
            rowLp.height = dp(36);
            LinearLayout box = new LinearLayout(this);
            box.setGravity(Gravity.CENTER);
            Icons.IconView lock = new Icons.IconView(this, Icons.Kind.LOCK, theme.iconMuted);
            box.addView(lock, new LinearLayout.LayoutParams(dp(18), dp(18)));
            TextView t = label("  Campo seguro: sin sugerencias ni aprendizaje");
            box.addView(t);
            suggestRow.addView(box, lp(-1, -1));
            suggestRow.setLayoutParams(rowLp);
            return;
        }
        boolean typing = currentWord.length() > 0;
        boolean hasNext = !previousWord.isEmpty() && Brain.NEXT.containsKey(Brain.norm(previousWord));
        if (!Store.bool(this, "suggestions", true) || (!typing && !hasNext)) {
            rowLp.height = 0;
            suggestRow.setLayoutParams(rowLp);
            return;
        }
        List<String> s = Brain.suggest(currentWord.toString(), Store.learned(this), previousWord);
        if (s.isEmpty()) { rowLp.height = 0; suggestRow.setLayoutParams(rowLp); return; }
        rowLp.height = dp(42);
        suggestRow.setLayoutParams(rowLp);
        for (String word : s) {
            Button b = new Button(this);
            b.setText(word);
            b.setAllCaps(false);
            b.setTextSize(15);
            b.setTextColor(theme.onSurface);
            b.setBackground(theme.keyBg(theme.chipFill, theme.chipActive, 999, this));
            b.setContentDescription("Sugerencia: " + word);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(38), 1);
            p.setMargins(dp(3), dp(2), dp(3), dp(2));
            b.setLayoutParams(p);
            pressScale(b);
            b.setOnClickListener(v -> { buzz(v); pickSuggestion(word); });
            suggestRow.addView(b);
        }
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(theme.onSurfaceVariant);
        t.setTextSize(13);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void pickSuggestion(String word) {
        if (translateMode) { replaceTranslateWord(word); return; }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || word.isEmpty()) return;
        if (currentWord.length() > 0) ic.deleteSurroundingText(currentWord.length(), 0);
        String out = (shift || capsLock) && currentWord.length() == 0
                ? Character.toUpperCase(word.charAt(0)) + word.substring(1) : word;
        ic.commitText(out + " ", 1);
        Store.learn(this, word);
        previousWord = word;
        currentWord.setLength(0);
        if (shift && !capsLock) shift = false;
        render();
    }

    // ---------------- Teclas ----------------
    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER);
        return r;
    }

    private Button key(String label, float weight, int fill, int pressed, int textColor,
                       float textSize, float radius) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(textSize);
        b.setTextColor(textColor);
        b.setTypeface(Typeface.DEFAULT);
        b.setBackground(theme.keyBg(fill, pressed, radius, this));
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(0);
        b.setMinHeight(dp(52));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(50), weight);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(p);
        pressScale(b);
        return b;
    }

    private Button letterKey(String letter) {
        String shown = (shift || capsLock) ? letter.toUpperCase(Locale.ROOT) : letter;
        Button b = key(shown, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 21, 10);
        b.setOnClickListener(v -> { buzz(v); typeText(shown); });
        String accents = accentsFor(letter);
        if (accents != null) b.setOnLongClickListener(v -> { buzz(v); showAccents(v, accents); return true; });
        return b;
    }

    /** Tecla con icono vectorial (shift, borrar, emoji, enter). */
    private FrameLayout iconKey(Icons.Kind kind, float weight, int fill, int pressed,
                                int iconColor, String desc, Runnable action) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(theme.keyBg(fill, pressed, 10, this));
        f.setContentDescription(desc);
        f.setClickable(true);
        f.setFocusable(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(50), weight);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        f.setLayoutParams(p);
        Icons.IconView icon = new Icons.IconView(this, kind, iconColor);
        icon.setColors(iconColor, theme.primary);
        f.addView(icon, new FrameLayout.LayoutParams(dp(27), dp(27), Gravity.CENTER));
        pressScale(f);
        f.setOnClickListener(v -> { buzz(v); action.run(); });
        return f;
    }

    private String accentsFor(String l) {
        switch (l) {
            case "a": return "áàäâãåā";
            case "e": return "éèëêē";
            case "i": return "íìïîī";
            case "o": return "óòöôõō";
            case "u": return "úùüûū";
            case "n": return "ñń";
            case "c": return "çć";
            case "y": return "ýÿ";
            default: return null;
        }
    }

    private void showAccents(View anchor, String variants) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackground(theme.rounded(theme.panelFill, 16, this));
        box.setPadding(dp(6), dp(6), dp(6), dp(6));
        PopupWindow pop = new PopupWindow(box, -2, -2, true);
        pop.setElevation(dp(8));
        for (char ch : variants.toCharArray()) {
            String s = String.valueOf((shift || capsLock) ? Character.toUpperCase(ch) : ch);
            Button b = key(s, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 20, 10);
            b.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(52)));
            b.setOnClickListener(v -> { typeText(s); pop.dismiss(); });
            box.addView(b);
        }
        pop.showAsDropDown(anchor, 0, -dp(124));
    }

    private void buildLetters() {
        if (Store.bool(this, "number_row", true)) {
            LinearLayout r = row();
            String[] longSymbols = {"!", "@", "#", "$", "%", "^", "&", "*", "(", ")"};
            char[] digits = "1234567890".toCharArray();
            for (int i = 0; i < digits.length; i++) {
                String s = String.valueOf(digits[i]);
                String sym = longSymbols[i];
                Button b = key(s, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 20, 10);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1));
                ((LinearLayout.LayoutParams) b.getLayoutParams()).setMargins(dp(3), dp(3), dp(3), dp(3));
                b.setContentDescription(s + ", toque largo para " + sym);
                b.setOnClickListener(v -> { buzz(v); typeText(s); });
                b.setOnLongClickListener(v -> { buzz(v); typeText(sym); return true; });
                r.addView(b);
            }
            keysBox.addView(r);
        }
        addLetterRow("qwertyuiop");
        addLetterRow("asdfghjklñ");
        LinearLayout r3 = row();
        boolean upper = shift || capsLock;
        r3.addView(iconKey(capsLock ? Icons.Kind.CAPS : Icons.Kind.SHIFT, 1.45f,
                upper ? theme.chipActive : theme.keySpecial,
                theme.keySpecialPressed,
                upper ? theme.primary : theme.iconTint,
                capsLock ? "Bloqueo de mayúsculas activado" : shift ? "Mayúscula activada" : "Mayúsculas",
                () -> {
                    long now = System.currentTimeMillis();
                    if (now - lastShiftTap < 350) { capsLock = !capsLock; shift = capsLock; }
                    else if (capsLock) { capsLock = false; shift = false; }
                    else shift = !shift;
                    lastShiftTap = now;
                    render();
                }));
        for (char ch : "zxcvbnm".toCharArray()) r3.addView(letterKey(String.valueOf(ch)));
        r3.addView(deleteKey(1.45f));
        keysBox.addView(r3);
        keysBox.addView(bottomRow(false));
    }

    private void addLetterRow(String letters) {
        LinearLayout r = row();
        for (char ch : letters.toCharArray()) r.addView(letterKey(String.valueOf(ch)));
        keysBox.addView(r);
    }

    private void buildSymbols() {
        String[][] pages = {
            {"1234567890", "@#€%&-+()", "*\":;!?/\\"},
            {"~`|•√π÷×§∆", "£¥¢^°={}[]", "<>©®™✓_—…"}
        };
        String[] rows = pages[symbolPage];
        for (int i = 0; i < rows.length; i++) {
            LinearLayout r = row();
            for (char ch : rows[i].toCharArray()) {
                String s = String.valueOf(ch);
                Button b = key(s, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 18, 10);
                b.setOnClickListener(v -> { buzz(v); typeText(s); });
                r.addView(b);
            }
            if (i == rows.length - 1) r.addView(deleteKey(1.25f));
            keysBox.addView(r);
        }
        keysBox.addView(bottomRow(true));
    }

    /** Fila inferior igual a la captura: ?123 · / · emoji · Español · . · enter azul. */
    private LinearLayout bottomRow(boolean symbols) {
        LinearLayout r = row();
        Button mode = key(symbols ? "ABC" : "?123", 1.35f, theme.keySpecial,
                theme.keySpecialPressed, theme.onSurface, 16, 999);
        mode.setContentDescription(symbols ? "Volver a letras" : "Símbolos y números");
        mode.setOnClickListener(v -> {
            buzz(v);
            layout = symbols ? Layout.LETTERS : Layout.SYMBOLS;
            render();
        });
        r.addView(mode);

        if (symbols) {
            Button page = key(symbolPage == 0 ? "=\\<" : "?123", 0.85f, theme.keySpecial,
                    theme.keySpecialPressed, theme.onSurface, 14, 14);
            page.setContentDescription("Más símbolos");
            page.setOnClickListener(v -> { buzz(v); symbolPage = symbolPage == 0 ? 1 : 0; render(); });
            r.addView(page);
        } else {
            Button slash = key("/", 0.8f, theme.keySpecial, theme.keySpecialPressed,
                    theme.onSurface, 19, 14);
            slash.setOnClickListener(v -> { buzz(v); typeText("/"); });
            slash.setOnLongClickListener(v -> { buzz(v); showAccents(v, "/\\|_—-"); return true; });
            r.addView(slash);
        }

        r.addView(iconKey(Icons.Kind.EMOJI, 0.95f, theme.keySpecial, theme.keySpecialPressed,
                theme.iconTint, "Emojis", () -> { layout = Layout.EMOJI; render(); }));

        Button space = key("Español", 3.6f, theme.keyFill, theme.keyPressed,
                theme.onSurfaceVariant, 16, 14);
        space.setContentDescription("Espacio. Desliza para mover el cursor");
        final float[] downX = {0};
        final boolean[] swiped = {false};
        space.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                downX[0] = e.getX(); swiped[0] = false;
                v.animate().scaleX(0.98f).scaleY(0.94f).setDuration(60).start();
            }
            if (e.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = e.getX() - downX[0];
                if (Math.abs(dx) > dp(28)) {
                    swiped[0] = true;
                    moveCursor(dx > 0 ? 1 : -1);
                    downX[0] = e.getX();
                    buzz(v);
                }
            }
            if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).start();
            }
            return false;
        });
        space.setOnClickListener(v -> { if (!swiped[0]) { buzz(v); onSpace(); } });
        r.addView(space);

        Button dot = key(".", 0.8f, theme.keySpecial, theme.keySpecialPressed,
                theme.onSurface, 20, 14);
        dot.setContentDescription("Punto, toque largo para más signos");
        dot.setOnClickListener(v -> { buzz(v); typeText("."); });
        dot.setOnLongClickListener(v -> { buzz(v); showAccents(v, ".,;:!?¿¡-—_()\"'"); return true; });
        r.addView(dot);

        FrameLayout enter = iconKey(Icons.Kind.ENTER, 1.45f, theme.enterFill, theme.enterPressed,
                0xffffffff, translateMode ? "Insertar traducción" : "Enter", this::onEnter);
        enter.setBackground(theme.keyBg(theme.enterFill, theme.enterPressed, 999, this));
        r.addView(enter);
        return r;
    }

    private FrameLayout deleteKey(float weight) {
        FrameLayout f = iconKey(Icons.Kind.DELETE, weight, theme.keySpecial,
                theme.keySpecialPressed, theme.iconTint, "Borrar", this::onDelete);
        f.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(60).start();
                deleteRepeat = new Runnable() {
                    @Override public void run() {
                        onDelete();
                        handler.postDelayed(this, 55);
                    }
                };
                handler.postDelayed(deleteRepeat, 420);
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).start();
                stopDeleteRepeat();
            }
            return false;
        });
        return f;
    }

    private void stopDeleteRepeat() {
        if (deleteRepeat != null) { handler.removeCallbacks(deleteRepeat); deleteRepeat = null; }
    }

    private void moveCursor(int dir) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || translateMode) return;
        ic.sendKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,
                dir > 0 ? android.view.KeyEvent.KEYCODE_DPAD_RIGHT
                        : android.view.KeyEvent.KEYCODE_DPAD_LEFT));
        currentWord.setLength(0);
    }

    // ---------------- Escritura ----------------
    private void typeText(String s) {
        if (s == null || s.isEmpty()) return;
        if (translateMode) {
            translateBuffer.append(s);
            if (s.length() == 1 && Character.isLetter(s.charAt(0)))
                currentWord.append(s.toLowerCase(Locale.ROOT));
            else if (!Character.isLetterOrDigit(s.charAt(0))) currentWord.setLength(0);
            updateTranslatePanel();
            if (shift && !capsLock && s.length() == 1 && Character.isLetter(s.charAt(0))) {
                shift = false; render();
            } else renderSuggestions();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.commitText(s, 1);
        if (s.length() == 1 && Character.isLetter(s.charAt(0))) {
            currentWord.append(s.toLowerCase(Locale.ROOT));
        } else if (".?!".contains(s)) {
            finishWord();
            if (Store.bool(this, "autocap", true)) shift = true;
            render();
            return;
        } else if (!Character.isLetterOrDigit(s.charAt(0))) {
            finishWord();
        }
        if (shift && !capsLock && s.length() == 1 && Character.isLetter(s.charAt(0))) {
            shift = false;
            render();
            return;
        }
        renderSuggestions();
    }

    private void finishWord() {
        if (currentWord.length() > 0 && !passwordField) {
            previousWord = currentWord.toString();
            Store.learn(this, previousWord);
        }
        currentWord.setLength(0);
    }

    private void onSpace() {
        long now = System.currentTimeMillis();
        if (translateMode) {
            translateBuffer.append(' ');
            finishWord();
            updateTranslatePanel();
            renderSuggestions();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (now - lastSpaceTap < 320 && Store.bool(this, "double_space", true)
                && currentWord.length() == 0) {
            ic.deleteSurroundingText(1, 0);
            ic.commitText(". ", 1);
            if (Store.bool(this, "autocap", true)) shift = true;
            lastSpaceTap = 0;
            render();
            return;
        }
        lastSpaceTap = now;
        if (Store.bool(this, "autocorrect", true) && !passwordField && currentWord.length() > 1) {
            String fix = Brain.correctionFor(currentWord.toString());
            if (fix != null && !fix.equals(currentWord.toString())) {
                ic.deleteSurroundingText(currentWord.length(), 0);
                ic.commitText(fix, 1);
                currentWord.setLength(0);
                currentWord.append(fix);
            }
        }
        finishWord();
        ic.commitText(" ", 1);
        renderSuggestions();
    }

    private void onDelete() {
        if (translateMode) {
            if (translateBuffer.length() > 0) translateBuffer.deleteCharAt(translateBuffer.length() - 1);
            if (currentWord.length() > 0) currentWord.deleteCharAt(currentWord.length() - 1);
            updateTranslatePanel();
            renderSuggestions();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) ic.commitText("", 1);
        else ic.deleteSurroundingText(1, 0);
        if (currentWord.length() > 0) currentWord.deleteCharAt(currentWord.length() - 1);
        renderSuggestions();
    }

    private void onEnter() {
        if (translateMode) { insertTranslation(); return; }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        finishWord();
        EditorInfo info = getCurrentInputEditorInfo();
        int action = info == null ? EditorInfo.IME_ACTION_NONE
                : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean multiline = info != null
                && (info.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        if (!multiline && action != EditorInfo.IME_ACTION_NONE
                && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action);
        } else {
            ic.commitText("\n", 1);
            if (Store.bool(this, "autocap", true)) shift = true;
            render();
        }
    }

    // ---------------- Paneles translúcidos ----------------
    private LinearLayout panelShell() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.rounded(theme.panelFill, 20, this));
        box.setPadding(dp(10), dp(8), dp(10), dp(10));
        LinearLayout.LayoutParams p = lp(-1, dp(302));
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        box.setLayoutParams(p);
        return box;
    }

    private View panelHeader(Icons.Kind kind, String title, Runnable back) {
        LinearLayout head = row();
        head.setGravity(Gravity.CENTER_VERTICAL);
        Icons.IconView icon = new Icons.IconView(this, kind, theme.primary);
        icon.setColors(theme.primary, theme.secondary);
        head.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView t = new TextView(this);
        t.setText("  " + title);
        t.setTextColor(theme.onSurface);
        t.setTextSize(16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(t, new LinearLayout.LayoutParams(0, dp(42), 1));
        head.addView(chip(null, "ABC", false, back));
        return head;
    }

    private View chip(Icons.Kind kind, String label, boolean active, Runnable action) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER);
        c.setBackground(theme.keyBg(active ? theme.chipActive : theme.chipFill,
                theme.keyPressed, 999, this));
        c.setPadding(dp(12), dp(7), dp(12), dp(7));
        c.setClickable(true);
        c.setFocusable(true);
        c.setContentDescription(label);
        if (kind != null) {
            Icons.IconView icon = new Icons.IconView(this, kind,
                    active ? theme.primary : theme.iconTint);
            icon.setColors(active ? theme.primary : theme.iconTint, theme.secondary);
            c.addView(icon, new LinearLayout.LayoutParams(dp(19), dp(19)));
        }
        if (label != null && !label.isEmpty()) {
            TextView t = new TextView(this);
            t.setText((kind != null ? " " : "") + label);
            t.setTextColor(theme.onSurface);
            t.setTextSize(13.5f);
            c.addView(t);
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(38));
        p.setMargins(dp(3), dp(2), dp(3), dp(2));
        c.setLayoutParams(p);
        pressScale(c);
        c.setOnClickListener(v -> { buzz(v); action.run(); });
        return c;
    }

    private View menuPanel() {
        LinearLayout box = panelShell();
        box.addView(panelHeader(Icons.Kind.GRID, "Menú DevCenterX",
                () -> { layout = Layout.LETTERS; render(); }));
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        boolean sugg = Store.bool(this, "suggestions", true);
        boolean matrix = Theme.isMatrix(this);
        Object[][] items = {
            {Icons.Kind.EMOJI, "Emojis", (Runnable) () -> { layout = Layout.EMOJI; render(); }},
            {Icons.Kind.SETTINGS, "Ajustes", (Runnable) this::openSettings},
            {Icons.Kind.GLOBE, "Cambiar teclado", (Runnable) this::nextKeyboard},
            {Icons.Kind.HIDE, "Ocultar", (Runnable) () -> requestHideSelf(0)},
            {Icons.Kind.SPARKLE, sugg ? "Sugerencias: sí" : "Sugerencias: no", (Runnable) () -> {
                Store.setBool(this, "suggestions", !sugg); render();
            }},
            {Icons.Kind.KEYBOARD, matrix ? "Tema: Matrix" : "Tema: Claro", (Runnable) () -> {
                Store.prefs(this).edit().putString("theme", matrix ? "light" : "matrix").apply();
                setInputView(onCreateInputView());
            }},
        };
        for (Object[] item : items) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setBackground(theme.keyBg(theme.chipFill, theme.keyPressed, 18, this));
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setContentDescription((String) item[1]);
            Icons.IconView icon = new Icons.IconView(this, (Icons.Kind) item[0], theme.iconTint);
            icon.setColors(theme.iconTint, theme.primary);
            cell.addView(icon, new LinearLayout.LayoutParams(dp(30), dp(30)));
            TextView t = label((String) item[1]);
            t.setTextColor(theme.onSurface);
            t.setTextSize(13);
            cell.addView(t);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 0; p.height = dp(104);
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            p.setMargins(dp(4), dp(4), dp(4), dp(4));
            cell.setLayoutParams(p);
            pressScale(cell);
            Runnable action = (Runnable) item[2];
            cell.setOnClickListener(v -> { buzz(v); action.run(); });
            grid.addView(cell);
        }
        box.addView(grid);
        return box;
    }

    private View cursorPanel() {
        LinearLayout box = panelShell();
        box.addView(panelHeader(Icons.Kind.CURSOR, "Editar texto",
                () -> { layout = Layout.LETTERS; render(); }));
        LinearLayout arrows = row();
        arrows.addView(iconKey(Icons.Kind.ARROW_LEFT, 1, theme.chipFill, theme.keyPressed,
                theme.iconTint, "Cursor a la izquierda", () -> moveCursor(-1)));
        arrows.addView(iconKey(Icons.Kind.ARROW_UP, 1, theme.chipFill, theme.keyPressed,
                theme.iconTint, "Cursor arriba", () -> sendKey(android.view.KeyEvent.KEYCODE_DPAD_UP)));
        arrows.addView(iconKey(Icons.Kind.ARROW_DOWN, 1, theme.chipFill, theme.keyPressed,
                theme.iconTint, "Cursor abajo", () -> sendKey(android.view.KeyEvent.KEYCODE_DPAD_DOWN)));
        arrows.addView(iconKey(Icons.Kind.ARROW_RIGHT, 1, theme.chipFill, theme.keyPressed,
                theme.iconTint, "Cursor a la derecha", () -> moveCursor(1)));
        box.addView(arrows);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        Object[][] actions = {
            {Icons.Kind.SELECT_ALL, "Seleccionar todo", android.R.id.selectAll},
            {Icons.Kind.CUT, "Cortar", android.R.id.cut},
            {Icons.Kind.COPY, "Copiar", android.R.id.copy},
            {Icons.Kind.PASTE, "Pegar", android.R.id.paste},
        };
        for (Object[] a : actions) {
            View c = chip((Icons.Kind) a[0], (String) a[1], false, () -> {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.performContextMenuAction((Integer) a[2]);
                currentWord.setLength(0);
                renderSuggestions();
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 0; p.height = dp(52);
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            p.setMargins(dp(4), dp(4), dp(4), dp(4));
            c.setLayoutParams(p);
            grid.addView(c);
        }
        box.addView(grid);
        LinearLayout bottom = row();
        bottom.addView(deleteKey(1));
        box.addView(bottom);
        return box;
    }

    private void sendKey(int code) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.sendKeyEvent(
                new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code));
        currentWord.setLength(0);
    }

    private void openSettings() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    // ---------------- Emojis ----------------
    private View emojiPanel() {
        LinearLayout shell = panelShell();
        shell.addView(panelHeader(Icons.Kind.EMOJI, "Emojis",
                () -> { layout = Layout.LETTERS; render(); }));
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        for (String[] cat : EMOJI_CATS) {
            TextView title = label(cat[0]);
            title.setGravity(Gravity.START);
            title.setPadding(dp(6), dp(8), 0, dp(2));
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(theme.onSurface);
            box.addView(title);
            String items = cat[1];
            if (items.isEmpty()) {
                List<String> recent = Store.recentEmojis(this);
                items = recent.isEmpty() ? "😀 ❤️ 🔥 👍 🎉" : String.join(" ", recent);
            }
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(8);
            for (String e : items.split(" ")) {
                if (e.isEmpty()) continue;
                Button b = key(e, 1, theme.chipFill, theme.keyPressed, theme.onSurface, 22, 14);
                GridLayout.LayoutParams p = new GridLayout.LayoutParams();
                p.width = 0; p.height = dp(50);
                p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                p.setMargins(dp(2), dp(2), dp(2), dp(2));
                b.setLayoutParams(p);
                b.setOnClickListener(v -> {
                    buzz(v);
                    Store.addRecentEmoji(this, e);
                    if (translateMode) {
                        translateBuffer.append(e);
                        updateTranslatePanel();
                    } else {
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(e, 1);
                    }
                });
                grid.addView(b);
            }
            box.addView(grid);
        }
        scroll.addView(box);
        shell.addView(scroll, lp(-1, 0));
        ((LinearLayout.LayoutParams) scroll.getLayoutParams()).weight = 1;
        LinearLayout bottom = row();
        Button back = key("ABC", 1.2f, theme.keySpecial, theme.keySpecialPressed,
                theme.onSurface, 14, 14);
        back.setOnClickListener(v -> { layout = Layout.LETTERS; render(); });
        bottom.addView(back);
        Button space = key("Espacio", 3.4f, theme.keyFill, theme.keyPressed,
                theme.onSurfaceVariant, 14, 14);
        space.setOnClickListener(v -> onSpace());
        bottom.addView(space);
        bottom.addView(deleteKey(1.2f));
        shell.addView(bottom);
        return shell;
    }

    // ---------------- Portapapeles ----------------
    private View clipboardPanel() {
        LinearLayout shell = panelShell();
        LinearLayout head = row();
        head.setGravity(Gravity.CENTER_VERTICAL);
        Icons.IconView icon = new Icons.IconView(this, Icons.Kind.CLIPBOARD, theme.primary);
        icon.setColors(theme.primary, theme.secondary);
        head.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView title = new TextView(this);
        title.setText("  Portapapeles local");
        title.setTextColor(theme.onSurface);
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1));
        head.addView(chip(Icons.Kind.TRASH, "Limpiar", false, () -> {
            List<Store.Clip> keep = new ArrayList<>();
            for (Store.Clip c : Store.clips(this)) if (c.pinned) keep.add(c);
            Store.saveClips(this, keep);
            render();
        }));
        head.addView(chip(null, "ABC", false, () -> { layout = Layout.LETTERS; render(); }));
        shell.addView(head);

        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        if (!Store.bool(this, "clipboard_on", true)) {
            box.addView(label("Historial desactivado en Ajustes. Lo copiado no se guarda."));
        }
        List<Store.Clip> clips = Store.clips(this);
        if (clips.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(36), 0, dp(36));
            Icons.IconView big = new Icons.IconView(this, Icons.Kind.CLIPBOARD, theme.iconMuted);
            empty.addView(big, new LinearLayout.LayoutParams(dp(52), dp(52)));
            empty.addView(label("Nada copiado todavía.\nCopia algo y aparecerá aquí."));
            box.addView(empty);
        }
        for (Store.Clip clip : clips) {
            LinearLayout item = row();
            item.setBackground(theme.rounded(theme.chipFill, 16, this));
            item.setPadding(dp(12), dp(8), dp(6), dp(8));
            LinearLayout.LayoutParams ip = lp(-1, -2);
            ip.setMargins(0, dp(3), 0, dp(3));
            item.setLayoutParams(ip);
            TextView text = new TextView(this);
            text.setText(clip.text);
            text.setTextColor(theme.onSurface);
            text.setTextSize(14.5f);
            text.setMaxLines(2);
            text.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.setContentDescription("Pegar: " + clip.text);
            text.setOnClickListener(v -> {
                buzz(v);
                if (translateMode) {
                    translateBuffer.append(clip.text);
                    updateTranslatePanel();
                } else {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(clip.text, 1);
                }
                layout = Layout.LETTERS;
                render();
            });
            item.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
            item.addView(chip(Icons.Kind.PIN, clip.pinned ? "Fijado" : "Fijar", clip.pinned, () -> {
                List<Store.Clip> next = new ArrayList<>();
                for (Store.Clip c : Store.clips(this))
                    next.add(c.text.equals(clip.text)
                            ? new Store.Clip(c.text, !c.pinned, c.time) : c);
                Store.saveClips(this, next);
                render();
            }));
            item.addView(chip(Icons.Kind.TRASH, "", false, () -> {
                List<Store.Clip> list = Store.clips(this);
                list.removeIf(c -> c.text.equals(clip.text));
                Store.saveClips(this, list);
                render();
            }));
            box.addView(item);
        }
        scroll.addView(box);
        shell.addView(scroll, lp(-1, 0));
        ((LinearLayout.LayoutParams) scroll.getLayoutParams()).weight = 1;
        return shell;
    }

    // ---------------- Traductor ----------------
    private View translatePanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.rounded(theme.panelFill, 20, this));
        box.setPadding(dp(12), dp(8), dp(12), dp(10));
        LinearLayout.LayoutParams bp = lp(-1, -2);
        bp.setMargins(dp(2), dp(2), dp(2), dp(6));
        box.setLayoutParams(bp);

        LinearLayout head = row();
        head.setGravity(Gravity.CENTER_VERTICAL);
        Icons.IconView icon = new Icons.IconView(this, Icons.Kind.TRANSLATE, theme.primary);
        icon.setColors(theme.primary, theme.secondary);
        head.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        String pair = Store.prefs(this).getString("translate_pair", "es-en");
        String[][] pairs = {{"es-en", "ES→EN"}, {"en-es", "EN→ES"}, {"es-pt", "ES→PT"}, {"es-fr", "ES→FR"}};
        for (String[] p : pairs) {
            head.addView(chip(null, p[1], p[0].equals(pair), () -> {
                Store.prefs(this).edit().putString("translate_pair", p[0]).apply();
                render();
            }));
        }
        box.addView(head);

        translateIn = new TextView(this);
        translateIn.setTextSize(16);
        translateIn.setTextColor(theme.onSurfaceVariant);
        translateIn.setHint("Escribe aquí…");
        translateIn.setHintTextColor(theme.onSurfaceVariant);
        translateIn.setPadding(dp(2), dp(6), dp(2), 0);
        box.addView(translateIn);

        translateOut = new TextView(this);
        translateOut.setTextSize(18);
        translateOut.setTypeface(Typeface.DEFAULT_BOLD);
        translateOut.setTextColor(theme.onSurface);
        translateOut.setHint("Traducción local, sin internet");
        translateOut.setHintTextColor(theme.onSurfaceVariant);
        translateOut.setPadding(dp(2), dp(2), dp(2), dp(4));
        box.addView(translateOut);

        LinearLayout actions = row();
        actions.addView(chip(Icons.Kind.ENTER, "Insertar traducción", true, this::insertTranslation));
        actions.addView(chip(Icons.Kind.TRASH, "Borrar", false, () -> {
            translateBuffer.setLength(0);
            currentWord.setLength(0);
            updateTranslatePanel();
            renderSuggestions();
        }));
        box.addView(actions);
        updateTranslatePanel();
        return box;
    }

    private void updateTranslatePanel() {
        if (translateIn == null || translateOut == null) return;
        translateIn.setText(translateBuffer.toString());
        String pair = Store.prefs(this).getString("translate_pair", "es-en");
        translateOut.setText(Brain.translate(translateBuffer.toString(), pair));
    }

    private void replaceTranslateWord(String word) {
        int len = currentWord.length();
        if (len > 0 && translateBuffer.length() >= len)
            translateBuffer.delete(translateBuffer.length() - len, translateBuffer.length());
        translateBuffer.append(word).append(' ');
        currentWord.setLength(0);
        previousWord = word;
        updateTranslatePanel();
        renderSuggestions();
    }

    private void insertTranslation() {
        String pair = Store.prefs(this).getString("translate_pair", "es-en");
        String out = Brain.translate(translateBuffer.toString(), pair);
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && !out.isEmpty()) ic.commitText(out + " ", 1);
        translateBuffer.setLength(0);
        currentWord.setLength(0);
        translateMode = false;
        render();
    }

    // ---------------- Voz ----------------
    private void toggleVoice() {
        if (passwordField) { toast("Voz desactivada en contraseñas"); return; }
        if (listening) { stopVoice(); render(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            toast("Abre Ajustes del teclado y permite el micrófono");
            openSettings();
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("Este teléfono no tiene reconocimiento de voz");
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle p) { }
                @Override public void onBeginningOfSpeech() { }
                @Override public void onRmsChanged(float v) { }
                @Override public void onBufferReceived(byte[] b) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onError(int error) {
                    listening = false;
                    if (error != SpeechRecognizer.ERROR_NO_MATCH
                            && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                        toast("No se pudo escuchar. Inténtalo otra vez");
                    render();
                }
                @Override public void onResults(Bundle results) {
                    listening = false;
                    ArrayList<String> texts = results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (texts != null && !texts.isEmpty()) {
                        String spoken = texts.get(0).trim();
                        if (translateMode) {
                            if (translateBuffer.length() > 0) translateBuffer.append(' ');
                            translateBuffer.append(spoken);
                            updateTranslatePanel();
                        } else {
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) ic.commitText(spoken + " ", 1);
                        }
                    }
                    render();
                }
                @Override public void onPartialResults(Bundle p) { }
                @Override public void onEvent(int t, Bundle p) { }
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try {
            recognizer.startListening(intent);
            listening = true;
        } catch (Exception e) {
            listening = false;
            toast("No se pudo iniciar la voz");
        }
        render();
    }

    private void stopVoice() {
        if (recognizer != null && listening) {
            try { recognizer.stopListening(); } catch (Exception ignored) { }
        }
        listening = false;
    }

    // ---------------- Utilidades ----------------
    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private void buzz(View v) {
        if (!Store.bool(this, "vibration", true)) return;
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator())
                vib.vibrate(VibrationEffect.createOneShot(8, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception ignored) { }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    void nextKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showInputMethodPicker();
    }
}
