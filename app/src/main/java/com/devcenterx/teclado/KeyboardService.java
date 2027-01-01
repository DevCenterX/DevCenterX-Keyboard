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
import android.widget.HorizontalScrollView;
import android.media.AudioManager;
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
    private enum Field { NORMAL, URL, EMAIL, NUMERIC, PHONE }
    private Layout layout = Layout.LETTERS;
    private Field field = Field.NORMAL;
    private Theme theme;
    private MatrixLayout root;
    private LinearLayout headerBox, toolbarBox, keysBox, panelBox;
    // Paneles estilo captura: estado sin mover la altura total.
    private boolean clipEditMode;
    private String clipActionText;
    private int langPicker; // 0 cerrado, 1 origen, 2 destino
    private String translateNotice = "";
    private TextView translateInputView, translateResultView;
    private FrameLayout contentBox;
    private int emojiCat = 1;
    private boolean emojiSearch;
    // Glide / borrado deslizando
    private final java.util.Map<View, String> letterViews = new java.util.HashMap<>();
    private View deleteView;
    private float touchDownX, touchDownY, lastDeleteX;
    private String glideStartLetter;
    private final StringBuilder glidePath = new StringBuilder();
    private boolean gliding, deleteSwiping, touchOnDelete;
    private boolean shift, capsLock, translateMode, passwordField, wordCapitalized, deleteRepeated;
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
        {"Símbolos", "✅ ❌ ⚠️ ℹ️ ➕ ➖ ✖️ ➗ 💲 💰 📈 📉 🔒 🔓 🔑 📌 📎 ✂️ ❗ ❓ 💬 🔔 ⏰ 📅"},
        {"Kaomoji", "(^_^) (o_o) (-_-) (T_T) (¬_¬) (ʘ‿ʘ) ¯\\_(ツ)_/¯ (•_•) (⌐■_■) (づ｡◕‿‿◕｡)づ (╯°□°)╯ (ง'̀-'́)ง (☞ﾟヮﾟ)☞ ♥‿♥ (◕‿◕) (≧▽≦) (¬‿¬) (•‿•) (╥﹏╥) (◔_◔)"}
    };
    private static final java.util.Map<String, String> EMOJI_NAMES = new java.util.HashMap<>();
    static {
        String[][] n = {{"risa","😂 🤣 😀 😁 😜"},{"amor","❤️ 😍 😘 ♥‿♥"},{"fuego","🔥"},{"fiesta","🎉 🥳 🎂"},
            {"ok","👍 👌 ✅"},{"mal","👎 ❌ 😡"},{"dinero","💰 💲 📈"},{"juego","🎮 ⚽ 🏀"},
            {"musica","🎵 🎧"},{"comida","🍕 🍔 🌮 ☕ 🍎"},{"animal","🐶 🐱"},{"viaje","✈️ 🚗 🏠"},
            {"trabajo","💻 📱 ⌨️ 📌 📎"},{"idea","💡 ⭐ ✨ 🚀"},{"triste","😢 😭 (T_T)"},{"feliz","😊 🤩 (≧▽≦)"}};
        for (String[] e : n) EMOJI_NAMES.put(e[0], e[1]);
    }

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
        root.setWeightSum(681f);
        String h = Store.prefs(this).getString("kb_height", "normal");
        root.heightFactor = "small".equals(h) ? 0.92f : "large".equals(h) ? 1.08f : 1f;
        String one = Store.prefs(this).getString("one_hand", "off");
        float density = getResources().getDisplayMetrics().density;
        int side = Math.round(getResources().getDisplayMetrics().widthPixels * 0.15f);
        root.setPadding("right".equals(one) ? side : 0, 0, "left".equals(one) ? side : 0, 0);
        root.touchHook = this::handleRootTouch;
        // Cabecera traductor (idiomas + campo): peso 0 en reposo; al abrir
        // crece dentro del mismo rectángulo y las filas se comprimen.
        headerBox = new LinearLayout(this);
        headerBox.setOrientation(LinearLayout.VERTICAL);
        headerBox.setVisibility(View.GONE);
        root.addView(headerBox, new LinearLayout.LayoutParams(-1, 0, 0f));
        toolbarBox = new LinearLayout(this);
        toolbarBox.setOrientation(LinearLayout.HORIZONTAL);
        toolbarBox.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(toolbarBox, new LinearLayout.LayoutParams(-1, 0, 132f));
        contentBox = new FrameLayout(this);
        root.addView(contentBox, new LinearLayout.LayoutParams(-1, 0, 549f));
        keysBox = new LinearLayout(this);
        keysBox.setOrientation(LinearLayout.VERTICAL);
        contentBox.addView(keysBox, new FrameLayout.LayoutParams(-1, -1));
        panelBox = new LinearLayout(this);
        panelBox.setOrientation(LinearLayout.VERTICAL);
        contentBox.addView(panelBox, new FrameLayout.LayoutParams(-1, -1));
        render();
        return root;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        passwordField = isPassword(info);
        field = fieldOf(info);
        currentWord.setLength(0);
        previousWord = "";
        translateMode = false;
        clipEditMode = false;
        clipActionText = null;
        langPicker = 0;
        translateNotice = "";
        translateBuffer.setLength(0);
        emojiSearch = false;
        symbolPage = 0;
        layout = (field == Field.NUMERIC || field == Field.PHONE) ? Layout.SYMBOLS : Layout.LETTERS;
        capsLock = false;
        shift = false;
        if (Store.bool(this, "autocap", true) && !passwordField && field == Field.NORMAL) {
            InputConnection ic = getCurrentInputConnection();
            CharSequence before = ic == null ? null : ic.getTextBeforeCursor(2, 0);
            String b = before == null ? "" : before.toString();
            shift = b.isEmpty() || b.endsWith(". ") || b.endsWith("? ") || b.endsWith("! ")
                    || b.endsWith("\n");
        }
        if (root != null) {
            Theme fresh = Theme.of(this);
            String h = Store.prefs(this).getString("kb_height", "normal");
            float f = "small".equals(h) ? 0.92f : "large".equals(h) ? 1.08f : 1f;
            if (fresh.dark != theme.dark || f != root.heightFactor) setInputView(onCreateInputView());
            else render();
        }
    }

    private Field fieldOf(EditorInfo info) {
        if (info == null) return Field.NORMAL;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        int var = info.inputType & InputType.TYPE_MASK_VARIATION;
        if (cls == InputType.TYPE_CLASS_PHONE) return Field.PHONE;
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_DATETIME)
            return Field.NUMERIC;
        if (var == InputType.TYPE_TEXT_VARIATION_URI
                || var == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT) return Field.URL;
        if (var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS) return Field.EMAIL;
        return Field.NORMAL;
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

    // ---------------- Barra superior fija (132/681 del alto) ----------------
    // Reposo: 5 iconos como captura. Escribiendo: cuadrícula + 3 sugerencias
    // con separadores + micrófono, en el MISMO hueco (captura 3). Nada se mueve.
    private void buildToolbar() {
        if (toolbarBox == null) return;
        toolbarBox.removeAllViews();
        // Portapapeles: la barra ES su cabecera captura (atrás/título/
        // interruptor/lápiz) en el mismo hueco de 132. Nada se mueve.
        if (layout == Layout.CLIPBOARD) { buildClipboardHeader(); return; }
        toolbarBox.setPadding(0, 0, 0, 0);
        if (translateMode && (layout == Layout.LETTERS || layout == Layout.SYMBOLS))
            updateTranslateTexts();
        boolean typing = currentWord.length() > 0;
        boolean hasNext = !previousWord.isEmpty() && Brain.NEXT.containsKey(Brain.norm(previousWord));
        boolean showSuggest = !passwordField && !listening && !emojiSearch
                && layout == Layout.LETTERS && Store.bool(this, "suggestions", true)
                && (typing || hasNext);
        // Cuadrícula siempre en su sitio (izquierda, como captura).
        toolbarBox.addView(toolIcon(Icons.Kind.GRID, "Menú del teclado",
                layout == Layout.MENU, Gravity.START | Gravity.CENTER_VERTICAL, () -> {
                    layout = layout == Layout.MENU ? Layout.LETTERS : Layout.MENU; render();
                }));
        if (listening) {
            toolbarBox.addView(toolbarText("Escuchando… toca el micrófono para parar", 3f));
        } else if (emojiSearch && layout == Layout.LETTERS) {
            String q = currentWord.toString();
            LinearLayout results = new LinearLayout(this);
            results.setOrientation(LinearLayout.HORIZONTAL);
            results.setGravity(Gravity.CENTER);
            String found = "";
            for (java.util.Map.Entry<String, String> e : EMOJI_NAMES.entrySet())
                if (e.getKey().startsWith(Brain.norm(q)) && !q.isEmpty()) found += e.getValue() + " ";
            if (found.trim().isEmpty()) {
                results.addView(toolbarText(q.isEmpty() ? "Busca emoji: risa, amor, fuego…"
                        : "Sin resultados para «" + q + "»", 1f));
            } else {
                for (String e : found.trim().split("\\s+")) {
                    if (results.getChildCount() >= 6) break;
                    Button b = new Button(this);
                    b.setText(e); b.setAllCaps(false); b.setTextSize(22);
                    b.setBackground(theme.keyBg(theme.chipFill, theme.keyPressed, 14, this));
                    b.setContentDescription("Emoji " + e);
                    LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -1, 1);
                    lp2.setMargins(dp(3), dp(10), dp(3), dp(10));
                    b.setLayoutParams(lp2);
                    b.setOnClickListener(v -> {
                        buzz(v); Store.addRecentEmoji(this, e);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(e, 1);
                    });
                    results.addView(b);
                }
            }
            toolbarBox.addView(results, new LinearLayout.LayoutParams(0, -1, 3f));
        } else if (passwordField && !translateMode) {
            LinearLayout box = new LinearLayout(this);
            box.setGravity(Gravity.CENTER);
            Icons.IconView lock = new Icons.IconView(this, Icons.Kind.LOCK, theme.iconMuted);
            box.addView(lock, new LinearLayout.LayoutParams(dp(20), dp(20)));
            box.addView(toolbarText(" Campo seguro", 0f));
            toolbarBox.addView(box, new LinearLayout.LayoutParams(0, -1, 3f));
        } else if (showSuggest) {
            List<String> s = Brain.suggest(currentWord.toString(), Store.learned(this), previousWord);
            for (int i = 0; i < 3; i++) {
                if (i > 0) {
                    View sep = new View(this);
                    sep.setBackgroundColor(theme.outlineVariant);
                    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(1), dp(34));
                    sp.gravity = Gravity.CENTER_VERTICAL;
                    toolbarBox.addView(sep, sp);
                }
                String word = i < s.size() ? s.get(i) : "";
                Button b = new Button(this);
                b.setText(word);
                b.setAllCaps(false);
                b.setTextSize(18);
                b.setTextColor(theme.onSurface);
                b.setBackground(theme.keyBg(0x00000000, theme.chipActive, 14, this));
                b.setContentDescription(word.isEmpty() ? "" : "Sugerencia: " + word);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
                if (!word.isEmpty()) {
                    b.setOnClickListener(v -> { buzz(v); pickSuggestion(word); });
                    b.setOnLongClickListener(v -> {
                        buzz(v);
                        if (Store.forget(this, word)) toast("«" + word + "» olvidada");
                        else toast("Solo se olvidan palabras aprendidas");
                        buildToolbar();
                        return true;
                    });
                }
                toolbarBox.addView(b);
            }
        } else {
            toolbarBox.addView(toolIcon(Icons.Kind.CLIPBOARD, "Portapapeles",
                    false, Gravity.CENTER, this::openClipboard));
            // Traductor activo: píldora azul como captura.
            toolbarBox.addView(toolIcon(Icons.Kind.TRANSLATE, "Traductor local",
                    translateMode, Gravity.CENTER, () -> {
                        if (translateMode) { cancelTranslator(); return; }
                        openTranslator();
                    }, translateMode));
            toolbarBox.addView(toolIcon(Icons.Kind.CURSOR, "Editar texto y mover cursor",
                    layout == Layout.CURSOR, Gravity.CENTER, () -> {
                        if (translateMode) { toast("En el traductor escribes al final del campo"); return; }
                        layout = layout == Layout.CURSOR ? Layout.LETTERS : Layout.CURSOR; render();
                    }));
        }
        // Micrófono en círculo translúcido a la derecha, fijo como captura.
        FrameLayout micCell = new FrameLayout(this);
        micCell.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(theme.keyBg(listening ? theme.chipActive : theme.keyFill,
                theme.keyPressed, 999, this));
        circle.setContentDescription(listening ? "Escuchando, toca para detener" : "Dictado por voz");
        circle.setClickable(true);
        circle.setFocusable(true);
        Icons.IconView mic = new Icons.IconView(this, Icons.Kind.MIC,
                listening ? theme.primary : theme.iconTint);
        mic.setColors(listening ? theme.primary : theme.iconTint, theme.primary);
        circle.addView(mic, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        int circleSize = dp(40);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(circleSize, circleSize,
                Gravity.CENTER_VERTICAL | Gravity.END);
        cp.setMargins(0, 0, dp(8), 0);
        micCell.addView(circle, cp);
        circle.setOnClickListener(v -> { buzz(v); toggleVoice(); });
        toolbarBox.addView(micCell);
    }

    private TextView toolbarText(String text, float weight) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(theme.onSurface);
        tv.setTextSize(16);
        tv.setGravity(Gravity.CENTER);
        tv.setMaxLines(1);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (weight > 0) tv.setLayoutParams(new LinearLayout.LayoutParams(0, -1, weight));
        return tv;
    }

    private View toolIcon(Icons.Kind kind, String desc, boolean active, int gravity, Runnable action) {
        return toolIcon(kind, desc, active, gravity, action, false);
    }

    private View toolIcon(Icons.Kind kind, String desc, boolean active, int gravity,
                          Runnable action, boolean bluePill) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
        cell.setContentDescription(desc);
        cell.setClickable(true);
        cell.setFocusable(true);
        if (bluePill) {
            // Píldora azul centrada, como el traductor de la captura.
            FrameLayout pill = new FrameLayout(this);
            pill.setBackground(theme.keyBg(theme.enterFill, theme.enterPressed, 999, this));
            FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(dp(64), dp(40), Gravity.CENTER);
            cell.addView(pill, pp);
            Icons.IconView icon = new Icons.IconView(this, kind, 0xffffffff);
            icon.setColors(0xffffffff, 0xffffffff);
            pill.addView(icon, new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
            cell.setOnClickListener(v -> { buzz(v); action.run(); });
            return cell;
        }
        if (active) cell.setBackground(theme.rounded(theme.chipActive, 16, this));
        Icons.IconView icon = new Icons.IconView(this, kind,
                active ? theme.primary : theme.iconTint);
        icon.setColors(active ? theme.primary : theme.iconTint, theme.primary);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(26), dp(26), gravity);
        if ((gravity & Gravity.START) != 0) ip.setMargins(dp(14), 0, 0, 0);
        cell.addView(icon, ip);
        cell.setOnClickListener(v -> { buzz(v); action.run(); });
        return cell;
    }

    /** Sin escala ni animación de layout: solo cambia el color al presionar. */
    private void pressScale(View v) { /* v3: cero desplazamiento */ }

    // ---------------- Render ----------------
    /** Pesos internos del rectángulo fijo (total 681 siempre):
     *  normal 0+132+549 · traductor 176+92+413 (filas comprimidas). */
    private void applyWeights() {
        boolean translator = translateMode
                && (layout == Layout.LETTERS || layout == Layout.SYMBOLS);
        headerBox.setVisibility(translator ? View.VISIBLE : View.GONE);
        ((LinearLayout.LayoutParams) headerBox.getLayoutParams()).weight = translator ? 176f : 0f;
        ((LinearLayout.LayoutParams) toolbarBox.getLayoutParams()).weight = translator ? 92f : 132f;
        ((LinearLayout.LayoutParams) contentBox.getLayoutParams()).weight = translator ? 413f : 549f;
        if (translator) buildTranslateHeader(); else headerBox.removeAllViews();
        root.requestLayout();
    }

    private void render() {
        if (root == null) return;
        applyWeights();
        buildToolbar();
        letterViews.clear();
        deleteView = null;
        keysBox.removeAllViews();
        panelBox.removeAllViews();
        boolean panel = layout == Layout.EMOJI || layout == Layout.CLIPBOARD
                || layout == Layout.MENU || layout == Layout.CURSOR;
        keysBox.setVisibility(panel ? View.INVISIBLE : View.VISIBLE);
        panelBox.setVisibility(panel ? View.VISIBLE : View.GONE);
        if (panel) {
            switch (layout) {
                case EMOJI: panelBox.addView(emojiPanel(), lp(-1, -1)); break;
                case CLIPBOARD: panelBox.addView(clipboardPanel(), lp(-1, -1)); break;
                case MENU: panelBox.addView(menuPanel(), lp(-1, -1)); break;
                default: panelBox.addView(cursorPanel(), lp(-1, -1));
            }
            // Teclas debajo ya construidas para que al volver nada cambie de tamaño.
            buildLetters();
        } else if (layout == Layout.SYMBOLS) {
            if (field == Field.NUMERIC || field == Field.PHONE) buildNumeric();
            else buildSymbols();
        } else {
            buildLetters();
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
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        return r;
    }

    private float unit() {
        float widthDp = getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density;
        return Math.max(0.85f, Math.min(1.15f, widthDp / 412f));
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
        b.setMinHeight(0);
        b.setTextSize(textSize * unit());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(p);
        pressScale(b);
        return b;
    }

    private Button letterKey(String letter) {
        String shown = (shift || capsLock) ? letter.toUpperCase(Locale.ROOT) : letter;
        Button b = key(shown, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 22, 11);
        b.setTag(letter);
        letterViews.put(b, letter);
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
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        f.setLayoutParams(p);
        Icons.IconView icon = new Icons.IconView(this, kind, iconColor);
        icon.setColors(iconColor, theme.primary);
        int iconSize = Math.round(dp(27) * unit());
        f.addView(icon, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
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
                Button b = key(s, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 21, 11);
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
        r3.addView(iconKey(capsLock ? Icons.Kind.CAPS : Icons.Kind.SHIFT, 1.36f,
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
        r3.addView(deleteKey(1.36f));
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
            {"1234567890", "@#€%&-+()/", "*\":;!?¡¿", "~`|•√π÷×§"},
            {"1234567890", "£¥¢^°={}[]", "<>©®™✓_—…", "«»“”‘’•·°"}
        };
        String[] rows = pages[symbolPage];
        for (int i = 0; i < rows.length; i++) {
            LinearLayout r = row();
            for (char ch : rows[i].toCharArray()) {
                String s = String.valueOf(ch);
                Button b = key(s, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 19, 11);
                b.setOnClickListener(v -> { buzz(v); typeText(s); });
                r.addView(b);
            }
            if (i == rows.length - 1) r.addView(deleteKey(1.36f));
            keysBox.addView(r);
        }
        keysBox.addView(bottomRow(true));
    }

    /** Numérico/teléfono: mismo rectángulo y alto de fila que letras. */
    private void buildNumeric() {
        String[][] rows = field == Field.PHONE
                ? new String[][]{{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}}
                : new String[][]{{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {".", "0", "-"}};
        String[] sub = {"", "ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ", "", "+", ""};
        int idx = 0;
        for (String[] rowKeys : rows) {
            LinearLayout r = row();
            for (String s : rowKeys) {
                String label = field == Field.PHONE && idx < sub.length && !sub[idx].isEmpty()
                        ? s + "\n" + sub[idx] : s;
                Button b = key(label, 1, theme.keyFill, theme.keyPressed, theme.onSurface,
                        label.length() > 1 ? 17 : 24, 14);
                b.setContentDescription(s);
                b.setOnClickListener(v -> { buzz(v); typeText(s); });
                if (s.equals("0")) b.setOnLongClickListener(v -> { buzz(v); typeText("+"); return true; });
                r.addView(b);
                idx++;
            }
            keysBox.addView(r);
        }
        keysBox.addView(bottomRow(true));
    }

    /** Fila inferior exacta captura: ?123 · (/ , @) · emoji · Español · . · enter.
     *  URL: "/" y enter →. Texto: "," y enter ⏎. Email: "@". Mismos anchos siempre. */
    private LinearLayout bottomRow(boolean symbols) {
        LinearLayout r = row();
        Button mode = key(symbols ? "ABC" : "?123", 1.35f, theme.keySpecial,
                theme.keySpecialPressed, theme.onSurface, 16, 999);
        mode.setContentDescription(symbols ? "Volver a letras" : "Símbolos y números");
        mode.setOnClickListener(v -> {
            buzz(v);
            if (field == Field.NUMERIC || field == Field.PHONE) {
                field = Field.NORMAL; layout = Layout.LETTERS;
            } else layout = symbols ? Layout.LETTERS : Layout.SYMBOLS;
            render();
        });
        mode.setOnLongClickListener(v -> {
            buzz(v); field = Field.NUMERIC; layout = Layout.SYMBOLS; render(); return true;
        });
        r.addView(mode);

        if (symbols && field != Field.NUMERIC && field != Field.PHONE) {
            Button page = key(symbolPage == 0 ? "=\\<" : "?123", 0.87f, theme.keySpecial,
                    theme.keySpecialPressed, theme.onSurface, 14, 14);
            page.setContentDescription("Más símbolos");
            page.setOnClickListener(v -> { buzz(v); symbolPage = symbolPage == 0 ? 1 : 0; render(); });
            r.addView(page);
        } else {
            String ctx = field == Field.URL ? "/" : field == Field.EMAIL ? "@" : ",";
            Button ctxKey = key(ctx, 0.87f, theme.keySpecial, theme.keySpecialPressed,
                    theme.onSurface, 20, 14);
            ctxKey.setContentDescription(ctx.equals("/") ? "Barra" : ctx.equals("@") ? "Arroba" : "Coma");
            ctxKey.setOnClickListener(v -> { buzz(v); typeText(ctx); });
            ctxKey.setOnLongClickListener(v -> { buzz(v); showAccents(v, ",;:!?¿¡-—_()\"'/\\|@#"); return true; });
            r.addView(ctxKey);
        }

        FrameLayout emojiKey = iconKey(Icons.Kind.EMOJI, 0.87f, theme.keySpecial,
                theme.keySpecialPressed, theme.iconTint, "Emojis y kaomoji",
                () -> { emojiSearch = false; layout = Layout.EMOJI; render(); });
        emojiKey.setOnLongClickListener(v -> {
            buzz(v); emojiCat = EMOJI_CATS.length - 1; layout = Layout.EMOJI; render(); return true;
        });
        r.addView(emojiKey);

        Button space = key("Español", 3.85f, theme.keyFill, theme.keyPressed,
                theme.onSurfaceVariant, 16, 14);
        space.setContentDescription("Espacio. Desliza para mover el cursor, toque largo para cambiar teclado");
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
        space.setOnLongClickListener(v -> { buzz(v); nextKeyboard(); return true; });
        r.addView(space);

        Button dot = key(".", 0.87f, theme.keySpecial, theme.keySpecialPressed,
                theme.onSurface, 20, 14);
        dot.setContentDescription("Punto, toque largo para más signos");
        dot.setOnClickListener(v -> { buzz(v); typeText("."); });
        dot.setOnLongClickListener(v -> { buzz(v); showAccents(v, ".,;:!?¿¡-—_()\"'"); return true; });
        r.addView(dot);

        EditorInfo info = getCurrentInputEditorInfo();
        int action = info == null ? EditorInfo.IME_ACTION_NONE
                : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean arrow = translateMode || field == Field.URL
                || action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_GO
                || action == EditorInfo.IME_ACTION_SEND || action == EditorInfo.IME_ACTION_NEXT
                || action == EditorInfo.IME_ACTION_DONE;
        FrameLayout enter = iconKey(translateMode ? Icons.Kind.CHECK
                        : arrow ? Icons.Kind.ENTER : Icons.Kind.RETURN, 1.36f,
                theme.enterFill, theme.enterPressed, 0xffffffff,
                translateMode ? "Insertar traducción" : "Enter", this::onEnter);
        enter.setBackground(theme.keyBg(theme.enterFill, theme.enterPressed, 999, this));
        r.addView(enter);
        return r;
    }

    private FrameLayout deleteKey(float weight) {
        FrameLayout f = iconKey(Icons.Kind.DELETE, weight, theme.keySpecial,
                theme.keySpecialPressed, theme.iconTint, "Borrar", () -> {
                    if (!deleteRepeated) onDelete();
                    deleteRepeated = false;
                });
        deleteView = f;
        f.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                deleteRepeated = false;
                deleteRepeat = new Runnable() {
                    @Override public void run() {
                        deleteRepeated = true;
                        onDelete();
                        handler.postDelayed(this, 55);
                    }
                };
                handler.postDelayed(deleteRepeat, 420);
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                stopDeleteRepeat();
            }
            return false;
        });
        return f;
    }

    private void stopDeleteRepeat() {
        if (deleteRepeat != null) { handler.removeCallbacks(deleteRepeat); deleteRepeat = null; }
    }

    /** Glide y borrado deslizando sin mover teclas: estela por encima. */
    private boolean handleRootTouch(MotionEvent e) {
        if (root == null) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchDownX = e.getX(); touchDownY = e.getY(); lastDeleteX = e.getX();
                gliding = false; deleteSwiping = false;
                glidePath.setLength(0);
                glideStartLetter = letterAt(e.getX(), e.getY());
                touchOnDelete = (layout == Layout.LETTERS || layout == Layout.SYMBOLS)
                        && deleteView != null && deleteView.isShown()
                        && viewContains(deleteView, e.getX(), e.getY());
                return false;
            case MotionEvent.ACTION_MOVE:
                if (touchOnDelete && !deleteSwiping && touchDownX - e.getX() > dp(36)) {
                    deleteSwiping = true;
                    stopDeleteRepeat();
                    root.dispatchCancel(e);
                    deleteWord();
                    lastDeleteX = e.getX();
                    return true;
                }
                if (deleteSwiping) {
                    if (lastDeleteX - e.getX() > dp(44)) { deleteWord(); lastDeleteX = e.getX(); }
                    return true;
                }
                if (glideStartLetter != null && layout == Layout.LETTERS
                        && Store.bool(this, "glide", true) && !passwordField) {
                    double dist = Math.hypot(e.getX() - touchDownX, e.getY() - touchDownY);
                    if (!gliding && dist > dp(26)) {
                        gliding = true;
                        root.dispatchCancel(e);
                        glidePath.append(glideStartLetter);
                        root.trail.clear();
                        root.trail.add(new android.graphics.PointF(touchDownX, touchDownY));
                    }
                    if (gliding) {
                        root.trail.add(new android.graphics.PointF(e.getX(), e.getY()));
                        String letter = letterAt(e.getX(), e.getY());
                        if (letter != null && (glidePath.length() == 0
                                || glidePath.charAt(glidePath.length() - 1) != letter.charAt(0)))
                            glidePath.append(letter);
                        root.invalidate();
                        return true;
                    }
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (deleteSwiping) { deleteSwiping = false; touchOnDelete = false; return true; }
                if (gliding) {
                    gliding = false;
                    root.trail.clear();
                    root.invalidate();
                    commitGlide();
                    return true;
                }
                touchOnDelete = false;
                glideStartLetter = null;
                return false;
            default:
                return gliding || deleteSwiping;
        }
    }

    private boolean viewContains(View v, float x, float y) {
        int[] loc = new int[2]; int[] rootLoc = new int[2];
        v.getLocationInWindow(loc); root.getLocationInWindow(rootLoc);
        float left = loc[0] - rootLoc[0], top = loc[1] - rootLoc[1];
        return x >= left && x <= left + v.getWidth() && y >= top && y <= top + v.getHeight();
    }

    private String letterAt(float x, float y) {
        String best = null; double bestDist = Double.MAX_VALUE;
        int[] rootLoc = new int[2]; root.getLocationInWindow(rootLoc);
        for (java.util.Map.Entry<View, String> entry : letterViews.entrySet()) {
            View v = entry.getKey();
            if (!v.isShown()) continue;
            int[] loc = new int[2]; v.getLocationInWindow(loc);
            float cx = loc[0] - rootLoc[0] + v.getWidth() / 2f;
            float cy = loc[1] - rootLoc[1] + v.getHeight() / 2f;
            double d = Math.hypot(x - cx, y - cy);
            if (d < bestDist && d < v.getWidth() * 0.72) { bestDist = d; best = entry.getValue(); }
        }
        return best;
    }

    private void commitGlide() {
        String word = Brain.glide(glidePath.toString(), Store.learned(this));
        glidePath.setLength(0);
        if (word == null) { toast("No reconocí el trazo, inténtalo otra vez"); return; }
        if (translateMode) {
            if (translateBuffer.length() > 0
                    && translateBuffer.charAt(translateBuffer.length() - 1) != ' ')
                translateBuffer.append(' ');
            translateBuffer.append(word).append(' ');
            previousWord = word; currentWord.setLength(0);
            buildToolbar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (currentWord.length() > 0) ic.deleteSurroundingText(currentWord.length(), 0);
        String out = (shift || capsLock)
                ? Character.toUpperCase(word.charAt(0)) + word.substring(1) : word;
        ic.commitText(out + " ", 1);
        Store.learn(this, word);
        previousWord = word;
        currentWord.setLength(0);
        if (shift && !capsLock) shift = false;
        render();
    }

    private void deleteWord() {
        buzz(root);
        if (translateMode) {
            String s = translateBuffer.toString();
            int n = Brain.wordDeleteCount(s);
            if (n > 0) translateBuffer.delete(s.length() - n, s.length());
            currentWord.setLength(0);
            buildToolbar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(80, 0);
        int n = Brain.wordDeleteCount(before == null ? "" : before.toString());
        if (n > 0) ic.deleteSurroundingText(n, 0);
        currentWord.setLength(0);
        buildToolbar();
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
            translateNotice = "";
            translateBuffer.append(s);
            if (s.length() == 1 && Character.isLetter(s.charAt(0))) {
                if (currentWord.length() == 0) wordCapitalized = Character.isUpperCase(s.charAt(0));
                currentWord.append(s.toLowerCase(Locale.ROOT));
            } else if (!Character.isLetterOrDigit(s.charAt(0))) currentWord.setLength(0);
            if (shift && !capsLock && s.length() == 1 && Character.isLetter(s.charAt(0))) {
                shift = false; render();
            } else buildToolbar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.commitText(s, 1);
        if (s.length() == 1 && Character.isLetter(s.charAt(0))) {
            if (currentWord.length() == 0) wordCapitalized = Character.isUpperCase(s.charAt(0));
            currentWord.append(s.toLowerCase(Locale.ROOT));
        } else if (s.length() == 1 && Character.isDigit(s.charAt(0))) {
            finishWord();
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
        buildToolbar();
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
            // Autocorrección también dentro del campo traductor.
            if (Store.bool(this, "autocorrect", true) && currentWord.length() > 1) {
                String fix = Brain.correctionFor(currentWord.toString());
                if (fix != null && !fix.equals(currentWord.toString())
                        && translateBuffer.length() >= currentWord.length()) {
                    translateBuffer.delete(translateBuffer.length() - currentWord.length(),
                            translateBuffer.length());
                    translateBuffer.append(wordCapitalized && !fix.isEmpty()
                            ? Character.toUpperCase(fix.charAt(0)) + fix.substring(1) : fix);
                    currentWord.setLength(0);
                    currentWord.append(fix);
                }
            }
            translateBuffer.append(' ');
            finishWord();
            buildToolbar();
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
                String fixed = wordCapitalized && !fix.isEmpty()
                        ? Character.toUpperCase(fix.charAt(0)) + fix.substring(1) : fix;
                ic.commitText(fixed, 1);
                currentWord.setLength(0);
                currentWord.append(fix);
            }
        }
        finishWord();
        ic.commitText(" ", 1);
        buildToolbar();
    }

    private void onDelete() {
        if (translateMode) {
            if (translateBuffer.length() > 0) translateBuffer.deleteCharAt(translateBuffer.length() - 1);
            if (currentWord.length() > 0) currentWord.deleteCharAt(currentWord.length() - 1);
            buildToolbar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) ic.commitText("", 1);
        else ic.deleteSurroundingText(1, 0);
        if (currentWord.length() > 0) currentWord.deleteCharAt(currentWord.length() - 1);
        buildToolbar();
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
        LinearLayout.LayoutParams p = lp(-1, -1);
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
        head.addView(t, new LinearLayout.LayoutParams(0, dp(46), 1));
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
        boolean sugg = Store.bool(this, "suggestions", true);
        boolean glideOn = Store.bool(this, "glide", true);
        boolean matrix = Theme.isMatrix(this);
        String height = Store.prefs(this).getString("kb_height", "normal");
        String one = Store.prefs(this).getString("one_hand", "off");
        Object[][] items = {
            {Icons.Kind.CLIPBOARD, "Portapapeles", (Runnable) this::openClipboard},
            {Icons.Kind.TRANSLATE, "Traductor", (Runnable) this::openTranslator},
            {Icons.Kind.CURSOR, "Editar texto", (Runnable) () -> { layout = Layout.CURSOR; render(); }},
            {Icons.Kind.EMOJI, "Emojis", (Runnable) () -> { layout = Layout.EMOJI; render(); }},
            {Icons.Kind.SEARCH, "Buscar emoji", (Runnable) () -> {
                emojiSearch = true; layout = Layout.LETTERS; currentWord.setLength(0); render(); }},
            {Icons.Kind.SETTINGS, "Ajustes", (Runnable) this::openSettings},
            {Icons.Kind.KEYBOARD, matrix ? "Tema: Matrix" : "Tema: Claro", (Runnable) () -> {
                Store.prefs(this).edit().putString("theme", matrix ? "light" : "matrix").apply();
                setInputView(onCreateInputView());
            }},
            {Icons.Kind.HAND, "Una mano: " + ("off".equals(one) ? "no" : "left".equals(one) ? "izq." : "der."),
                (Runnable) () -> {
                    String next = "off".equals(one) ? "right" : "right".equals(one) ? "left" : "off";
                    Store.prefs(this).edit().putString("one_hand", next).apply();
                    setInputView(onCreateInputView());
                    layout = Layout.MENU; render();
                }},
            {Icons.Kind.KEYBOARD, "Altura: " + ("normal".equals(height) ? "exacta" : height),
                (Runnable) () -> {
                    String next = "normal".equals(height) ? "large"
                            : "large".equals(height) ? "small" : "normal";
                    Store.prefs(this).edit().putString("kb_height", next).apply();
                    setInputView(onCreateInputView());
                    layout = Layout.MENU; render();
                }},
            {Icons.Kind.SPARKLE, sugg ? "Sugerencias: sí" : "Sugerencias: no", (Runnable) () -> {
                Store.setBool(this, "suggestions", !sugg); render();
            }},
            {Icons.Kind.SPARKLE, glideOn ? "Deslizar: sí" : "Deslizar: no", (Runnable) () -> {
                Store.setBool(this, "glide", !glideOn); render();
            }},
            {Icons.Kind.GLOBE, "Cambiar teclado", (Runnable) this::nextKeyboard},
            {Icons.Kind.HIDE, "Ocultar", (Runnable) () -> requestHideSelf(0)},
        };
        ScrollView scroll = new ScrollView(this);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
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
            TextView label = label((String) item[1]);
            label.setTextColor(theme.onSurface);
            label.setTextSize(13);
            cell.addView(label);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.height = dp(92);
            gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(4), dp(4), dp(4), dp(4));
            cell.setLayoutParams(gp);
            Runnable action = (Runnable) item[2];
            cell.setOnClickListener(v -> { buzz(v); action.run(); });
            grid.addView(cell);
        }
        scroll.addView(grid);
        box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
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
                buildToolbar();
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

    private String relativeTime(long time) {
        if (time <= 0) return "";
        long diff = System.currentTimeMillis() - time;
        if (diff < 60_000) return "ahora";
        if (diff < 3_600_000) return "hace " + (diff / 60_000) + " min";
        if (diff < 86_400_000) return "hace " + (diff / 3_600_000) + " h";
        return "hace " + (diff / 86_400_000) + " d";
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
        HorizontalScrollView tabsScroll = new HorizontalScrollView(this);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < EMOJI_CATS.length; i++) {
            final int cat = i;
            tabs.addView(chip(null, EMOJI_CATS[i][0], i == emojiCat, () -> {
                emojiCat = cat; render();
            }));
        }
        tabs.addView(chip(Icons.Kind.SEARCH, "Buscar", false, () -> {
            emojiSearch = true; layout = Layout.LETTERS; currentWord.setLength(0); render();
        }));
        tabsScroll.addView(tabs);
        shell.addView(tabsScroll, new LinearLayout.LayoutParams(-1, dp(46)));
        ScrollView scroll = new ScrollView(this);
        String items = EMOJI_CATS[emojiCat][1];
        if (items.isEmpty()) {
            List<String> recent = Store.recentEmojis(this);
            items = recent.isEmpty() ? "😀 ❤️ 🔥 👍 🎉" : String.join(" ", recent);
        }
        boolean kaomoji = emojiCat == EMOJI_CATS.length - 1;
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(kaomoji ? 4 : 8);
        for (String e : items.split(" ")) {
            if (e.isEmpty()) continue;
            Button b = key(e, 1, theme.chipFill, theme.keyPressed, theme.onSurface,
                    kaomoji ? 15 : 22, 14);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.height = dp(52);
            gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(2), dp(2), dp(2), dp(2));
            b.setLayoutParams(gp);
            b.setContentDescription("Emoji " + e);
            b.setOnClickListener(v -> {
                buzz(v);
                Store.addRecentEmoji(this, e);
                if (translateMode) {
                    translateBuffer.append(e);
                    buildToolbar();
                } else {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(e, 1);
                }
            });
            grid.addView(b);
        }
        scroll.addView(grid);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout bottom = row();
        Button back = key("ABC", 1.2f, theme.keySpecial, theme.keySpecialPressed,
                theme.onSurface, 14, 14);
        back.setOnClickListener(v -> { layout = Layout.LETTERS; render(); });
        bottom.addView(back);
        Button space = key("Español", 3.4f, theme.keyFill, theme.keyPressed,
                theme.onSurfaceVariant, 14, 14);
        space.setOnClickListener(v -> onSpace());
        bottom.addView(space);
        bottom.addView(deleteKey(1.2f));
        shell.addView(bottom);
        return shell;
    }

    // ---------------- Portapapeles estilo captura ----------------
    private void openClipboard() {
        clipEditMode = false;
        clipActionText = null;
        layout = Layout.CLIPBOARD;
        render();
    }

    private void closeClipboard() {
        if (clipEditMode || clipActionText != null) {
            clipEditMode = false;
            clipActionText = null;
            render();
            return;
        }
        layout = Layout.LETTERS;
        render();
    }

    /** Círculo translúcido de cabecera (atrás/interruptor/lápiz). */
    private FrameLayout circleButton(Icons.Kind kind, String desc, boolean active,
                                     int iconColor, Runnable action) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(new LinearLayout.LayoutParams(dp(56), -1));
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(theme.keyBg(active ? theme.chipActive : theme.keyFill,
                theme.keyPressed, 999, this));
        circle.setContentDescription(desc);
        circle.setClickable(true);
        circle.setFocusable(true);
        Icons.IconView icon = new Icons.IconView(this, kind, iconColor);
        icon.setColors(iconColor, theme.primary);
        circle.addView(icon, new FrameLayout.LayoutParams(dp(27), dp(27), Gravity.CENTER));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER);
        cell.addView(circle, cp);
        circle.setOnClickListener(v -> { buzz(v); action.run(); });
        return cell;
    }

    /** Cabecera captura en el hueco de la barra: ← Portapapeles · ⏻ · lápiz. */
    private void buildClipboardHeader() {
        toolbarBox.setPadding(dp(6), 0, dp(6), 0);
        toolbarBox.addView(circleButton(Icons.Kind.BACK, "Volver al teclado", false,
                theme.iconTint, this::closeClipboard));
        TextView title = new TextView(this);
        title.setText(clipEditMode ? "Editar" : "Portapapeles");
        title.setTextColor(theme.onSurface);
        title.setTextSize(24);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setMaxLines(1);
        toolbarBox.addView(title, new LinearLayout.LayoutParams(0, -1, 1f));
        boolean historyOn = Store.bool(this, "clipboard_on", true);
        toolbarBox.addView(circleButton(
                historyOn ? Icons.Kind.TOGGLE_ON : Icons.Kind.TOGGLE_OFF,
                historyOn ? "Guardar historial: activado. Toca para apagar"
                        : "Guardar historial: apagado. Toca para activar",
                false, historyOn ? theme.iconTint : theme.iconMuted, () -> {
                    Store.setBool(this, "clipboard_on", !historyOn);
                    toast(!historyOn ? "Historial activado" : "Historial apagado: no se guarda lo nuevo");
                    render();
                }));
        toolbarBox.addView(circleButton(Icons.Kind.PENCIL,
                clipEditMode ? "Salir de editar" : "Editar: fijar o borrar",
                clipEditMode, clipEditMode ? theme.primary : theme.iconTint, () -> {
                    clipEditMode = !clipEditMode;
                    clipActionText = null;
                    render();
                }));
    }

    private View clipboardPanel() {
        List<Store.Clip> clips = Store.clips(this);
        boolean historyOn = Store.bool(this, "clipboard_on", true);
        if (clips.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(24), dp(12), dp(24), dp(12));
            Icons.IconView big = new Icons.IconView(this, Icons.Kind.CLIPBOARD, theme.iconMuted);
            big.setColors(theme.iconMuted, theme.primary);
            empty.addView(big, new LinearLayout.LayoutParams(dp(56), dp(56)));
            TextView t = label(historyOn
                    ? "Nada copiado todavía.\nCopia algo y aparecerá aquí."
                    : "Historial apagado.\nActiva el interruptor para guardar lo que copies.");
            t.setTextSize(16);
            t.setTextColor(theme.onSurface);
            empty.addView(t);
            return empty;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        grid.setPadding(dp(6), dp(2), dp(6), dp(8));
        for (Store.Clip clip : clips) grid.addView(clipCard(clip));
        scroll.addView(grid);
        return scroll;
    }

    /** Tarjeta grande translúcida 2 columnas; fila inferior reservada
     *  (tiempo + acciones) para que editar no mueva nada. */
    private View clipCard(Store.Clip clip) {
        boolean actions = clipEditMode || clip.text.equals(clipActionText);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.keyBg(theme.surfaceLow, theme.keyPressed, 22, this));
        card.setPadding(dp(14), dp(12), dp(14), dp(8));
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription("Pegar: " + clip.text
                + (clip.pinned ? ". Fijado" : "") + ". Toque largo para fijar o borrar");
        GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
        gp.width = 0;
        gp.height = dp(158);
        gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        gp.setMargins(dp(5), dp(5), dp(5), dp(5));
        card.setLayoutParams(gp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        if (Store.isUrlClip(clip.text)) {
            Icons.IconView link = new Icons.IconView(this, Icons.Kind.LINK, theme.iconTint);
            link.setColors(theme.iconTint, theme.primary);
            top.addView(link, new LinearLayout.LayoutParams(dp(20), dp(20)));
        }
        View spacer = new View(this);
        top.addView(spacer, new LinearLayout.LayoutParams(0, dp(20), 1f));
        if (clip.pinned && !actions) {
            Icons.IconView pin = new Icons.IconView(this, Icons.Kind.PIN, theme.primary);
            pin.setColors(theme.primary, theme.primary);
            pin.setContentDescription("Fijado");
            top.addView(pin, new LinearLayout.LayoutParams(dp(19), dp(19)));
        }
        card.addView(top);

        TextView text = new TextView(this);
        text.setText(clip.text);
        text.setTextColor(theme.onSurface);
        text.setTextSize(16.5f);
        text.setLineSpacing(0, 1.12f);
        text.setMaxLines(4);
        text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.setGravity(Gravity.TOP);
        card.addView(text, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        TextView when = new TextView(this);
        when.setText(relativeTime(clip.time));
        when.setTextColor(theme.onSurfaceVariant);
        when.setTextSize(12);
        bottom.addView(when, new LinearLayout.LayoutParams(0, dp(36), 1f));
        if (actions) {
            bottom.addView(cardAction(Icons.Kind.PIN,
                    clip.pinned ? "Desfijar" : "Fijar", clip.pinned, () -> {
                        List<Store.Clip> next = new ArrayList<>();
                        for (Store.Clip c : Store.clips(this))
                            next.add(c.text.equals(clip.text)
                                    ? new Store.Clip(c.text, !c.pinned, c.time) : c);
                        Store.saveClips(this, next);
                        toast(clip.pinned ? "Desfijado" : "Fijado");
                        render();
                    }));
            bottom.addView(cardAction(Icons.Kind.TRASH, "Borrar", false, () -> {
                List<Store.Clip> list = Store.clips(this);
                list.removeIf(c -> c.text.equals(clip.text));
                Store.saveClips(this, list);
                if (clip.text.equals(clipActionText)) clipActionText = null;
                render();
            }));
        }
        card.addView(bottom);

        card.setOnClickListener(v -> {
            buzz(v);
            if (actions && !clipEditMode) { clipActionText = null; render(); return; }
            if (clipEditMode) return; // en editar, tocar no pega por accidente
            pasteClip(clip.text);
        });
        card.setOnLongClickListener(v -> {
            buzz(v);
            clipActionText = clip.text.equals(clipActionText) ? null : clip.text;
            render();
            return true;
        });
        return card;
    }

    private FrameLayout cardAction(Icons.Kind kind, String desc, boolean active, Runnable action) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(theme.keyBg(active ? theme.chipActive : theme.chipFill,
                theme.keyPressed, 999, this));
        f.setContentDescription(desc);
        f.setClickable(true);
        f.setFocusable(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(40), dp(36));
        p.setMargins(dp(4), 0, 0, 0);
        f.setLayoutParams(p);
        Icons.IconView icon = new Icons.IconView(this, kind,
                active ? theme.primary : theme.iconTint);
        icon.setColors(active ? theme.primary : theme.iconTint, theme.primary);
        f.addView(icon, new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        f.setOnClickListener(v -> { buzz(v); action.run(); });
        return f;
    }

    private void pasteClip(String text) {
        clipEditMode = false;
        clipActionText = null;
        if (translateMode) {
            if (translateBuffer.length() > 0
                    && translateBuffer.charAt(translateBuffer.length() - 1) != ' ')
                translateBuffer.append(' ');
            translateBuffer.append(text);
            currentWord.setLength(0);
        } else {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.commitText(text, 1);
        }
        layout = Layout.LETTERS;
        render();
    }

    // ---------------- Traductor estilo captura ----------------
    private String translatePair() {
        String pair = Store.prefs(this).getString("translate_pair", "es-en");
        if (!Brain.isSupportedPair(pair)) {
            String[] p = pair == null ? new String[]{"es", "en"} : pair.split("-");
            pair = Brain.normalizePair(p.length > 0 ? p[0] : "es", p.length > 1 ? p[1] : "en");
            Store.prefs(this).edit().putString("translate_pair", pair).apply();
        }
        return pair;
    }

    private void openTranslator() {
        if (passwordField) { toast("Traductor desactivado en contraseñas"); return; }
        translateMode = true;
        layout = Layout.LETTERS;
        emojiSearch = false;
        langPicker = 0;
        translateNotice = "";
        translateBuffer.setLength(0);
        currentWord.setLength(0);
        render();
    }

    private void cancelTranslator() {
        translateMode = false;
        langPicker = 0;
        translateNotice = "";
        translateBuffer.setLength(0);
        currentWord.setLength(0);
        layout = Layout.LETTERS;
        render();
    }

    /** Cabecera 176/681: ← Español ⇄ Inglés + campo píldora borde azul.
     *  El selector de idioma ocupa el mismo hueco, sin mover la altura. */
    private void buildTranslateHeader() {
        headerBox.removeAllViews();
        headerBox.setPadding(dp(8), dp(4), dp(8), dp(2));
        String[] pair = translatePair().split("-");
        if (langPicker != 0) {
            TextView title = new TextView(this);
            title.setText(langPicker == 1 ? "Idioma de origen" : "Idioma de destino");
            title.setTextColor(theme.onSurface);
            title.setTextSize(16);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setGravity(Gravity.CENTER);
            headerBox.addView(title, new LinearLayout.LayoutParams(-1, 0, 0.8f));
            LinearLayout rowLangs = new LinearLayout(this);
            rowLangs.setOrientation(LinearLayout.HORIZONTAL);
            rowLangs.setGravity(Gravity.CENTER);
            for (int i = 0; i < Brain.LANG_CODES.length; i++) {
                String code = Brain.LANG_CODES[i];
                boolean current = code.equals(pair[langPicker - 1]);
                Button b = key(Brain.LANG_NAMES[i], 1,
                        current ? theme.chipActive : theme.keyFill,
                        theme.keyPressed, theme.onSurface, 15, 999);
                b.setContentDescription("Elegir " + Brain.LANG_NAMES[i]);
                b.setOnClickListener(v -> { buzz(v); pickLanguage(code); });
                rowLangs.addView(b);
            }
            headerBox.addView(rowLangs, new LinearLayout.LayoutParams(-1, 0, 1.2f));
            Button cancel = key("Cancelar", 1, theme.keySpecial, theme.keySpecialPressed,
                    theme.onSurface, 14, 999);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(150), 0, 0.8f);
            cp.gravity = Gravity.CENTER_HORIZONTAL;
            cancel.setLayoutParams(cp);
            cancel.setOnClickListener(v -> { buzz(v); langPicker = 0; render(); });
            headerBox.addView(cancel);
            translateInputView = null;
            translateResultView = null;
            return;
        }
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.addView(circleButton(Icons.Kind.BACK, "Cancelar traductor sin insertar",
                false, theme.iconTint, this::cancelTranslator));
        langRow.addView(langPill(pair[0], 1));
        FrameLayout swap = new FrameLayout(this);
        swap.setContentDescription("Intercambiar idiomas");
        swap.setClickable(true);
        swap.setFocusable(true);
        swap.setLayoutParams(new LinearLayout.LayoutParams(dp(52), -1));
        Icons.IconView swapIcon = new Icons.IconView(this, Icons.Kind.SWAP, theme.iconTint);
        swapIcon.setColors(theme.iconTint, theme.primary);
        swap.addView(swapIcon, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        swap.setOnClickListener(v -> { buzz(v); swapLanguages(); });
        langRow.addView(swap);
        langRow.addView(langPill(pair[1], 2));
        headerBox.addView(langRow, new LinearLayout.LayoutParams(-1, 0, 0.92f));

        // Campo píldora translúcida con borde azul: entrada + resultado vivo.
        LinearLayout field = new LinearLayout(this);
        field.setOrientation(LinearLayout.VERTICAL);
        field.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable bg =
                theme.rounded(theme.keyFill, 999, this);
        bg.setStroke(dp(2), theme.enterFill);
        field.setBackground(bg);
        field.setPadding(dp(20), dp(4), dp(20), dp(4));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, 0, 1.08f);
        fp.setMargins(dp(2), dp(3), dp(2), dp(3));
        field.setLayoutParams(fp);
        translateInputView = new TextView(this);
        translateInputView.setTextSize(19);
        translateInputView.setMaxLines(1);
        translateInputView.setEllipsize(android.text.TextUtils.TruncateAt.START);
        field.addView(translateInputView, new LinearLayout.LayoutParams(-1, 0, 1f));
        translateResultView = new TextView(this);
        translateResultView.setTextSize(15);
        translateResultView.setMaxLines(1);
        translateResultView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        field.addView(translateResultView, new LinearLayout.LayoutParams(-1, 0, 0.8f));
        headerBox.addView(field);
        updateTranslateTexts();
    }

    private Button langPill(String code, int which) {
        Button b = key(Brain.langName(code), 1, theme.keyFill, theme.keyPressed,
                theme.onSurface, 19, 999);
        b.setContentDescription((which == 1 ? "Idioma de origen: " : "Idioma de destino: ")
                + Brain.langName(code) + ". Toca para cambiar");
        b.setOnClickListener(v -> { buzz(v); langPicker = which; render(); });
        return b;
    }

    private void pickLanguage(String code) {
        String[] pair = translatePair().split("-");
        String src = langPicker == 1 ? code : pair[0];
        String dst = langPicker == 2 ? code : pair[1];
        String normalized = Brain.normalizePair(src, dst);
        langPicker = 0;
        if (!normalized.equals(src + "-" + dst)) {
            String[] n = normalized.split("-");
            translateNotice = "Sin diccionario local " + Brain.langName(src) + " → "
                    + Brain.langName(dst) + ": queda " + Brain.langName(n[0])
                    + " → " + Brain.langName(n[1]);
        } else {
            translateNotice = "";
        }
        Store.prefs(this).edit().putString("translate_pair", normalized).apply();
        render();
    }

    private void swapLanguages() {
        String pair = translatePair();
        String swapped = Brain.swapPair(pair);
        if (swapped.equals(pair)) {
            String[] p = pair.split("-");
            translateNotice = "Sin diccionario inverso local: se mantiene "
                    + Brain.langName(p[0]) + " → " + Brain.langName(p[1]);
            buildToolbar();
            return;
        }
        // El texto pasa a ser la traducción anterior, como Gboard.
        String out = Brain.translate(translateBuffer.toString(), pair);
        Store.prefs(this).edit().putString("translate_pair", swapped).apply();
        translateBuffer.setLength(0);
        translateBuffer.append(out);
        currentWord.setLength(0);
        translateNotice = "";
        render();
    }

    /** Entrada con cursor y traducción en vivo, sin reconstruir la cabecera. */
    private void updateTranslateTexts() {
        if (translateInputView == null || translateResultView == null) return;
        String in = translateBuffer.toString();
        if (in.isEmpty()) {
            translateInputView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            translateInputView.setText("│Escribe aquí lo que quieras traducir");
            translateInputView.setTextColor(theme.onSurfaceVariant);
        } else {
            translateInputView.setEllipsize(android.text.TextUtils.TruncateAt.START);
            translateInputView.setText(in + "│");
            translateInputView.setTextColor(theme.onSurface);
        }
        if (!translateNotice.isEmpty() && in.isEmpty()) {
            translateResultView.setText(translateNotice);
            translateResultView.setTextColor(theme.tertiary);
        } else if (in.trim().isEmpty()) {
            translateResultView.setText("Diccionario local · ✓ inserta la traducción");
            translateResultView.setTextColor(theme.onSurfaceVariant);
        } else {
            String out = Brain.translate(in, translatePair());
            translateResultView.setText("→ " + out);
            translateResultView.setTextColor(theme.secondary);
        }
    }

    private void replaceTranslateWord(String word) {
        int len = currentWord.length();
        if (len > 0 && translateBuffer.length() >= len)
            translateBuffer.delete(translateBuffer.length() - len, translateBuffer.length());
        translateBuffer.append(word).append(' ');
        currentWord.setLength(0);
        previousWord = word;
        buildToolbar();
    }

    private void insertTranslation() {
        String out = Brain.translate(translateBuffer.toString(), translatePair());
        if (out.trim().isEmpty()) return; // vacío + ✓ no inserta ni cierra
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(out, 1);
        translateMode = false;
        langPicker = 0;
        translateNotice = "";
        translateBuffer.setLength(0);
        currentWord.setLength(0);
        layout = Layout.LETTERS;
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
                            buildToolbar();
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
        if (Store.bool(this, "sound", false)) {
            try {
                AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                if (am != null) am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 0.35f);
            } catch (Exception ignored) { }
        }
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
