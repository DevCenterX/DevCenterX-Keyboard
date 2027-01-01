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
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Teclado DevCenterX: Material You de empresa, todo local, sin internet. */
public class KeyboardService extends InputMethodService {
    private enum Layout { LETTERS, SYMBOLS, EMOJI, CLIPBOARD }
    private Layout layout = Layout.LETTERS;
    private Theme theme;
    private LinearLayout root, keysBox, panelBox, suggestRow;
    private TextView translateIn, translateOut;
    private boolean shift, capsLock, translateMode, passwordField;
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
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.surface);
        root.setPadding(dp(6), dp(6), dp(6), dp(8));
        root.addView(toolbar());
        suggestRow = new LinearLayout(this);
        suggestRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(suggestRow, lp(-1, dp(44)));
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
        translateMode = false;
        layout = isNumeric(info) ? Layout.SYMBOLS : Layout.LETTERS;
        shift = Store.bool(this, "autocap", true) && !passwordField;
        capsLock = false;
        if (root != null) { theme = Theme.of(this); root.setBackgroundColor(theme.surface); rebuildAll(); }
    }

    @Override public void onFinishInputView(boolean finishingInput) {
        stopVoice();
        super.onFinishInputView(finishingInput);
    }

    @Override public void onDestroy() {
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

    private void rebuildAll() {
        root.removeAllViews();
        root.addView(toolbar());
        suggestRow = new LinearLayout(this);
        root.addView(suggestRow, lp(-1, dp(44)));
        panelBox = new LinearLayout(this);
        panelBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(panelBox);
        keysBox = new LinearLayout(this);
        keysBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(keysBox);
        render();
    }

    // ---------------- Barra superior ----------------
    private View toolbar() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(4));

        TextView brand = new TextView(this);
        brand.setText("DevCenterX");
        brand.setTextColor(theme.primary);
        brand.setTextSize(13);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setPadding(dp(8), 0, dp(8), 0);
        row.addView(brand);

        row.addView(chip("▣ Copias", layout == Layout.CLIPBOARD, () -> {
            layout = layout == Layout.CLIPBOARD ? Layout.LETTERS : Layout.CLIPBOARD; render();
        }));
        row.addView(chip("⇄ Traducir", translateMode, () -> {
            if (passwordField) { toast("Traductor desactivado en contraseñas"); return; }
            translateMode = !translateMode;
            if (translateMode) { layout = Layout.LETTERS; translateBuffer.setLength(0); }
            render();
        }));
        row.addView(chip(listening ? "● Escuchando" : "◉ Voz", listening, this::toggleVoice));
        row.addView(chip("☺ Emojis", layout == Layout.EMOJI, () -> {
            layout = layout == Layout.EMOJI ? Layout.LETTERS : Layout.EMOJI; render();
        }));
        row.addView(chip("⚙", false, () -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }));
        row.addView(chip("⌄", false, () -> requestHideSelf(0)));
        scroll.addView(row);
        return scroll;
    }

    private Button chip(String label, boolean active, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(active ? theme.onPrimaryContainer : theme.onSurfaceVariant);
        b.setBackground(theme.keyBg(active ? theme.primaryContainer : theme.surfaceContainer,
                theme.surfaceHighest, 999, this));
        b.setPadding(dp(12), dp(6), dp(12), dp(6));
        b.setMinHeight(dp(36));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(38));
        p.setMargins(dp(3), 0, dp(3), 0);
        b.setLayoutParams(p);
        b.setOnClickListener(v -> { buzz(v); action.run(); });
        return b;
    }

    // ---------------- Render ----------------
    private void render() {
        if (root == null) return;
        // Barra se reconstruye para reflejar estado activo.
        root.removeViewAt(0);
        root.addView(toolbar(), 0);
        renderSuggestions();
        panelBox.removeAllViews();
        if (translateMode) panelBox.addView(translatePanel());
        keysBox.removeAllViews();
        switch (layout) {
            case EMOJI: keysBox.addView(emojiPanel()); break;
            case CLIPBOARD: keysBox.addView(clipboardPanel()); break;
            case SYMBOLS: buildSymbols(); break;
            default: buildLetters();
        }
    }

    private void renderSuggestions() {
        suggestRow.removeAllViews();
        if (passwordField) {
            TextView t = label("⬢ Campo seguro: sin sugerencias ni aprendizaje");
            suggestRow.addView(t, lp(-1, -1));
            return;
        }
        if (!Store.bool(this, "suggestions", true)) {
            suggestRow.addView(label("Sugerencias locales desactivadas"), lp(-1, -1));
            return;
        }
        List<String> s = Brain.suggest(currentWord.toString(), Store.learned(this), previousWord);
        if (s.isEmpty()) s = new ArrayList<>(List.of("DevCenterX"));
        for (String word : s) {
            Button b = new Button(this);
            b.setText(word);
            b.setAllCaps(false);
            b.setTextSize(15);
            b.setTextColor(theme.onSurface);
            b.setBackground(theme.keyBg(theme.surfaceLow, theme.secondaryContainer, 999, this));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(40), 1);
            p.setMargins(dp(3), dp(2), dp(3), dp(2));
            b.setLayoutParams(p);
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
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (translateMode) {
            replaceTranslateWord(word);
            return;
        }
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

    private Button key(String label, float weight, int fill, int textColor, float textSize) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(textSize);
        b.setTextColor(textColor);
        b.setTypeface(Typeface.DEFAULT);
        b.setBackground(theme.keyBg(fill, theme.secondaryContainer, 12, this));
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(0);
        b.setMinHeight(dp(52));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(54), weight);
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        b.setLayoutParams(p);
        return b;
    }

    private Button letterKey(String letter) {
        String shown = (shift || capsLock) ? letter.toUpperCase(Locale.ROOT) : letter;
        Button b = key(shown, 1, theme.surfaceLow, theme.onSurface, 19);
        b.setOnClickListener(v -> { buzz(v); typeText(shown); });
        String accents = accentsFor(letter);
        if (accents != null) b.setOnLongClickListener(v -> { showAccents(v, accents); return true; });
        return b;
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
        box.setBackground(theme.rounded(theme.surfaceHigh, 16, this));
        box.setPadding(dp(6), dp(6), dp(6), dp(6));
        PopupWindow pop = new PopupWindow(box, -2, -2, true);
        pop.setElevation(dp(8));
        for (char ch : variants.toCharArray()) {
            String s = String.valueOf((shift || capsLock) ? Character.toUpperCase(ch) : ch);
            Button b = key(s, 1, theme.surfaceLow, theme.onSurface, 19);
            b.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(52)));
            b.setOnClickListener(v -> { typeText(s); pop.dismiss(); });
            box.addView(b);
        }
        pop.showAsDropDown(anchor, 0, -dp(120));
    }

    private void buildLetters() {
        if (Store.bool(this, "number_row", true)) {
            LinearLayout r = row();
            for (char d : "1234567890".toCharArray()) {
                String s = String.valueOf(d);
                Button b = key(s, 1, theme.surfaceContainer, theme.onSurfaceVariant, 15);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1));
                ((LinearLayout.LayoutParams) b.getLayoutParams()).setMargins(dp(2), dp(2), dp(2), dp(2));
                b.setOnClickListener(v -> { buzz(v); typeText(s); });
                r.addView(b);
            }
            keysBox.addView(r);
        }
        addLetterRow("qwertyuiop");
        addLetterRow("asdfghjklñ");
        LinearLayout r3 = row();
        Button shiftBtn = key(capsLock ? "⇪" : "⇧", 1.4f,
                (shift || capsLock) ? theme.primaryContainer : theme.surfaceContainer,
                (shift || capsLock) ? theme.onPrimaryContainer : theme.onSurface, 19);
        shiftBtn.setOnClickListener(v -> {
            buzz(v);
            long now = System.currentTimeMillis();
            if (now - lastShiftTap < 350) { capsLock = !capsLock; shift = capsLock; }
            else if (capsLock) { capsLock = false; shift = false; }
            else shift = !shift;
            lastShiftTap = now;
            render();
        });
        r3.addView(shiftBtn);
        for (char ch : "zxcvbnm".toCharArray()) r3.addView(letterKey(String.valueOf(ch)));
        r3.addView(deleteKey(1.4f));
        keysBox.addView(r3);
        keysBox.addView(bottomRow("?123"));
    }

    private void addLetterRow(String letters) {
        LinearLayout r = row();
        for (char ch : letters.toCharArray()) r.addView(letterKey(String.valueOf(ch)));
        keysBox.addView(r);
    }

    private void buildSymbols() {
        String[] rows = {"1234567890", "@#€%&-+()", "*\":;!?/\\"};
        for (String rowText : rows) {
            LinearLayout r = row();
            for (char ch : rowText.toCharArray()) {
                String s = String.valueOf(ch);
                Button b = key(s, 1, theme.surfaceLow, theme.onSurface, 18);
                b.setOnClickListener(v -> { buzz(v); typeText(s); });
                r.addView(b);
            }
            if (rowText.startsWith("*")) r.addView(deleteKey(1.2f));
            keysBox.addView(r);
        }
        keysBox.addView(bottomRow("ABC"));
    }

    private LinearLayout bottomRow(String modeLabel) {
        LinearLayout r = row();
        Button mode = key(modeLabel, 1.5f, theme.surfaceContainer, theme.onSurface, 14);
        mode.setOnClickListener(v -> {
            buzz(v);
            layout = layout == Layout.LETTERS ? Layout.SYMBOLS : Layout.LETTERS;
            render();
        });
        r.addView(mode);
        Button comma = key(",", 1, theme.surfaceContainer, theme.onSurface, 18);
        comma.setOnClickListener(v -> { buzz(v); typeText(","); });
        comma.setOnLongClickListener(v -> { showAccents(v, ".,;:!?¿¡-—_()\"'"); return true; });
        r.addView(comma);

        Button space = key("Español · DevCenterX", 4.2f, theme.surfaceLow, theme.onSurfaceVariant, 12);
        space.setBackground(theme.keyBg(theme.surfaceLow, theme.secondaryContainer, 999, this));
        final float[] downX = {0};
        final boolean[] swiped = {false};
        space.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { downX[0] = e.getX(); swiped[0] = false; }
            if (e.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = e.getX() - downX[0];
                if (Math.abs(dx) > dp(28)) {
                    swiped[0] = true;
                    moveCursor(dx > 0 ? 1 : -1);
                    downX[0] = e.getX();
                    buzz(v);
                }
            }
            return false;
        });
        space.setOnClickListener(v -> { if (!swiped[0]) { buzz(v); onSpace(); } });
        r.addView(space);

        Button dot = key(".", 1, theme.surfaceContainer, theme.onSurface, 18);
        dot.setOnClickListener(v -> { buzz(v); typeText("."); });
        r.addView(dot);

        Button enter = key("↵", 1.5f, theme.primary, theme.onPrimary, 20);
        enter.setBackground(theme.keyBg(theme.primary, theme.primaryContainer, 999, this));
        enter.setOnClickListener(v -> { buzz(v); onEnter(); });
        r.addView(enter);
        return r;
    }

    private Button deleteKey(float weight) {
        Button b = key("⌫", weight, theme.surfaceContainer, theme.onSurface, 19);
        b.setOnClickListener(v -> { buzz(v); onDelete(); });
        b.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                deleteRepeat = new Runnable() {
                    @Override public void run() {
                        onDelete();
                        handler.postDelayed(this, 55);
                    }
                };
                handler.postDelayed(deleteRepeat, 420);
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                if (deleteRepeat != null) handler.removeCallbacks(deleteRepeat);
            }
            return false;
        });
        return b;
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
        if (translateMode) {
            translateBuffer.append(s);
            currentWord.append(s.toLowerCase(Locale.ROOT));
            updateTranslatePanel();
            renderSuggestions();
            if (shift && !capsLock) { shift = false; render(); }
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
        // Doble espacio = punto.
        if (now - lastSpaceTap < 320 && Store.bool(this, "double_space", true)) {
            ic.deleteSurroundingText(1, 0);
            ic.commitText(". ", 1);
            if (Store.bool(this, "autocap", true)) shift = true;
            lastSpaceTap = 0;
            render();
            return;
        }
        lastSpaceTap = now;
        // Autocorrección segura (solo mapa conocido).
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

    // ---------------- Emojis ----------------
    private View emojiPanel() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        for (String[] cat : EMOJI_CATS) {
            TextView title = label(cat[0]);
            title.setGravity(Gravity.START);
            title.setPadding(dp(8), dp(8), 0, dp(2));
            title.setTypeface(Typeface.DEFAULT_BOLD);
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
                Button b = key(e, 1, theme.surfaceLow, theme.onSurface, 22);
                GridLayout.LayoutParams p = new GridLayout.LayoutParams();
                p.width = 0; p.height = dp(52);
                p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                p.setMargins(dp(2), dp(2), dp(2), dp(2));
                b.setLayoutParams(p);
                b.setOnClickListener(v -> {
                    buzz(v);
                    Store.addRecentEmoji(this, e);
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(e, 1);
                });
                grid.addView(b);
            }
            box.addView(grid);
        }
        LinearLayout bottom = row();
        Button back = key("ABC", 1.5f, theme.surfaceContainer, theme.onSurface, 14);
        back.setOnClickListener(v -> { layout = Layout.LETTERS; render(); });
        bottom.addView(back);
        Button space = key("Espacio", 4, theme.surfaceLow, theme.onSurfaceVariant, 13);
        space.setOnClickListener(v -> onSpace());
        bottom.addView(space);
        bottom.addView(deleteKey(1.5f));
        box.addView(bottom);
        scroll.addView(box);
        scroll.setLayoutParams(lp(-1, dp(300)));
        return scroll;
    }

    // ---------------- Portapapeles ----------------
    private View clipboardPanel() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(4), dp(4), dp(4), dp(4));

        LinearLayout head = row();
        TextView title = label("Portapapeles local · toca para pegar");
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        head.addView(title, new LinearLayout.LayoutParams(0, dp(40), 1));
        Button clear = chip("Borrar todo", false, () -> {
            List<Store.Clip> keep = new ArrayList<>();
            for (Store.Clip c : Store.clips(this)) if (c.pinned) keep.add(c);
            Store.saveClips(this, keep);
            render();
        });
        head.addView(clear);
        Button back = chip("ABC", false, () -> { layout = Layout.LETTERS; render(); });
        head.addView(back);
        box.addView(head);

        if (!Store.bool(this, "clipboard_on", true)) {
            box.addView(label("Historial desactivado en Ajustes. Lo copiado no se guarda."));
        }
        List<Store.Clip> clips = Store.clips(this);
        if (clips.isEmpty()) box.addView(label("Nada copiado todavía. Copia algo y aparecerá aquí."));
        for (Store.Clip clip : clips) {
            LinearLayout item = row();
            item.setBackground(theme.rounded(theme.surfaceLow, 16, this));
            item.setPadding(dp(10), dp(6), dp(6), dp(6));
            LinearLayout.LayoutParams ip = lp(-1, -2);
            ip.setMargins(0, dp(3), 0, dp(3));
            item.setLayoutParams(ip);
            TextView text = new TextView(this);
            text.setText((clip.pinned ? "★ " : "") + clip.text);
            text.setTextColor(theme.onSurface);
            text.setTextSize(14);
            text.setMaxLines(2);
            text.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.setOnClickListener(v -> {
                buzz(v);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(clip.text, 1);
                layout = Layout.LETTERS;
                render();
            });
            item.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
            Button pin = chip(clip.pinned ? "Fijado" : "Fijar", clip.pinned, () -> {
                List<Store.Clip> list = Store.clips(this);
                List<Store.Clip> next = new ArrayList<>();
                for (Store.Clip c : list)
                    next.add(c.text.equals(clip.text)
                            ? new Store.Clip(c.text, !c.pinned, c.time) : c);
                Store.saveClips(this, next);
                render();
            });
            item.addView(pin);
            Button del = chip("✕", false, () -> {
                List<Store.Clip> list = Store.clips(this);
                list.removeIf(c -> c.text.equals(clip.text));
                Store.saveClips(this, list);
                render();
            });
            item.addView(del);
            box.addView(item);
        }
        scroll.addView(box);
        scroll.setLayoutParams(lp(-1, dp(300)));
        return scroll;
    }

    // ---------------- Traductor ----------------
    private View translatePanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.rounded(theme.secondaryContainer, 20, this));
        box.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams bp = lp(-1, -2);
        bp.setMargins(dp(2), dp(2), dp(2), dp(6));
        box.setLayoutParams(bp);

        LinearLayout head = row();
        String pair = Store.prefs(this).getString("translate_pair", "es-en");
        String[][] pairs = {{"es-en", "ES→EN"}, {"en-es", "EN→ES"}, {"es-pt", "ES→PT"}, {"es-fr", "ES→FR"}};
        for (String[] p : pairs) {
            head.addView(chip(p[1], p[0].equals(pair), () -> {
                Store.prefs(this).edit().putString("translate_pair", p[0]).apply();
                render();
            }));
        }
        TextView note = label("Local, sin internet");
        head.addView(note, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(head);

        translateIn = new TextView(this);
        translateIn.setTextSize(16);
        translateIn.setTextColor(theme.onSecondaryContainer);
        translateIn.setHint("Escribe aquí…");
        translateIn.setHintTextColor(theme.onSurfaceVariant);
        box.addView(translateIn);

        translateOut = new TextView(this);
        translateOut.setTextSize(17);
        translateOut.setTypeface(Typeface.DEFAULT_BOLD);
        translateOut.setTextColor(theme.onSecondaryContainer);
        box.addView(translateOut);

        LinearLayout actions = row();
        Button insert = chip("Insertar traducción ↵", true, this::insertTranslation);
        actions.addView(insert);
        Button clear = chip("Borrar", false, () -> {
            translateBuffer.setLength(0);
            currentWord.setLength(0);
            updateTranslatePanel();
            renderSuggestions();
        });
        actions.addView(clear);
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
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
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

    /** Cambiar a otro teclado (globo) si el sistema lo permite. */
    void nextKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showInputMethodPicker();
    }
}
