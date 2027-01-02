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
 * Teclado DevCenterX v6: Matrix verde translúcido igual a la captura de
 * referencia, iconos Phosphor, placer al escribir (tecla que se hunde,
 * háptica fina, estela luminosa), aprendizaje adaptativo local y sin
 * permiso INTERNET. Nada pesado en el hilo principal al teclear.
 */
public class KeyboardService extends InputMethodService {
    private enum Layout { LETTERS, SYMBOLS, EMOJI, CLIPBOARD, MENU, CURSOR, GIF, STICKER, THEME }
    private enum Field { NORMAL, URL, EMAIL, NUMERIC, PHONE, DATE }
    private Layout layout = Layout.LETTERS;
    private Field field = Field.NORMAL;
    private Theme theme;
    private MatrixLayout root;
    private LinearLayout headerBox, toolbarBox, keysBox, panelBox;
    // Paneles estilo captura: estado sin mover la altura total.
    private boolean clipEditMode;
    private String clipActionText;
    // v4 video Gboard: menú paginado, selección portapapeles, idioma, flotante
    private int menuPage;
    private boolean menuEditMode;
    private boolean clipSelectMode;
    private boolean clipAddMode;
    private final java.util.Set<String> clipSelected = new java.util.HashSet<>();
    private final StringBuilder noteBuffer = new StringBuilder();
    private int gifCat;
    private PopupWindow keyPopup;
    private TextView keyPopupText;
    private String popupLetter;
    private float floatOffsetX, floatOffsetY;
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
    private String prevPrevWord = "";
    // Deshacer autocorrección con un backspace justo después del espacio.
    private String lastFixOriginal = "", lastFixCorrected = "";
    // Portapapeles inteligente: copia fresca sugerida en la barra.
    private String freshClip = ""; private long freshClipTime;
    private boolean sentenceDeleted;
    private SpeechRecognizer recognizer;
    private boolean listening;
    private int voiceUi; // 0 normal, 1 barra Habla ahora, 2 píldora flotante (video 2)
    private String voiceStatus = "Habla ahora";
    private boolean voiceMenu;
    private String undoText = "";
    private boolean undoWasDelete;
    private boolean fusionMode;
    private String fusionFirst;
    private int emojiTab; // 0 emojis, 3 kaomoji
    private ClipboardManager clipboard;
    private String viewSignature = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private android.animation.ValueAnimator heightAnimator;
    private String lastPanelKey = "";
    private float currentPanelRatio = 1f;
    private Runnable deleteRepeat;
    // v6: incógnito del campo (IME_FLAG_NO_PERSONALIZED_LEARNING), aprendizaje
    // adaptativo, pila de deshacer y frase en curso para entrenar.
    private boolean noPersonalized;
    private String pendingFixOriginal = "", pendingFixCorrected = "";
    private String lastGlideWord = ""; private long lastGlideTime;
    private final java.util.ArrayDeque<String[]> undoStack = new java.util.ArrayDeque<>();
    private final java.util.List<String> phraseWords = new ArrayList<>();
    private String lastSuggestionShown = "";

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
        Store.warmUp(); // diccionarios en segundo plano: teclear nunca espera
        clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) clipboard.addPrimaryClipChangedListener(() -> {
            if (!Store.bool(this, "clipboard_on", true) || passwordField
                    || Store.incognito(this) || noPersonalized) return;
            try {
                ClipData clip = clipboard.getPrimaryClip();
                if (clip == null || clip.getItemCount() == 0) return;
                if (Build.VERSION.SDK_INT >= 33 && clip.getDescription() != null
                        && clip.getDescription().getExtras() != null
                        && clip.getDescription().getExtras().getBoolean("android.content.extra.IS_SENSITIVE"))
                    return;
                CharSequence t = clip.getItemAt(0).coerceToText(this);
                if (t != null) {
                    Store.addClip(this, t.toString());
                    String tx = t.toString().trim();
                    if (!tx.isEmpty() && tx.length() <= 500 && !Store.isSensitiveClip(tx)) {
                        freshClip = tx; freshClipTime = System.currentTimeMillis();
                        if (root != null && layout == Layout.LETTERS
                                && currentWord.length() == 0) buildToolbar();
                    }
                }
            } catch (Exception ignored) { }
        });
    }

    @Override public View onCreateInputView() {
        theme = Theme.of(this);
        root = new MatrixLayout(this, theme);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setWeightSum(681f);
        root.heightFactor = heightFactorOf(Store.prefs(this).getString("kb_height", "normal"));
        String one = Store.prefs(this).getString("one_hand", "off");
        float density = getResources().getDisplayMetrics().density;
        int side = Math.round(getResources().getDisplayMetrics().widthPixels * 0.15f);
        int floatSide = Store.bool(this, "floating", false) ? dp(26) : 0;
        // Abajo siempre aire sobre la barra de gestos: la fila inferior
        // completa, sin cortarse ni raya cruzando el espacio (captura v4).
        // v6.1 pantallas grandes (plegable abierto/tableta): contenido
        // centrado con ancho máximo, teclas de tamaño familiar.
        int centerSide = Math.round(Geometry.sideMarginDp(
                getResources().getDisplayMetrics().widthPixels / density) * density);
        int padL = ("right".equals(one) ? side : 0) + floatSide + centerSide;
        int padR = ("left".equals(one) ? side : 0) + floatSide + centerSide;
        int floatPad = Store.bool(this, "floating", false) ? dp(10) : 0;
        // Franja inferior del sistema (chevrones/gestos/cambiar teclado)
        // integrada como Gboard: en teléfonos con franja del sistema alta esa franja mide
        // ~110px (42dp), pero el inset que reporta Android es menor, y por
        // eso en v4.3 los iconos del sistema se encimaban en ?123 y el
        // enter. Se reserva SIEMPRE el alto familiar completo (mínimo
        // 44dp) y se pinta del mismo verde oscuro del teclado, sin corte
        // verde->negro: una sola pieza, fila inferior completa.
        root.bottomInset = dp(44);
        root.setPadding(padL, 0, padR, root.bottomInset + floatPad);
        try {
            android.view.Window win = getWindow() == null ? null : getWindow().getWindow();
            if (win != null) {
                win.setNavigationBarColor(theme.bgBottom);
                if (Build.VERSION.SDK_INT >= 30)
                    win.getInsetsController().setSystemBarsAppearance(0,
                            android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } catch (Exception ignored) { }
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int nav = Build.VERSION.SDK_INT >= 30
                    ? insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom
                    : insets.getSystemWindowInsetBottom();
            // Reserva real: si el sistema reporta la franja, esa misma;
            // si no reporta nada, el mínimo familiar de 44dp. Sin doble
            // reserva que aplaste cabecera ni teclas (traductor v6).
            int reserve = nav > 0 ? nav + dp(2) : dp(44);
            if (root.bottomInset != reserve) {
                root.bottomInset = reserve;
                root.setPadding(padL, 0, padR, reserve + floatPad);
                root.requestLayout();
            }
            return insets;
        });
        viewSignature = prefsSignature();
        if (Store.bool(this, "floating", false)) root.heightFactor *= 0.94f;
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
        root.addView(toolbarBox, new LinearLayout.LayoutParams(-1, 0, 122f));
        contentBox = new FrameLayout(this);
        root.addView(contentBox, new LinearLayout.LayoutParams(-1, 0, 559f));
        keysBox = new LinearLayout(this);
        keysBox.setOrientation(LinearLayout.VERTICAL);
        int sidePad = Math.round(Geometry.contentWidthDp(getResources().getDisplayMetrics().widthPixels / density) * density * 0.0065f);
        keysBox.setPadding(sidePad, 0, sidePad, 0);
        contentBox.addView(keysBox, new FrameLayout.LayoutParams(-1, -1));
        panelBox = new LinearLayout(this);
        panelBox.setOrientation(LinearLayout.VERTICAL);
        contentBox.addView(panelBox, new FrameLayout.LayoutParams(-1, -1));
        render();
        root.requestApplyInsets();
        return root;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        passwordField = isPassword(info);
        noPersonalized = info != null
                && (info.imeOptions & 0x01000000) != 0; // IME_FLAG_NO_PERSONALIZED_LEARNING
        field = fieldOf(info);
        currentWord.setLength(0);
        previousWord = ""; prevPrevWord = "";
        lastFixOriginal = ""; lastFixCorrected = "";
        try {
            java.util.List<Store.Clip> cs = Store.clips(this);
            if (!cs.isEmpty() && System.currentTimeMillis() - cs.get(0).time < 30 * 60 * 1000L) {
                freshClip = cs.get(0).text; freshClipTime = cs.get(0).time;
            }
        } catch (Exception ignored) { }
        translateMode = false;
        clipEditMode = false;
        clipSelectMode = false;
        clipAddMode = false;
        clipSelected.clear();
        clipActionText = null;
        langPicker = 0;
        translateNotice = "";
        translateBuffer.setLength(0);
        emojiSearch = false;
        symbolPage = 0;
        layout = (field == Field.NUMERIC || field == Field.PHONE || field == Field.DATE)
                ? Layout.SYMBOLS : Layout.LETTERS;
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
            // Cualquier ajuste de Configuración se aplica al volver:
            // tema, tamaño, una mano, flotante, idioma y fila de números.
            if (!prefsSignature().equals(viewSignature)) setInputView(onCreateInputView());
            else render();
        }
    }

    private Field fieldOf(EditorInfo info) {
        if (info == null) return Field.NORMAL;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        int var = info.inputType & InputType.TYPE_MASK_VARIATION;
        if (cls == InputType.TYPE_CLASS_PHONE) return Field.PHONE;
        if (cls == InputType.TYPE_CLASS_DATETIME) return Field.DATE;
        if (cls == InputType.TYPE_CLASS_NUMBER) return Field.NUMERIC;
        if (var == InputType.TYPE_TEXT_VARIATION_URI
                || var == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT) return Field.URL;
        if (var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS) return Field.EMAIL;
        return Field.NORMAL;
    }

    @Override public void onFinishInputView(boolean finishingInput) {
        stopDeleteRepeat();
        stopVoice(); voiceUi = 0; voiceMenu = false;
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

    private String prefsSignature() {
        android.content.SharedPreferences pr = Store.prefs(this);
        return pr.getString("theme", "matrix") + "|" + pr.getString("kb_height", "normal")
                + "|" + pr.getString("one_hand", "off") + "|" + pr.getString("kb_lang", "es")
                + "|" + Store.bool(this, "floating", false)
                + "|" + Store.bool(this, "number_row", true);
    }

    private String kbLang() {
        String l = Store.prefs(this).getString("kb_lang", "es");
        return "en".equals(l) || "pt".equals(l) || "fr".equals(l) ? l : "es";
    }
    private void setKbLang(String l) {
        String v = "en".equals(l) || "pt".equals(l) || "fr".equals(l) ? l : "es";
        Store.prefs(this).edit().putString("kb_lang", v).apply();
    }
    private String nextLang() {
        switch (kbLang()) {
            case "es": return "en";
            case "en": return "pt";
            case "pt": return "fr";
            default: return "es";
        }
    }
    private String langLabel() {
        switch (kbLang()) {
            case "en": return "English";
            case "pt": return "Português";
            case "fr": return "Français";
            default: return "Español";
        }
    }
    private float heightFactorOf(String h) {
        if ("xsmall".equals(h)) return 0.85f;
        if ("small".equals(h)) return 0.92f;
        if ("large".equals(h)) return 1.08f;
        if ("xlarge".equals(h)) return 1.16f;
        return 1f;
    }
    private boolean incognitoActive() {
        return Store.incognito(this) || noPersonalized;
    }
    private boolean canLearn() {
        return Store.learningAllowed(this, passwordField, noPersonalized)
                && field == Field.NORMAL;
    }
    private boolean floating() { return Store.bool(this, "floating", false); }

    /** Inteligencia solo en texto normal: nunca contraseña/URL/email/números. */
    private boolean smartAllowed() {
        return !passwordField && field == Field.NORMAL && !translateMode;
    }
    private void learnWord(String word, boolean properName) {
        if (passwordField || incognitoActive() || !Store.bool(this, "learn_on", true)) return;
        if (!smartAllowed() && !translateMode) return;
        try {
            Learn.Model m = Store.model(this);
            long now = System.currentTimeMillis();
            m.learnWord(word, properName, now);
            m.learnContext(prevPrevWord, previousWord, word, now);
            phraseWords.add(word.toLowerCase(Locale.ROOT));
            while (phraseWords.size() > 6) phraseWords.remove(0);
            if (phraseWords.size() >= 3)
                m.learnPhrase(String.join(" ",
                        phraseWords.subList(phraseWords.size() - 3, phraseWords.size())), now);
            Store.saveModel(this); // segundo plano con debounce
        } catch (Exception ignored) { }
    }
    private void recordCorrection(String original, String fix, boolean accepted) {
        if (passwordField || incognitoActive() || !Store.bool(this, "learn_on", true)) return;
        try {
            Store.model(this).recordCorrection(original, fix, accepted,
                    System.currentTimeMillis());
            Store.saveModel(this);
        } catch (Exception ignored) { }
    }
    private void advanceContext(String word) {
        prevPrevWord = previousWord;
        previousWord = word;
    }
    /** Autocorrección v5.1 con contexto; null si no hay certeza o no aplica. */
    private String smartFix(String word) {
        if (!Store.bool(this, "autocorrect", true)) return null;
        if (!translateMode && !smartAllowed()) return null;
        if (passwordField) return null;
        // Token con @, /, ., dígitos o _ = URL/email/código: no tocar.
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && !translateMode) {
            CharSequence before = ic.getTextBeforeCursor(40, 0);
            if (before != null) {
                String b = before.toString();
                int sp = Math.max(b.lastIndexOf(' '), b.lastIndexOf('\n'));
                String token = b.substring(sp + 1);
                if (token.contains("@") || token.contains("/") || token.contains("\\")
                        || token.contains("_") || token.matches(".*\\d.*")
                        || token.contains(".") && token.length() > word.length())
                    return null;
            }
        }
        boolean sentenceStart = prevPrevWord.isEmpty() && previousWord.isEmpty();
        String level = Store.prefs(this).getString("autocorrect_level", "normal");
        return Smart.autocorrectV6(word, kbLang(), previousWord, sentenceStart,
                Store.model(this), level);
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
        if (layout == Layout.CURSOR) { buildEditHeader(); return; }
        if (voiceUi == 1) { buildVoiceBar(); return; }
        toolbarBox.setPadding(0, 0, 0, 0);
        if (translateMode && (layout == Layout.LETTERS || layout == Layout.SYMBOLS))
            updateTranslateTexts();
        boolean typing = currentWord.length() > 0;
        boolean predictOn = Store.bool(this, "prediction", true);
        boolean hasNext = predictOn && !previousWord.isEmpty();
        boolean showSuggest = !passwordField && !listening && !emojiSearch
                && layout == Layout.LETTERS && Store.bool(this, "suggestions", true)
                && (smartAllowed() || translateMode)
                && (typing || hasNext);
        boolean showFreshClip = !showSuggest && !typing && smartAllowed()
                && layout == Layout.LETTERS && !listening && !emojiSearch
                && Store.bool(this, "clipboard_on", true)
                && !freshClip.isEmpty()
                && System.currentTimeMillis() - freshClipTime < 30 * 60 * 1000L
                && (Store.isUrlClip(freshClip) || Store.isEmailClip(freshClip)
                    || Store.isPhoneClip(freshClip) || Store.isLocationClip(freshClip)
                    || freshClip.length() <= 60);
        // Cuadrícula siempre en su sitio; en el menú es X para cerrar (video).
        boolean inMenu = layout == Layout.MENU || layout == Layout.GIF
                || layout == Layout.STICKER || layout == Layout.THEME;
        toolbarBox.addView(toolIcon(inMenu ? Icons.Kind.CLOSE : Icons.Kind.GRID,
                inMenu ? "Cerrar menú" : "Menú del teclado",
                false, Gravity.START | Gravity.CENTER_VERTICAL, () -> {
                    layout = inMenu ? Layout.LETTERS : Layout.MENU; render();
                }));
        if (false && layout == Layout.SYMBOLS && !translateMode && !emojiSearch) {
            // Video 2: al entrar a símbolos, emojis recientes en la barra.
            java.util.List<String> recent = Store.recentEmojis(this);
            String[] defaults = {"⚠️", "🌹", "✌️", "😳", "😂"};
            for (int i = 0; i < 5; i++) {
                String e = i < recent.size() ? recent.get(i) : defaults[i];
                Button b = new Button(this);
                b.setText(e); b.setAllCaps(false); b.setTextSize(24);
                b.setBackground(theme.keyBg(0x00000000, theme.chipActive, 14, this));
                b.setContentDescription("Emoji reciente " + e);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
                b.setOnClickListener(v -> {
                    buzz(v); Store.addRecentEmoji(this, e);
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(e, 1);
                });
                toolbarBox.addView(b);
            }
        } else if (emojiSearch && layout == Layout.LETTERS) {
            String q = currentWord.toString();
            LinearLayout results = new LinearLayout(this);
            results.setOrientation(LinearLayout.HORIZONTAL);
            results.setGravity(Gravity.CENTER);
            String found = Lexicon.emojiSearch(q);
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
        } else if ((passwordField || incognitoActive()) && !translateMode
                && currentWord.length() == 0) {
            LinearLayout box = new LinearLayout(this);
            box.setGravity(Gravity.CENTER);
            Icons.IconView lock = new Icons.IconView(this, Icons.Kind.LOCK, theme.iconMuted);
            box.addView(lock, new LinearLayout.LayoutParams(dp(20), dp(20)));
            box.addView(toolbarText(passwordField ? " Campo seguro"
                    : " Incógnito · no aprende", 0f));
            toolbarBox.addView(box, new LinearLayout.LayoutParams(0, -1, 3f));
        } else if (showSuggest) {
            String srcLang = translateMode ? translatePair().split("-")[0] : kbLang();
            List<String> s = Smart.suggestV6(currentWord.toString(), srcLang,
                    Store.model(this), previousWord, prevPrevWord,
                    Store.bool(this, "prediction", true),
                    Store.bool(this, "emoji_suggest", true));
            for (int i = 0; i < 3; i++) {
                if (i > 0) {
                    View sep = new View(this);
                    sep.setBackgroundColor(theme.outlineVariant);
                    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(1), dp(40));
                    sp.gravity = Gravity.CENTER_VERTICAL;
                    toolbarBox.addView(sep, sp);
                }
                String word = i < s.size() ? s.get(i) : "";
                Button b = new Button(this);
                b.setText(word);
                b.setAllCaps(false);
                b.setTextSize(20);
                b.setTextColor(theme.onSurface);
                b.setBackground(theme.keyBg(0x00000000, theme.chipActive, 14, this));
                b.setContentDescription(word.isEmpty() ? "" : "Sugerencia: " + word);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
                // Micro-animación sutil al aparecer la sugerencia central:
                // escala 0,96→1 en 90 ms, sin mover ninguna posición.
                if (i == 1 && !word.isEmpty() && !word.equals(lastSuggestionShown)
                        && feelOn()) {
                    b.setScaleX(0.96f); b.setScaleY(0.96f); b.setAlpha(0.6f);
                    b.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(90)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator())
                            .start();
                }
                if (i == 1) lastSuggestionShown = word;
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
        } else if (showFreshClip) {
            String kind = Store.isUrlClip(freshClip) ? "Pegar enlace"
                    : Store.isEmailClip(freshClip) ? "Pegar correo"
                    : Store.isPhoneClip(freshClip) ? "Pegar teléfono"
                    : Store.isLocationClip(freshClip) ? "Pegar ubicación"
                    : "Pegar: " + (freshClip.length() > 22
                        ? freshClip.substring(0, 22) + "…" : freshClip);
            Button chip = new Button(this);
            chip.setText("📋 " + kind);
            chip.setAllCaps(false);
            chip.setTextSize(16);
            chip.setTextColor(theme.onSurface);
            chip.setBackground(theme.keyBg(theme.chipFill, theme.chipActive, 999, this));
            chip.setContentDescription(kind + " del portapapeles");
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -1, 3f);
            clp.setMargins(dp(6), dp(18), dp(6), dp(18));
            chip.setLayoutParams(clp);
            chip.setOnClickListener(v -> {
                buzz(v);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(freshClip, 1);
                freshClip = "";
                buildToolbar();
            });
            chip.setOnLongClickListener(v -> { buzz(v); freshClip = ""; buildToolbar(); return true; });
            toolbarBox.addView(chip);
        } else {
            if (Store.bool(this, "toolbar_clipboard", true))
            toolbarBox.addView(toolIcon(Icons.Kind.CLIPBOARD, "Portapapeles",
                    false, Gravity.CENTER, this::openClipboard));
            else toolbarBox.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1f));
            // Traductor activo: píldora azul como captura.
            if (Store.bool(this, "toolbar_translate", true) || translateMode)
            toolbarBox.addView(toolIcon(Icons.Kind.TRANSLATE, "Traductor local",
                    translateMode, Gravity.CENTER, () -> {
                        if (translateMode) { cancelTranslator(); return; }
                        openTranslator();
                    }, translateMode));
            else toolbarBox.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1f));
            if (Store.bool(this, "toolbar_cursor", true))
            toolbarBox.addView(toolIcon(Icons.Kind.CURSOR, "Editar texto y mover cursor",
                    layout == Layout.CURSOR, Gravity.CENTER, () -> {
                        if (translateMode) { toast("En el traductor escribes al final del campo"); return; }
                        layout = layout == Layout.CURSOR ? Layout.LETTERS : Layout.CURSOR; render();
                    }));
            else toolbarBox.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1f));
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
        circle.addView(mic, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        int circleSize = dp(36);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(circleSize, circleSize,
                Gravity.CENTER_VERTICAL | Gravity.END);
        cp.setMargins(0, 0, dp(8), 0);
        micCell.addView(circle, cp);
        circle.setOnClickListener(v -> { buzz(v); toggleVoice(); });
        circle.setOnLongClickListener(v -> { buzz(v); voiceMenu = true; render(); return true; });
        if (Store.bool(this, "toolbar_mic", true) || listening) toolbarBox.addView(micCell);
        else toolbarBox.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1f));
    }

    private void buildEditHeader() {
        toolbarBox.setPadding(dp(6), 0, dp(6), 0);
        toolbarBox.addView(circleButton(Icons.Kind.BACK, "Volver al teclado", false,
                theme.iconTint, () -> {
                    selectMode = false; selAnchor = -1;
                    layout = Layout.LETTERS; render();
                }));
        TextView title = new TextView(this);
        title.setText("Edición de texto");
        title.setTextColor(theme.onSurface);
        title.setTextSize(26);
        title.setMaxLines(1);
        title.setGravity(Gravity.CENTER_VERTICAL);
        toolbarBox.addView(title, new LinearLayout.LayoutParams(0, -1, 1f));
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
            FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(dp(58), dp(38), Gravity.CENTER);
            cell.addView(pill, pp);
            Icons.IconView icon = new Icons.IconView(this, kind, 0xffffffff);
            icon.setColors(0xffffffff, 0xffffffff);
            pill.addView(icon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            cell.setOnClickListener(v -> { buzz(v); action.run(); });
            return cell;
        }
        if (active) cell.setBackground(theme.rounded(theme.chipActive, 16, this));
        Icons.IconView icon = new Icons.IconView(this, kind,
                active ? theme.primary : theme.iconTint);
        icon.setColors(active ? theme.primary : theme.iconTint, theme.primary);
        if (kind == Icons.Kind.CLOSE) {
            // Menú abierto: X en círculo translúcido, como la captura.
            FrameLayout circle = new FrameLayout(this);
            circle.setBackground(theme.keyBg(theme.keySpecial,
                    theme.keySpecialPressed, 999, this));
            circle.addView(icon, new FrameLayout.LayoutParams(dp(20), dp(20),
                    Gravity.CENTER));
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(36), dp(36),
                    Gravity.START | Gravity.CENTER_VERTICAL);
            cp.setMargins(dp(8), 0, 0, 0);
            cell.addView(circle, cp);
        } else {
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(26), dp(26), gravity);
            if ((gravity & Gravity.START) != 0) ip.setMargins(dp(14), 0, 0, 0);
            cell.addView(icon, ip);
        }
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
        boolean tallPanel = layout == Layout.EMOJI || layout == Layout.GIF
                || layout == Layout.STICKER;
        headerBox.setVisibility(translator ? View.VISIBLE : View.GONE);
        // v5: nada aplastado. El traductor SUMA su cabecera (176) al alto
        // normal y emojis/GIF/pegatinas crecen como Gboard; las teclas y
        // cada fila conservan siempre su alto real.
        // Traductor v6: cabecera 240 (píldoras + campo de 2 líneas con
        // aire, como Gboard) y barra 104; las filas conservan su alto
        // exacto (559) y la ventana crece. Nada aplastado.
        float headerW = translator ? 240f : 0f;
        boolean pill = voiceUi == 2 && !voiceMenu;
        toolbarBox.setVisibility(pill ? View.GONE : View.VISIBLE);
        float toolbarW = pill ? 0f : translator ? 104f : 122f;
        float contentW = pill ? 681f : tallPanel ? 709f : 559f;
        float total = headerW + toolbarW + contentW;
        root.setWeightSum(total);
        ((LinearLayout.LayoutParams) headerBox.getLayoutParams()).weight = headerW;
        ((LinearLayout.LayoutParams) toolbarBox.getLayoutParams()).weight = toolbarW;
        ((LinearLayout.LayoutParams) contentBox.getLayoutParams()).weight = contentW;
        float targetRatio = total / 681f;
        String panelKey = layout + "|" + translator + "|" + voiceUi + "|" + voiceMenu
                + "|" + emojiTab + "|" + menuPage;
        boolean panelChanged = !panelKey.equals(lastPanelKey);
        lastPanelKey = panelKey;
        if (Math.abs(targetRatio - currentPanelRatio) > 0.001f) {
            if (heightAnimator != null) heightAnimator.cancel();
            if (panelChanged && root.isShown()) {
                // Transición suave 160ms: la ventana crece/encoge sin saltos.
                heightAnimator = android.animation.ValueAnimator.ofFloat(
                        currentPanelRatio, targetRatio);
                heightAnimator.setDuration(160);
                heightAnimator.setInterpolator(
                        new android.view.animation.DecelerateInterpolator(1.6f));
                heightAnimator.addUpdateListener(a -> {
                    currentPanelRatio = (Float) a.getAnimatedValue();
                    root.panelRatio = currentPanelRatio;
                    root.requestLayout();
                });
                heightAnimator.start();
            } else {
                currentPanelRatio = targetRatio;
                root.panelRatio = targetRatio;
            }
        }
        if (translator) buildTranslateHeader(); else headerBox.removeAllViews();
        root.requestLayout();
    }

    private void render() {
        if (root == null) return;
        try { renderInner(); }
        catch (Exception e) {
            // Ruta crítica protegida: si un panel falla, letras siempre.
            try {
                layout = Layout.LETTERS;
                renderInner();
            } catch (Exception ignored) { }
        }
    }
    private void renderInner() {
        applyWeights();
        buildToolbar();
        letterViews.clear();
        deleteView = null;
        keysBox.removeAllViews();
        panelBox.removeAllViews();
        boolean panel = voiceMenu || voiceUi == 2 || (!clipAddMode && (layout == Layout.EMOJI || layout == Layout.CLIPBOARD
                || layout == Layout.MENU || layout == Layout.CURSOR
                || layout == Layout.GIF || layout == Layout.STICKER || layout == Layout.THEME));
        keysBox.setVisibility(panel ? View.GONE : View.VISIBLE);
        panelBox.setVisibility(panel ? View.VISIBLE : View.GONE);
        if (panel) {
            if (voiceMenu) panelBox.addView(voiceContextMenu(), lp(-1, -1));
            else if (voiceUi == 2) panelBox.addView(voicePill(), lp(-1, -1));
            else switch (layout) {
                case EMOJI: panelBox.addView(emojiPanel(), lp(-1, -1)); break;
                case CLIPBOARD: panelBox.addView(clipboardPanel(), lp(-1, -1)); break;
                case MENU: panelBox.addView(menuPanel(), lp(-1, -1)); break;
                case GIF: panelBox.addView(gifPanel(), lp(-1, -1)); break;
                case STICKER: panelBox.addView(stickerPanel(), lp(-1, -1)); break;
                case THEME: panelBox.addView(themePanel(), lp(-1, -1)); break;
                default: panelBox.addView(cursorPanel(), lp(-1, -1));
            }
            // Sin teclas fantasma debajo: nada se encima en la transición.
            keysBox.removeAllViews();
            panelBox.setAlpha(0f);
            panelBox.setTranslationY(dp(8));
            panelBox.animate().alpha(1f).translationY(0f).setDuration(150)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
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
        boolean isEmoji = !word.isEmpty() && !Character.isLetterOrDigit(word.charAt(0));
        ic.commitText(out + " ", 1);
        pushUndo(out + " ", false);
        if (isEmoji) {
            if (canLearn()) {
                Store.model(this).learnEmoji(previousWord, word, System.currentTimeMillis());
                Store.saveModel(this);
            }
        } else {
            // Sugerencia aceptada: sube su confianza.
            if (canLearn() && currentWord.length() > 0
                    && !currentWord.toString().equalsIgnoreCase(word))
                recordCorrection(currentWord.toString(), word, true);
            learnWord(word, Character.isUpperCase(word.charAt(0))
                    && !previousWord.isEmpty());
            advanceContext(word);
        }
        currentWord.setLength(0);
        lastFixOriginal = ""; lastFixCorrected = "";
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
        return Geometry.unit(widthDp);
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
        int mx = Math.round(Geometry.contentWidthDp(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density) * getResources().getDisplayMetrics().density * 0.0065f);
        int my = Math.round(Geometry.contentWidthDp(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density) * getResources().getDisplayMetrics().density * 0.0086f);
        p.setMargins(mx, my, mx, my);
        b.setLayoutParams(p);
        pressScale(b);
        addPressFeel(b);
        return b;
    }

    private boolean feelOn() {
        return !"off".equals(Store.prefs(this).getString("feel_level", "normal"));
    }
    private float feelScale() {
        String f = Store.prefs(this).getString("feel_level", "normal");
        return "suave".equals(f) ? 0.98f : 0.955f;
    }
    /**
     * Placer al escribir: la tecla se hunde suave y regresa con muelle
     * corto (90 ms). Solo escala visual: ninguna posición se mueve y el
     * toque se registra al instante (sin esperar a la animación).
     */
    private void addPressFeel(View v) {
        v.setOnTouchListener((view, e) -> {
            if (!feelOn()) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().cancel();
                    view.setScaleX(feelScale());
                    view.setScaleY(feelScale());
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f))
                            .start();
                    break;
                default: break;
            }
            return false; // el clic sigue su curso normal, sin lag
        });
    }

    private Button letterKey(String letter) {
        String shown = (shift || capsLock) ? letter.toUpperCase(Locale.ROOT) : letter;
        Button b = key(shown, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 26, 5);
        b.setContentDescription("Tecla " + shown);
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
        f.setBackground(theme.keyBg(fill, pressed, 5, this));
        f.setContentDescription(desc);
        f.setClickable(true);
        f.setFocusable(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        int mx = Math.round(Geometry.contentWidthDp(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density) * getResources().getDisplayMetrics().density * 0.0065f);
        int my = Math.round(Geometry.contentWidthDp(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density) * getResources().getDisplayMetrics().density * 0.0086f);
        p.setMargins(mx, my, mx, my);
        f.setLayoutParams(p);
        Icons.IconView icon = new Icons.IconView(this, kind, iconColor);
        icon.setColors(iconColor, theme.primary);
        int iconSize = Math.round(dp(30) * unit());
        f.addView(icon, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
        pressScale(f);
        addPressFeel(f);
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
            case "c": return "çćĉċč";
            case "s": return "ßśŝşš";
            case "z": return "źżž";
            case "l": return "łĺľ";
            case "r": return "ŕř";
            case "g": return "ğĝġģ";
            case "h": return "ĥħ";
            case "j": return "ĵ";
            case "t": return "ţťŧ";
            case "d": return "ďđð";
            case "m": return "µ";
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
        String[] tokens = variants.contains(" ") ? variants.split(" ")
                : variants.chars().mapToObj(c -> String.valueOf((char) c))
                        .toArray(String[]::new);
        for (String tok : tokens) {
            String s = tok.length() == 1 && (shift || capsLock)
                    ? tok.toUpperCase(Locale.ROOT) : tok;
            Button b = key(s, 1, theme.keyFill, theme.keyPressed, theme.onSurface,
                    s.length() > 1 ? 15 : 20, 10);
            b.setLayoutParams(new LinearLayout.LayoutParams(
                    s.length() > 1 ? dp(64) : dp(46), dp(52)));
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
                Button b = key(s, 1, theme.keyFill, theme.keyPressed, theme.onSurface, 25, 5);
                b.setContentDescription(s + ", toque largo para " + sym);
                b.setOnClickListener(v -> { buzz(v); typeText(s); });
                b.setOnLongClickListener(v -> { buzz(v); typeText(sym); return true; });
                r.addView(b);
            }
            keysBox.addView(r);
        }
        String lang = kbLang();
        if ("fr".equals(lang)) {
            // AZERTY básico francés, mismas medidas que ES/EN.
            addLetterRow("azertyuiop");
            addLetterRow("qsdfghjklm");
        } else {
            addLetterRow("qwertyuiop");
            if ("en".equals(lang)) {
                LinearLayout rEn = row();
                View spL = new View(this);
                spL.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 0.5f));
                rEn.addView(spL);
                for (char ch : "asdfghjkl".toCharArray()) rEn.addView(letterKey(String.valueOf(ch)));
                View spR = new View(this);
                spR.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 0.5f));
                rEn.addView(spR);
                keysBox.addView(rEn);
            } else if ("pt".equals(lang)) addLetterRow("asdfghjklç");
            else addLetterRow("asdfghjklñ");
        }
        LinearLayout r3 = row();
        boolean upper = shift || capsLock;
        r3.addView(iconKey(capsLock ? Icons.Kind.CAPS
                        : shift ? Icons.Kind.SHIFT_ON : Icons.Kind.SHIFT, 1.36f,
                theme.keySpecial,
                theme.keySpecialPressed,
                theme.iconTint,
                capsLock ? "Bloqueo de mayúsculas activado" : shift ? "Mayúscula activada" : "Mayúsculas",
                () -> {
                    long now = System.currentTimeMillis();
                    if (now - lastShiftTap < 350) { capsLock = !capsLock; shift = capsLock; }
                    else if (capsLock) { capsLock = false; shift = false; }
                    else shift = !shift;
                    lastShiftTap = now;
                    render();
                }));
        for (char ch : ("fr".equals(lang) ? "wxcvbn" : "zxcvbnm").toCharArray())
            r3.addView(letterKey(String.valueOf(ch)));
        r3.addView(deleteKey(1.36f));
        keysBox.addView(r3);
        keysBox.addView(bottomRow(false));
    }

    private void addLetterRow(String letters) {
        LinearLayout r = row();
        for (char ch : letters.toCharArray()) r.addView(letterKey(String.valueOf(ch)));
        keysBox.addView(r);
    }

    /** Símbolos EXACTOS video 2: números / @ # € _ & - + ( ) / /
     *  =\\< * " ' : ; ! ? borrar · abajo ABC , 12/34 espacio . enter. */
    private void buildSymbols() {
        String[][][] pages = {
            {{"1","2","3","4","5","6","7","8","9","0"},
             {"@","#","€","_","&","-","+","(",")","/"},
             {"=\\<","*","\"","'",":",";","!","?"}},
            {{"1","2","3","4","5","6","7","8","9","0"},
             {"~","`","|","•","√","π","÷","×","§","Δ"},
             {"£","¥","¢","^","°","=","{","}","[","]"}}
        };
        String[][] rows = pages[symbolPage];
        for (int i = 0; i < rows.length; i++) {
            LinearLayout r = row();
            for (String sym : rows[i]) {
                Button b = key(sym, 1, theme.keyFill, theme.keyPressed, theme.onSurface,
                        sym.length() > 1 ? 15 : 20, 5);
                b.setContentDescription(sym.equals("=\\<") ? "Más símbolos" : sym);
                if (sym.equals("=\\<"))
                    b.setOnClickListener(v -> { buzz(v); symbolPage = 1; render(); });
                else b.setOnClickListener(v -> { buzz(v); typeText(sym); });
                r.addView(b);
            }
            if (i == rows.length - 1) r.addView(deleteKey(symbolPage == 0 ? 1.9f : 1f));
            keysBox.addView(r);
        }
        keysBox.addView(bottomRow(true));
    }

    /** Numérico/teléfono: mismo rectángulo y alto de fila que letras. */
    private void buildNumeric() {
        String[][] rows = field == Field.PHONE
                ? new String[][]{{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}}
                : field == Field.DATE
                ? new String[][]{{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"/", "0", "-"}}
                : new String[][]{{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {".", "0", "-"}};
        String[] sub = {"", "ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ", "", "+", ""};
        int idx = 0;
        for (String[] rowKeys : rows) {
            LinearLayout r = row();
            for (String s : rowKeys) {
                String label = field == Field.PHONE && idx < sub.length && !sub[idx].isEmpty()
                        ? s + "\n" + sub[idx] : s;
                Button b = key(label, 1, theme.keyFill, theme.keyPressed, theme.onSurface,
                        label.length() > 1 ? 17 : 26, 6);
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
                theme.keySpecialPressed, theme.onSurface, 19, 999);
        mode.setContentDescription(symbols ? "Volver a letras" : "Símbolos y números");
        mode.setOnClickListener(v -> {
            buzz(v);
            if (field == Field.NUMERIC || field == Field.PHONE || field == Field.DATE) {
                field = Field.NORMAL; layout = Layout.LETTERS;
            } else layout = symbols ? Layout.LETTERS : Layout.SYMBOLS;
            render();
        });
        mode.setOnLongClickListener(v -> {
            buzz(v); field = Field.NUMERIC; layout = Layout.SYMBOLS; render(); return true;
        });
        r.addView(mode);

        if (symbols && field != Field.NUMERIC && field != Field.PHONE) {
            Button comma = key(",", 0.87f, theme.keySpecial,
                    theme.keySpecialPressed, theme.onSurface, 22, 6);
            comma.setContentDescription("Coma");
            comma.setOnClickListener(v -> { buzz(v); typeText(","); });
            r.addView(comma);
            Button page = key("12\n34", 0.95f, theme.keySpecial,
                    theme.keySpecialPressed, theme.onSurface, 13, 6);
            page.setContentDescription("Cambiar página de símbolos");
            page.setOnClickListener(v -> { buzz(v); symbolPage = symbolPage == 0 ? 1 : 0; render(); });
            r.addView(page);
        } else {
            String ctx = field == Field.URL ? "/" : field == Field.EMAIL ? "@" : ",";
            Button ctxKey = key(ctx, 0.87f, theme.keySpecial, theme.keySpecialPressed,
                    theme.onSurface, 21, 6);
            ctxKey.setContentDescription(ctx.equals("/") ? "Barra" : ctx.equals("@") ? "Arroba" : "Coma");
            ctxKey.setOnClickListener(v -> { buzz(v); typeText(ctx); });
            ctxKey.setOnLongClickListener(v -> { buzz(v); showAccents(v, ",;:!?¿¡-—_()\"'/\\|@#"); return true; });
            r.addView(ctxKey);
        }

        FrameLayout emojiKey = symbols && field != Field.NUMERIC && field != Field.PHONE
                && field != Field.DATE
                ? null : iconKey(Icons.Kind.EMOJI, 0.87f, theme.keySpecial,
                theme.keySpecialPressed, theme.iconTint, "Emojis y kaomoji",
                () -> { emojiSearch = false; layout = Layout.EMOJI; render(); });
        if (emojiKey != null) {
            emojiKey.setOnLongClickListener(v -> {
                buzz(v); emojiTab = 3; layout = Layout.EMOJI; render(); return true;
            });
            r.addView(emojiKey);
        }

        Button space = key(langLabel(), 3.85f, theme.keyFill, theme.keyPressed,
                theme.onSurfaceVariant, 19, 6);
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
        space.setOnLongClickListener(v -> {
            buzz(v);
            setKbLang(nextLang());
            toast(langLabel());
            render();
            return true;
        });
        r.addView(space);

        Button dot = key(".", 0.87f, theme.keySpecial, theme.keySpecialPressed,
                theme.onSurface, 21, 6);
        dot.setContentDescription("Punto, toque largo para más signos");
        dot.setOnClickListener(v -> { buzz(v); typeText("."); });
        dot.setOnLongClickListener(v -> {
            buzz(v);
            if (field == Field.EMAIL || field == Field.URL)
                showAccents(v, ".com .mx .org .net .io .dev");
            else showAccents(v, ".,;:!?¿¡-—_()\"'");
            return true;
        });
        r.addView(dot);

        EditorInfo info = getCurrentInputEditorInfo();
        int action = info == null ? EditorInfo.IME_ACTION_NONE
                : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        // Familiar Gboard: retorno en texto normal; flecha derecha solo
        // donde la app pide enviar/buscar/ir (o URL). NEXT/DONE de un
        // campo simple no convierten el enter en flecha rara.
        boolean arrow = field == Field.URL
                || action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_GO
                || action == EditorInfo.IME_ACTION_SEND;
        FrameLayout enter = iconKey((translateMode || clipAddMode) ? Icons.Kind.CHECK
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
                if (feelOn()) { v.setScaleX(feelScale()); v.setScaleY(feelScale()); }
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
                if (feelOn()) v.animate().scaleX(1f).scaleY(1f).setDuration(110)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f))
                        .start();
                stopDeleteRepeat();
            }
            return false;
        });
        return f;
    }

    private void stopDeleteRepeat() {
        if (deleteRepeat != null) { handler.removeCallbacks(deleteRepeat); deleteRepeat = null; }
    }

    /** Burbuja de tecla presionada (video): encima del dedo, sin mover layout. */
    private void showKeyPopup(String letter) {
        if (letter == null || layout != Layout.LETTERS) return;
        if (!Store.bool(this, "key_popup", true)) return;
        String shown = (shift || capsLock) ? letter.toUpperCase(Locale.ROOT) : letter;
        if (shown.equals(popupLetter) && keyPopup != null && keyPopup.isShowing()) return;
        popupLetter = shown;
        if (keyPopupText == null) {
            keyPopupText = new TextView(this);
            keyPopupText.setGravity(Gravity.CENTER);
            keyPopupText.setTextSize(30);
            keyPopupText.setBackground(theme.rounded(theme.surfaceHighest, 14, this));
            keyPopup = new PopupWindow(keyPopupText, dp(56), dp(64), false);
            keyPopup.setTouchable(false);
            keyPopup.setClippingEnabled(false);
        }
        keyPopupText.setText(shown);
        keyPopupText.setTextColor(theme.onSurface);
        if (feelOn()) {
            keyPopupText.setScaleX(0.85f); keyPopupText.setScaleY(0.85f);
            keyPopupText.animate().scaleX(1f).scaleY(1f).setDuration(80)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(2f))
                    .start();
        }
        View anchor = null;
        for (java.util.Map.Entry<View, String> e : letterViews.entrySet())
            if (e.getValue().equals(letter) && e.getKey().isShown()) anchor = e.getKey();
        if (anchor == null) return;
        int[] loc = new int[2]; anchor.getLocationInWindow(loc);
        int x = loc[0] + anchor.getWidth() / 2 - dp(28);
        int y = loc[1] - dp(70);
        try {
            if (keyPopup.isShowing()) keyPopup.update(x, y, dp(56), dp(64));
            else keyPopup.showAtLocation(root, Gravity.NO_GRAVITY, x, y);
        } catch (Exception ignored) { }
    }
    private void hideKeyPopup() {
        popupLetter = null;
        if (keyPopup != null && keyPopup.isShowing()) keyPopup.dismiss();
    }

    /** Glide y borrado deslizando sin mover teclas: estela por encima. */
    private boolean handleRootTouch(MotionEvent e) {
        if (root == null) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchDownX = e.getX(); touchDownY = e.getY(); lastDeleteX = e.getX();
                gliding = false; deleteSwiping = false; sentenceDeleted = false;
                glidePath.setLength(0);
                glideStartLetter = letterAt(e.getX(), e.getY());
                touchOnDelete = (layout == Layout.LETTERS || layout == Layout.SYMBOLS)
                        && deleteView != null && deleteView.isShown()
                        && viewContains(deleteView, e.getX(), e.getY());
                if (glideStartLetter != null && !touchOnDelete) showKeyPopup(glideStartLetter);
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
                    // Deslizar hasta casi el borde izquierdo: borrar la frase.
                    if (!sentenceDeleted && e.getX() < dp(28)) {
                        sentenceDeleted = true;
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null && !translateMode) {
                            CharSequence b = ic.getTextBeforeCursor(400, 0);
                            int n = Smart.smartSentenceDelete(b == null ? "" : b.toString());
                            if (n > 0) { buzz(root); ic.deleteSurroundingText(n, 0); }
                            currentWord.setLength(0); buildToolbar();
                        }
                    } else if (lastDeleteX - e.getX() > dp(44)) {
                        deleteWord(); lastDeleteX = e.getX();
                    }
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
                        hideKeyPopup();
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
                hideKeyPopup();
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
        String word = Smart.glideV6(glidePath.toString(), kbLang(),
                Store.model(this), previousWord);
        glidePath.setLength(0);
        if (word == null) { toast("No reconocí el trazo, inténtalo otra vez"); return; }
        if (translateMode) {
            if (translateBuffer.length() > 0
                    && translateBuffer.charAt(translateBuffer.length() - 1) != ' ')
                translateBuffer.append(' ');
            translateBuffer.append(word).append(' ');
            advanceContext(word); currentWord.setLength(0);
            buildToolbar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (currentWord.length() > 0) ic.deleteSurroundingText(currentWord.length(), 0);
        String out = (shift || capsLock)
                ? Character.toUpperCase(word.charAt(0)) + word.substring(1) : word;
        ic.commitText(out + " ", 1);
        pushUndo(out + " ", false);
        lastGlideWord = word; lastGlideTime = System.currentTimeMillis();
        if (canLearn()) {
            Store.model(this).learnGlide(word, true, System.currentTimeMillis());
            Store.saveModel(this);
        }
        learnWord(word, false);
        advanceContext(word);
        currentWord.setLength(0);
        lastFixOriginal = ""; lastFixCorrected = "";
        if (shift && !capsLock) shift = false;
        render();
    }

    private void deleteWord() {
        buzz(root);
        // Borrar justo tras un glide = rechazo: baja esa palabra.
        if (!lastGlideWord.isEmpty()
                && System.currentTimeMillis() - lastGlideTime < 4000 && canLearn()) {
            Store.model(this).learnGlide(lastGlideWord, false, System.currentTimeMillis());
            Store.saveModel(this);
            lastGlideWord = "";
        }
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
        CharSequence before = ic.getTextBeforeCursor(240, 0);
        int n = Smart.smartWordDelete(before == null ? "" : before.toString());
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
        if (clipAddMode) {
            noteBuffer.append(s);
            if (shift && !capsLock && s.length() == 1 && Character.isLetter(s.charAt(0))) {
                shift = false; render();
            } else buildToolbar();
            return;
        }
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
        if (smartAllowed() && s.length() == 1) {
            char c = s.charAt(0);
            CharSequence beforeCs = ic.getTextBeforeCursor(2, 0);
            String before = beforeCs == null ? "" : beforeCs.toString();
            if (Smart.stripSpaceBefore(c) && before.endsWith(" ")
                    && currentWord.length() == 0) {
                ic.deleteSurroundingText(1, 0); // "hola ." -> "hola."
                before = before.substring(0, before.length() - 1);
            }
            if (Character.isLetter(c) && before.length() > 0
                    && Smart.spaceAfter(before.charAt(before.length() - 1))
                    && currentWord.length() == 0
                    && !(before.endsWith(".") && before.length() > 1
                        && Character.isDigit(before.charAt(before.length() - 2)))) {
                ic.commitText(" ", 1); // "hola,que" -> "hola, que"
            }
            if (",.;:!?".indexOf(c) >= 0 && currentWord.length() > 1) {
                String fix = smartFix(currentWord.toString());
                if (fix != null && !fix.equals(currentWord.toString())) {
                    ic.deleteSurroundingText(currentWord.length(), 0);
                    String fixed = wordCapitalized && !fix.isEmpty()
                            ? Character.toUpperCase(fix.charAt(0)) + fix.substring(1) : fix;
                    ic.commitText(fixed, 1);
                    lastFixOriginal = currentWord.toString();
                    lastFixCorrected = fixed;
                    currentWord.setLength(0);
                    currentWord.append(fix);
                }
            }
            if (Character.isLetter(c)) { lastFixOriginal = ""; lastFixCorrected = ""; }
        }
        ic.commitText(s, 1);
        undoText = s; undoWasDelete = false;
        if (s.length() == 1 && Character.isLetter(s.charAt(0))) {
            if (currentWord.length() == 0) wordCapitalized = Character.isUpperCase(s.charAt(0));
            currentWord.append(s.toLowerCase(Locale.ROOT));
        } else if (s.length() == 1 && Character.isDigit(s.charAt(0))) {
            finishWord();
        } else if (".?!".contains(s)) {
            finishWord();
            phraseWords.clear();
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
            String w = currentWord.toString();
            // Nombre propio: mayúscula a mitad de frase se aprende tal cual.
            boolean proper = wordCapitalized && !previousWord.isEmpty();
            learnWord(proper ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : w,
                    proper);
            advanceContext(w);
        }
        currentWord.setLength(0);
    }

    private void onSpace() {
        if (clipAddMode) { noteBuffer.append(' '); buildToolbar(); return; }
        long now = System.currentTimeMillis();
        if (translateMode) {
            // Autocorrección también dentro del campo traductor.
            if (Store.bool(this, "autocorrect", true) && currentWord.length() > 1) {
                String fix = smartFix(currentWord.toString());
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
        // La corrección anterior sobrevivió a otro espacio: aceptada.
        if (!pendingFixCorrected.isEmpty()) {
            recordCorrection(pendingFixOriginal, pendingFixCorrected, true);
            pendingFixOriginal = ""; pendingFixCorrected = "";
        }
        lastFixOriginal = ""; lastFixCorrected = "";
        // Atajo/expansión: "dcx" + espacio -> texto completo.
        if (currentWord.length() >= 2 && !passwordField) {
            String expansion = Store.model(this).expandShortcut(currentWord.toString());
            if (expansion != null) {
                ic.deleteSurroundingText(currentWord.length(), 0);
                String out = wordCapitalized && !expansion.isEmpty()
                        ? Character.toUpperCase(expansion.charAt(0)) + expansion.substring(1)
                        : expansion;
                ic.commitText(out + " ", 1);
                pushUndo(out + " ", false);
                if (canLearn()) {
                    Store.model(this).learnShortcutUse(currentWord.toString(),
                            System.currentTimeMillis());
                    Store.saveModel(this);
                }
                String last = out.contains(" ")
                        ? out.substring(out.lastIndexOf(' ') + 1) : out;
                advanceContext(last.toLowerCase(Locale.ROOT));
                currentWord.setLength(0);
                buildToolbar();
                return;
            }
        }
        if (currentWord.length() > 1) {
            String original = currentWord.toString();
            String fix = smartFix(original);
            if (fix != null && !fix.equals(original)) {
                ic.deleteSurroundingText(currentWord.length(), 0);
                String fixed = wordCapitalized && !fix.isEmpty()
                        && !Character.isUpperCase(fix.charAt(0))
                        ? Character.toUpperCase(fix.charAt(0)) + fix.substring(1) : fix;
                ic.commitText(fixed, 1);
                lastFixOriginal = wordCapitalized && !original.isEmpty()
                        ? Character.toUpperCase(original.charAt(0)) + original.substring(1)
                        : original;
                lastFixCorrected = fixed;
                pendingFixOriginal = original;
                pendingFixCorrected = fixed;
                currentWord.setLength(0);
                // Para contexto/aprendizaje, la última palabra de la corrección.
                String last = fix.contains(" ")
                        ? fix.substring(fix.lastIndexOf(' ') + 1) : fix;
                currentWord.append(last.toLowerCase(Locale.ROOT));
            }
        }
        finishWord();
        ic.commitText(" ", 1);
        buildToolbar();
    }

    private void onDelete() {
        if (clipAddMode) {
            if (noteBuffer.length() > 0) noteBuffer.deleteCharAt(noteBuffer.length() - 1);
            buildToolbar();
            return;
        }
        if (translateMode) {
            if (translateBuffer.length() > 0) translateBuffer.deleteCharAt(translateBuffer.length() - 1);
            if (currentWord.length() > 0) currentWord.deleteCharAt(currentWord.length() - 1);
            buildToolbar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (!lastFixCorrected.isEmpty() && currentWord.length() == 0) {
            CharSequence beforeCs = ic.getTextBeforeCursor(lastFixCorrected.length() + 1, 0);
            String before = beforeCs == null ? "" : beforeCs.toString();
            if (before.equals(lastFixCorrected + " ")) {
                ic.deleteSurroundingText(before.length(), 0);
                ic.commitText(lastFixOriginal + " ", 1);
                // Deshacer = rechazo: baja la confianza y no se repite;
                // su forma original se aprende como palabra suya.
                recordCorrection(pendingFixOriginal.isEmpty()
                        ? lastFixOriginal : pendingFixOriginal, lastFixCorrected, false);
                pendingFixOriginal = ""; pendingFixCorrected = "";
                if (canLearn()) {
                    Learn.Model m = Store.model(this);
                    long nowMs = System.currentTimeMillis();
                    m.learnWord(lastFixOriginal.toLowerCase(Locale.ROOT), false, nowMs);
                    m.learnWord(lastFixOriginal.toLowerCase(Locale.ROOT), false, nowMs);
                    Store.saveModel(this);
                }
                lastFixOriginal = ""; lastFixCorrected = "";
                buildToolbar();
                return;
            }
            lastFixOriginal = ""; lastFixCorrected = "";
        }
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) {
            pushUndo(sel.toString(), true);
            ic.commitText("", 1);
        } else {
            CharSequence before = ic.getTextBeforeCursor(1, 0);
            undoText = before == null ? "" : before.toString();
            undoWasDelete = true;
            ic.deleteSurroundingText(1, 0);
        }
        if (currentWord.length() > 0) currentWord.deleteCharAt(currentWord.length() - 1);
        buildToolbar();
    }

    private void onEnter() {
        if (root != null) buzzConfirm(root);
        if (clipAddMode) { saveNoteClip(); return; }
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
        head.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));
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
            c.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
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

    /** Menú cuadrícula estilo video Gboard: píldoras grandes 2 columnas,
     *  puntos de página y lápiz editar abajo derecha. Toolbar sigue arriba. */
    private View menuPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(8));
        if (menuEditMode) {
            TextView t = new TextView(this);
            t.setText("Editar barra superior");
            t.setTextColor(theme.onSurface);
            t.setTextSize(18);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            box.addView(t, new LinearLayout.LayoutParams(-1, dp(44)));
            Object[][] toggles = {
                {Icons.Kind.CLIPBOARD, "Portapapeles", "toolbar_clipboard"},
                {Icons.Kind.TRANSLATE, "Traductor", "toolbar_translate"},
                {Icons.Kind.CURSOR, "Editar texto", "toolbar_cursor"},
                {Icons.Kind.MIC, "Micrófono", "toolbar_mic"},
            };
            for (Object[] tg : toggles) {
                boolean on = Store.bool(this, (String) tg[2], true);
                box.addView(menuPill((Icons.Kind) tg[0],
                        tg[1] + (on ? "  ✓" : "  —"), false, () -> {
                            Store.setBool(this, (String) tg[2], !on);
                            render();
                        }), menuRowLp());
            }
            box.addView(menuPill(Icons.Kind.CHECK, "Listo", false, () -> {
                menuEditMode = false; render();
            }), menuRowLp());
            return box;
        }
        Object[][] page1 = {
            {Icons.Kind.FLOATING, floating() ? "Flotante ✓" : "Flotante", false, (Runnable) () -> {
                Store.setBool(this, "floating", !floating());
                layout = Layout.LETTERS;
                setInputView(onCreateInputView());
            }},
            {Icons.Kind.EMOJI, "Emojis", true, (Runnable) () -> { layout = Layout.EMOJI; render(); }},
            {Icons.Kind.PALETTE, "Tema", true, (Runnable) () -> { layout = Layout.THEME; render(); }},
            {Icons.Kind.SETTINGS, "Ajustes", true, (Runnable) this::openSettings},
            {Icons.Kind.GIF, "GIF", true, (Runnable) () -> { layout = Layout.GIF; render(); }},
            {Icons.Kind.STICKER, "Pegatina", true, (Runnable) () -> { layout = Layout.STICKER; render(); }},
        };
        String one = Store.prefs(this).getString("one_hand", "off");
        Object[][] page3 = {
            {Icons.Kind.CLIPBOARD, "Portapapeles", false, (Runnable) this::openClipboard},
            {Icons.Kind.TRANSLATE, "Traductor", false, (Runnable) this::openTranslator},
            {Icons.Kind.CURSOR, "Editar texto", false, (Runnable) () -> { layout = Layout.CURSOR; render(); }},
            {Icons.Kind.PENCIL, "Diccionario", true, (Runnable) this::openSettings},
            {Icons.Kind.LOCK, Store.incognito(this) ? "Incógnito ✓" : "Incógnito",
                false, (Runnable) () -> {
                    Store.setBool(this, "incognito", !Store.incognito(this));
                    toast(Store.incognito(this)
                            ? "Incógnito: no aprende ni guarda copias"
                            : "Incógnito apagado");
                    layout = Layout.LETTERS; render();
                }},
            {Icons.Kind.MIC, "Voz", false, (Runnable) () -> { layout = Layout.LETTERS; render(); toggleVoice(); }},
        };
        String kbH = Store.prefs(this).getString("kb_height", "normal");
        Object[][] page2 = {
            {Icons.Kind.HAND, "Una mano",
                false, (Runnable) () -> {
                    String next = "off".equals(one) ? "right" : "right".equals(one) ? "left" : "off";
                    Store.prefs(this).edit().putString("one_hand", next).apply();
                    layout = Layout.MENU;
                    setInputView(onCreateInputView());
                    layout = Layout.MENU; menuPage = 1; render();
                }},
            {Icons.Kind.SHARE, "Compartir", false, (Runnable) this::shareKeyboard},
            {Icons.Kind.RESIZE, "Cambiar tamaño",
                false, (Runnable) () -> {
                    String next = "normal".equals(kbH) ? "large"
                            : "large".equals(kbH) ? "xlarge"
                            : "xlarge".equals(kbH) ? "xsmall"
                            : "xsmall".equals(kbH) ? "small" : "normal";
                    Store.prefs(this).edit().putString("kb_height", next).apply();
                    layout = Layout.MENU;
                    setInputView(onCreateInputView());
                    layout = Layout.MENU; menuPage = 1; render();
                }},
            {Icons.Kind.UNDO, "Deshacer", false, (Runnable) this::undoLast},
            {Icons.Kind.PENCIL, "Autocompletar", false, (Runnable) () -> { menuEditMode = true; render(); }},
            {Icons.Kind.GLOBE, "Siguiente idioma",
                false, (Runnable) () -> {
                    setKbLang(nextLang());
                    toast(langLabel());
                    render();
                }},
        };
        Object[][] items = menuPage == 0 ? page1 : menuPage == 1 ? page2 : page3;
        for (int r = 0; r < 3; r++) {
            LinearLayout rowM = new LinearLayout(this);
            rowM.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                Object[] item = items[r * 2 + c];
                View pill = menuPill((Icons.Kind) item[0], (String) item[1],
                        (Boolean) item[2], (Runnable) item[3]);
                LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, -1, 1f);
                pp.setMargins(dp(6), dp(7), dp(6), dp(7));
                pill.setLayoutParams(pp);
                rowM.addView(pill);
            }
            box.addView(rowM, new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        // Abajo: puntos de página centrados + lápiz en píldora derecha (video).
        FrameLayout bottom = new FrameLayout(this);
        LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < 3; i++) {
            final int page = i;
            TextView dot = new TextView(this);
            dot.setText("●");
            dot.setTextSize(i == menuPage ? 13 : 10);
            dot.setTextColor(i == menuPage ? theme.onSurface : theme.iconMuted);
            dot.setGravity(Gravity.CENTER);
            dot.setContentDescription("Página " + (i + 1) + " del menú");
            dot.setClickable(true);
            dot.setOnClickListener(v -> { buzz(v); menuPage = page; render(); });
            dots.addView(dot, new LinearLayout.LayoutParams(dp(30), dp(44)));
        }
        bottom.addView(dots, new FrameLayout.LayoutParams(-2, dp(52), Gravity.CENTER));
        FrameLayout pencil = new FrameLayout(this);
        // Como la captura: píldora solo con contorno, fondo transparente.
        android.graphics.drawable.GradientDrawable pencilBg =
                theme.rounded(0x1a8fbf97, 999, this);
        pencilBg.setStroke(dp(1), theme.iconMuted);
        pencil.setBackground(pencilBg);
        pencil.setContentDescription("Editar accesos de la barra superior");
        pencil.setClickable(true);
        pencil.setFocusable(true);
        Icons.IconView pencilIcon = new Icons.IconView(this, Icons.Kind.PENCIL, theme.iconTint);
        pencilIcon.setColors(theme.iconTint, theme.primary);
        pencil.addView(pencilIcon, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        pencil.setOnClickListener(v -> { buzz(v); menuEditMode = true; render(); });
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(76), dp(48),
                Gravity.END | Gravity.CENTER_VERTICAL);
        bottom.addView(pencil, plp);
        box.addView(bottom, new LinearLayout.LayoutParams(-1, dp(56)));
        // Deslizar horizontal cambia de página, como Gboard.
        final float[] downX = {0};
        box.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) downX[0] = e.getX();
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX[0];
                if (dx < -dp(60) && menuPage < 2) { menuPage++; render(); }
                else if (dx > dp(60) && menuPage > 0) { menuPage--; render(); }
            }
            return false;
        });
        return box;
    }

    private LinearLayout.LayoutParams menuRowLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1f);
        p.setMargins(dp(6), dp(6), dp(6), dp(6));
        return p;
    }

    private View menuPill(Icons.Kind kind, String label, boolean chevron, Runnable action) {
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(theme.keyBg(theme.keyFill, theme.keyPressed, 999, this));
        // Padding medido contra la captura del menú: icono sin tapar la
        // primera letra («Pegatina» se cortaba) y texto completo siempre.
        pill.setPadding(dp(16), 0, dp(10), 0);
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setContentDescription(label);
        Icons.IconView icon = new Icons.IconView(this, kind, theme.iconTint);
        icon.setColors(theme.iconTint, theme.primary);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(26), dp(26));
        iconLp.setMarginEnd(dp(10));
        pill.addView(icon, iconLp);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(theme.onSurface);
        t.setTextSize(19);
        t.setMaxLines(1);
        t.setSingleLine(true);
        // Etiquetas largas de página 2/3 («Una mano: der.») encogen lo
        // justo en vez de cortarse.
        t.setAutoSizeTextTypeUniformWithConfiguration(11, 18, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        pill.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (chevron) {
            Icons.IconView ch = new Icons.IconView(this, Icons.Kind.CHEVRON_RIGHT, theme.iconMuted);
            ch.setColors(theme.iconMuted, theme.primary);
            pill.addView(ch, new LinearLayout.LayoutParams(dp(22), dp(22)));
        }
        pill.setOnClickListener(v -> { buzz(v); action.run(); });
        return pill;
    }

    /** Tema: Matrix, Matrix suave y Claro, con vista de teclas de muestra. */
    private View themePanel() {
        LinearLayout box = panelShell();
        box.addView(panelHeader(Icons.Kind.PALETTE, "Tema",
                () -> { layout = Layout.MENU; render(); }));
        String current = Store.prefs(this).getString("theme", "matrix");
        Object[][] themes = {
            {"matrix", "Matrix", "Verde oscuro con lluvia binaria"},
            {"matrix_soft", "Matrix suave", "Verde más calmado, menos resplandor"},
            {"light", "Claro", "Fondo luminoso verdoso"},
        };
        for (Object[] th : themes) {
            boolean active = th[0].equals(current);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(theme.keyBg(active ? theme.chipActive : theme.chipFill,
                    theme.keyPressed, 20, this));
            card.setPadding(dp(18), dp(12), dp(18), dp(12));
            card.setClickable(true);
            card.setContentDescription("Tema " + th[1] + (active ? ", activo" : ""));
            TextView name = new TextView(this);
            name.setText(th[1] + (active ? "  ✓" : ""));
            name.setTextColor(theme.onSurface);
            name.setTextSize(19);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(name);
            TextView desc = new TextView(this);
            desc.setText((String) th[2]);
            desc.setTextColor(theme.onSurfaceVariant);
            desc.setTextSize(14);
            card.addView(desc);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, 0, 1f);
            cp.setMargins(dp(4), dp(6), dp(4), dp(6));
            card.setLayoutParams(cp);
            String value = (String) th[0];
            card.setOnClickListener(v -> {
                buzz(v);
                Store.prefs(this).edit().putString("theme", value).apply();
                layout = Layout.LETTERS;
                setInputView(onCreateInputView());
            });
            box.addView(card);
        }
        return box;
    }

    // GIF y pegatinas locales: generados en el teléfono, sin internet ni
    // catálogo de Google. Al tocar se inserta el texto/emoji en la app.
    private static final String[][] GIF_CATS = Lexicon.GIF_CATS;

    private View gifPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(6), dp(10), dp(4));
        LinearLayout search = new LinearLayout(this);
        search.setOrientation(LinearLayout.HORIZONTAL);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setBackground(theme.keyBg(theme.keyFill, theme.keyPressed, 999, this));
        search.setPadding(dp(16), 0, dp(10), 0);
        Icons.IconView back = new Icons.IconView(this, Icons.Kind.BACK, theme.iconTint);
        back.setColors(theme.iconTint, theme.primary);
        back.setClickable(true);
        back.setContentDescription("Volver");
        back.setOnClickListener(v -> { buzz(v); layout = Layout.MENU; render(); });
        search.addView(back, new LinearLayout.LayoutParams(dp(26), dp(26)));
        Icons.IconView si = new Icons.IconView(this, Icons.Kind.SEARCH, theme.iconMuted);
        si.setColors(theme.iconMuted, theme.primary);
        LinearLayout.LayoutParams siLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        siLp.setMarginStart(dp(12));
        search.addView(si, siLp);
        TextView st = new TextView(this);
        st.setText("  Buscar GIF locales");
        st.setTextColor(theme.onSurfaceVariant);
        st.setTextSize(16);
        search.addView(st, new LinearLayout.LayoutParams(0, -1, 1f));
        box.addView(search, new LinearLayout.LayoutParams(-1, dp(48)));
        HorizontalScrollView tabsScroll = new HorizontalScrollView(this);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < GIF_CATS.length; i++) {
            final int cat = i;
            tabs.addView(chip(null, GIF_CATS[i][0], i == gifCat, () -> { gifCat = cat; render(); }));
        }
        tabsScroll.addView(tabs);
        box.addView(tabsScroll, new LinearLayout.LayoutParams(-1, dp(48)));
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        String[] parts = GIF_CATS[gifCat][1].split("\\|");
        for (int i = 0; i + 1 < parts.length; i += 2) {
            String emoji = parts[i], text = parts[i + 1];
            GifView gif = new GifView(this, emoji, text, theme, i / 2);
            gif.setContentDescription("GIF local " + text);
            gif.setClickable(true);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.height = dp(132);
            gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(5), dp(5), dp(5), dp(5));
            gif.setLayoutParams(gp);
            gif.setOnClickListener(v -> {
                buzz(v);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(emoji + " " + text, 1);
                toast("GIF local insertado como texto (sin internet)");
            });
            grid.addView(gif);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(grid);
        box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        box.addView(emojiTabBar(1));
        return box;
    }

    /** GIF local animado de verdad: escena con fondo, emoji grande que
     *  rebota/gira y texto, generado en el teléfono sin internet. */
    static final class GifView extends View {
        private final String emoji, text;
        private final Theme theme;
        private final int seed;
        private final android.graphics.Paint paint = new android.graphics.Paint(
                android.graphics.Paint.ANTI_ALIAS_FLAG);
        private long start = System.currentTimeMillis();
        GifView(Context ctx, String emoji, String text, Theme theme, int seed) {
            super(ctx); this.emoji = emoji; this.text = text; this.theme = theme;
            this.seed = seed;
            setBackground(theme.keyBg(theme.chipFill, theme.keyPressed, 20, ctx));
        }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            float t = (System.currentTimeMillis() - start) / 1000f;
            float w = getWidth(), h = getHeight();
            // Escena: resplandor + lluvia binaria suave, distinta por tile.
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setShader(new android.graphics.RadialGradient(
                    w * (0.3f + 0.12f * seed), h * 0.32f, w * 0.75f,
                    0x5533ff77, 0x00000000, android.graphics.Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            paint.setColor(0x66aaffbb);
            paint.setTypeface(Typeface.MONOSPACE);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            paint.setTextSize(h * 0.11f);
            for (int i = 0; i < 7; i++) {
                float x = w * (0.08f + i * 0.14f);
                float y = ((t * 46 + i * 53 + seed * 31) % (h * 0.92f)) + h * 0.08f;
                paint.setAlpha(70 + (i * 23) % 80);
                cv.drawText((i + seed) % 2 == 0 ? "1" : "0", x, y, paint);
            }
            paint.setAlpha(255);
            float bounce = (float) Math.abs(Math.sin(t * 4.2 + seed)) * h * 0.13f;
            float scale = 1f + 0.07f * (float) Math.sin(t * 8.4 + seed);
            cv.save();
            cv.translate(w / 2f, h * 0.46f - bounce);
            cv.scale(scale, scale);
            cv.rotate(7f * (float) Math.sin(t * 4.2 + seed));
            paint.setTextSize(h * 0.44f);
            cv.drawText(emoji, 0, h * 0.16f, paint);
            cv.restore();
            paint.setTextSize(h * 0.17f);
            paint.setColor(theme.onSurface);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            cv.drawText(text, w / 2f, h * 0.88f, paint);
            postInvalidateDelayed(33);
        }
        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            start = System.currentTimeMillis();
        }
    }

    private View stickerPanel() {
        LinearLayout box = panelShell();
        box.addView(panelHeader(Icons.Kind.STICKER, "Pegatinas",
                () -> { layout = Layout.MENU; render(); }));
        String[][] stickers = Lexicon.STICKERS;
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        for (String[] st : stickers) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(theme.keyBg(theme.chipFill, theme.keyPressed, 20, this));
            card.setClickable(true);
            card.setContentDescription("Pegatina " + st[1]);
            TextView big = new TextView(this);
            big.setText(st[0]);
            big.setTextSize(38);
            big.setGravity(Gravity.CENTER);
            card.addView(big);
            TextView label = new TextView(this);
            label.setText(st[1]);
            label.setTextColor(theme.onSurface);
            label.setTextSize(14);
            label.setTypeface(Typeface.DEFAULT_BOLD);
            label.setGravity(Gravity.CENTER);
            card.addView(label);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.height = dp(112);
            gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(5), dp(5), dp(5), dp(5));
            card.setLayoutParams(gp);
            card.setOnClickListener(v -> {
                buzz(v);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(st[0] + " " + st[1], 1);
            });
            grid.addView(card);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid);
        box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        box.addView(emojiTabBar(2));
        return box;
    }

    /** Edición de texto EXACTA a la captura Gboard: ← título, rejilla
     *  < | ^/Seleccionar/v | > | Seleccionar todo/Copiar/Pegar, y abajo
     *  |< >| borrar. Misma altura fija, pulsaciones familiares. */
    private boolean selectMode;
    private int selAnchor = -1;

    private android.view.inputmethod.ExtractedText extracted() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return null;
        try {
            return ic.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(), 0);
        } catch (Exception e) { return null; }
    }

    private void cursorMove(int dir, boolean vertical) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (selectMode && !vertical) {
            android.view.inputmethod.ExtractedText et = extracted();
            if (et != null && et.text != null) {
                int end = et.selectionEnd + dir;
                end = Math.max(0, Math.min(et.text.length(), end));
                int anchor = selAnchor >= 0 ? selAnchor : et.selectionStart;
                ic.setSelection(Math.min(anchor, end), Math.max(anchor, end));
                currentWord.setLength(0);
                return;
            }
        }
        int code = vertical
                ? (dir < 0 ? android.view.KeyEvent.KEYCODE_DPAD_UP
                           : android.view.KeyEvent.KEYCODE_DPAD_DOWN)
                : (dir < 0 ? android.view.KeyEvent.KEYCODE_DPAD_LEFT
                           : android.view.KeyEvent.KEYCODE_DPAD_RIGHT);
        int meta = selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0;
        ic.sendKeyEvent(new android.view.KeyEvent(0, 0,
                android.view.KeyEvent.ACTION_DOWN, code, 0, meta));
        ic.sendKeyEvent(new android.view.KeyEvent(0, 0,
                android.view.KeyEvent.ACTION_UP, code, 0, meta));
        currentWord.setLength(0);
    }

    private View editCell(String text, Icons.Kind icon, boolean enabled, Runnable action) {
        FrameLayout cell = new FrameLayout(this);
        cell.setBackground(theme.keyBg(theme.keyFill, theme.keyPressed, 18, this));
        cell.setClickable(enabled);
        cell.setFocusable(enabled);
        cell.setContentDescription(text != null ? text : "Editar");
        if (icon != null) {
            Icons.IconView iv = new Icons.IconView(this, icon,
                    enabled ? theme.iconTint : theme.iconMuted);
            iv.setColors(enabled ? theme.iconTint : theme.iconMuted, theme.primary);
            int sz = dp(34);
            cell.addView(iv, new FrameLayout.LayoutParams(sz, sz, Gravity.CENTER));
        } else {
            TextView t = new TextView(this);
            t.setText(text);
            t.setTextColor(enabled ? theme.onSurface : theme.iconMuted);
            t.setAlpha(enabled ? 1f : 0.45f);
            t.setTextSize(text.length() > 10 ? 17 : 24);
            t.setGravity(Gravity.CENTER);
            cell.addView(t, new FrameLayout.LayoutParams(-1, -1));
        }
        if (enabled) cell.setOnClickListener(v -> { buzz(v); action.run(); });
        return cell;
    }

    private void repeatOnHold(View cell, Runnable action) {
        final Runnable[] rep = new Runnable[1];
        cell.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                rep[0] = new Runnable() {
                    @Override public void run() {
                        action.run();
                        handler.postDelayed(this, 70);
                    }
                };
                handler.postDelayed(rep[0], 420);
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                if (rep[0] != null) handler.removeCallbacks(rep[0]);
            }
            return false;
        });
    }

    private View cursorPanel() {
        android.view.inputmethod.ExtractedText et = extracted();
        boolean hasSelection = et != null && et.selectionEnd > et.selectionStart;
        boolean hasText = et != null && et.text != null && et.text.length() > 0;
        boolean hasClip = false;
        try {
            hasClip = clipboard != null && clipboard.hasPrimaryClip()
                    && clipboard.getPrimaryClip() != null
                    && clipboard.getPrimaryClip().getItemCount() > 0;
        } catch (Exception ignored) { }
        if (!Store.clips(this).isEmpty()) hasClip = true;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(4), dp(8), dp(6));

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        // Columna izquierda alta: <
        View left = editCell(null, Icons.Kind.CHEVRON_LEFT, true, () -> cursorMove(-1, false));
        left.setContentDescription("Cursor a la izquierda");
        repeatOnHold(left, () -> cursorMove(-1, false));
        LinearLayout.LayoutParams lpLeft = new LinearLayout.LayoutParams(0, -1, 1f);
        lpLeft.setMargins(dp(4), dp(4), dp(4), dp(4));
        left.setLayoutParams(lpLeft);
        grid.addView(left);
        // Centro: ^ / Seleccionar / v
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        View up = editCell(null, Icons.Kind.CHEVRON_UP, true, () -> cursorMove(-1, true));
        up.setContentDescription("Cursor arriba");
        repeatOnHold(up, () -> cursorMove(-1, true));
        center.addView(up, editCellLp());
        View select = editCell(selectMode ? "Seleccionando" : "Seleccionar", null, hasText, () -> {
            selectMode = !selectMode;
            android.view.inputmethod.ExtractedText cur = extracted();
            selAnchor = selectMode && cur != null ? cur.selectionStart : -1;
            render();
        });
        center.addView(select, editCellLp());
        View down = editCell(null, Icons.Kind.CHEVRON_DOWN, true, () -> cursorMove(1, true));
        down.setContentDescription("Cursor abajo");
        repeatOnHold(down, () -> cursorMove(1, true));
        center.addView(down, editCellLp());
        grid.addView(center, new LinearLayout.LayoutParams(0, -1, 1f));
        // Columna alta: >
        View right = editCell(null, Icons.Kind.CHEVRON_RIGHT, true, () -> cursorMove(1, false));
        right.setContentDescription("Cursor a la derecha");
        repeatOnHold(right, () -> cursorMove(1, false));
        LinearLayout.LayoutParams lpRight = new LinearLayout.LayoutParams(0, -1, 1f);
        lpRight.setMargins(dp(4), dp(4), dp(4), dp(4));
        right.setLayoutParams(lpRight);
        grid.addView(right);
        // Derecha: Seleccionar todo (o Cortar si hay selección) / Copiar / Pegar
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        if (hasSelection) {
            actions.addView(editCell("Cortar", null, true, () -> {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.performContextMenuAction(android.R.id.cut);
                selectMode = false; selAnchor = -1;
                render();
            }), editCellLp());
        } else {
            actions.addView(editCell("Seleccionar todo", null, hasText, () -> {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.performContextMenuAction(android.R.id.selectAll);
                render();
            }), editCellLp());
        }
        actions.addView(editCell("Copiar", null, hasSelection, () -> {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.performContextMenuAction(android.R.id.copy);
            render();
        }), editCellLp());
        boolean canPaste = hasClip;
        actions.addView(editCell("Pegar", null, canPaste, () -> {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.performContextMenuAction(android.R.id.paste);
            render();
        }), editCellLp());
        grid.addView(actions, new LinearLayout.LayoutParams(0, -1, 1f));
        box.addView(grid, new LinearLayout.LayoutParams(-1, 0, 3.4f));

        // Abajo: |< inicio · >| final · borrar
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        View home = editCell(null, Icons.Kind.HOME_CURSOR, true, () -> {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.setSelection(0, 0);
            selectMode = false; selAnchor = -1;
        });
        home.setContentDescription("Ir al inicio");
        LinearLayout.LayoutParams lpHome = new LinearLayout.LayoutParams(0, -1, 1.55f);
        lpHome.setMargins(dp(4), dp(4), dp(4), dp(4));
        home.setLayoutParams(lpHome);
        bottom.addView(home);
        View end = editCell(null, Icons.Kind.END_CURSOR, true, () -> {
            InputConnection ic = getCurrentInputConnection();
            android.view.inputmethod.ExtractedText cur = extracted();
            if (ic != null && cur != null && cur.text != null)
                ic.setSelection(cur.text.length(), cur.text.length());
            selectMode = false; selAnchor = -1;
        });
        end.setContentDescription("Ir al final");
        LinearLayout.LayoutParams lpEnd = new LinearLayout.LayoutParams(0, -1, 1.55f);
        lpEnd.setMargins(dp(4), dp(4), dp(4), dp(4));
        end.setLayoutParams(lpEnd);
        bottom.addView(end);
        FrameLayout del = deleteKey(1f);
        LinearLayout.LayoutParams lpDel = new LinearLayout.LayoutParams(0, -1, 1f);
        lpDel.setMargins(dp(4), dp(4), dp(4), dp(4));
        del.setLayoutParams(lpDel);
        bottom.addView(del);
        box.addView(bottom, new LinearLayout.LayoutParams(-1, 0, 1f));
        return box;
    }

    private LinearLayout.LayoutParams editCellLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1f);
        p.setMargins(dp(4), dp(4), dp(4), dp(4));
        return p;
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
    /** Emojis familiar video 2: Buscar, Fusión de emojis >, Emoji reciente
     *  7 columnas, categorías con título al hacer scroll, barra inferior
     *  ABC · emoji · GIF · pegatina · :-) · borrar. */
    private View emojiPanel() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(10), dp(6), dp(10), dp(4));
        // Buscar
        LinearLayout search = new LinearLayout(this);
        search.setOrientation(LinearLayout.HORIZONTAL);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setBackground(theme.keyBg(theme.keyFill, theme.keyPressed, 999, this));
        search.setPadding(dp(18), 0, dp(18), 0);
        search.setClickable(true);
        search.setContentDescription("Buscar emojis");
        Icons.IconView si = new Icons.IconView(this, Icons.Kind.SEARCH, theme.iconMuted);
        si.setColors(theme.iconMuted, theme.primary);
        search.addView(si, new LinearLayout.LayoutParams(dp(26), dp(26)));
        TextView st = new TextView(this);
        st.setText(fusionMode ? (fusionFirst == null
                ? "Fusión: toca el primer emoji" : "Fusión: toca el segundo emoji")
                : "  Buscar");
        st.setTextColor(theme.onSurfaceVariant);
        st.setTextSize(17);
        search.addView(st, new LinearLayout.LayoutParams(0, -1, 1f));
        search.setOnClickListener(v -> {
            buzz(v); emojiSearch = true; layout = Layout.LETTERS;
            currentWord.setLength(0); render();
        });
        shell.addView(search, new LinearLayout.LayoutParams(-1, dp(48)));
        if (emojiTab != 3) {
            HorizontalScrollView catScroll = new HorizontalScrollView(this);
            catScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout cats = new LinearLayout(this);
            cats.setOrientation(LinearLayout.HORIZONTAL);
            cats.setGravity(Gravity.CENTER_VERTICAL);
            String[] catIcons = {"🕐", "😀", "👋", "🐶", "🍕", "⚽", "💡", "🔣"};
            String[] catNames = {"Recientes", "Emoticonos y emociones", "Personas",
                    "Animales", "Comida", "Actividades", "Objetos", "Símbolos"};
            for (int i = 0; i < catIcons.length; i++) {
                final int ci = i;
                Button cb = key(catIcons[i], 1, ci == emojiCat ? theme.chipActive : 0x00000000,
                        theme.keyPressed, theme.onSurface, 20, 999);
                cb.setContentDescription("Categoría " + catNames[i]);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(52), dp(42));
                clp.setMargins(dp(2), dp(2), dp(2), dp(2));
                cb.setLayoutParams(clp);
                cb.setOnClickListener(v -> { buzz(v); emojiCat = ci; render(); });
                cats.addView(cb);
            }
            catScroll.addView(cats);
            shell.addView(catScroll, new LinearLayout.LayoutParams(-1, dp(48)));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        if (emojiTab == 3) {
            String[][] kaoCats = Lexicon.KAOMOJI_CATS;
            for (String[] kc : kaoCats) {
                col.addView(emojiSectionTitle(kc[0]));
                col.addView(emojiGrid(kc[1], 4, true));
            }
        } else {
            col.addView(emojiSectionTitle("Fusión de emojis"));
            LinearLayout fusion = new LinearLayout(this);
            fusion.setOrientation(LinearLayout.HORIZONTAL);
            fusion.setGravity(Gravity.CENTER_VERTICAL);
            java.util.List<String> comboList = Lexicon.fusionCombos();
            String[] combos = comboList.subList(0, Math.min(5, comboList.size()))
                    .toArray(new String[0]);
            for (String c : combos) {
                Button b = key(c, 1, theme.chipFill, theme.keyPressed, theme.onSurface, 22, 16);
                b.setContentDescription("Fusión " + c);
                b.setOnClickListener(v -> {
                    buzz(v); Store.addRecentEmoji(this, c);
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(c, 1);
                });
                LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, dp(56), 1f);
                fp.setMargins(dp(3), dp(3), dp(3), dp(3));
                b.setLayoutParams(fp);
                fusion.addView(b);
            }
            Button more = key("›", 0.6f, theme.keyFill, theme.keyPressed, theme.onSurface, 28, 999);
            more.setContentDescription("Crear fusión de dos emojis");
            more.setOnClickListener(v -> {
                buzz(v); fusionMode = true; fusionFirst = null; render();
                toast("Toca dos emojis para fusionarlos");
            });
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, dp(56), 0.6f);
            mp.setMargins(dp(3), dp(3), dp(3), dp(3));
            more.setLayoutParams(mp);
            fusion.addView(more);
            col.addView(fusion);
            java.util.List<String> recent = Store.recentEmojis(this);
            String[][] cats = Lexicon.emojiCats();
            if (emojiCat == 0) {
                col.addView(emojiSectionTitle("Emoji reciente"));
                col.addView(emojiGrid(recent.isEmpty()
                        ? "⚠️ 🌹 ✌️ 😳 😂 😀 ❤️ 🔥 👍 🎉 😎 🤔 🙏 💪 ⭐ ✨ 💯 🚀 💡 😍 😴"
                        : String.join(" ", recent), 7, false));
                // Y la primera categoría completa debajo, sin construir
                // las 8 a la vez (scroll suave, sin tirones).
                col.addView(emojiSectionTitle(cats[0][0]));
                col.addView(emojiGrid(cats[0][1], 7, false));
            } else {
                int idx = Math.min(emojiCat - 1, cats.length - 1);
                col.addView(emojiSectionTitle(cats[idx][0]));
                col.addView(emojiGrid(cats[idx][1], 7, false));
            }
        }
        scroll.addView(col);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        shell.addView(emojiTabBar(emojiTab == 3 ? 3 : 0));
        return shell;
    }

    private TextView emojiSectionTitle(String title) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(theme.onSurfaceVariant);
        t.setTextSize(14);
        t.setPadding(dp(6), dp(12), dp(6), dp(4));
        return t;
    }

    private GridLayout emojiGrid(String items, int cols, boolean kaomoji) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(cols);
        for (String e : items.split(" ")) {
            if (e.isEmpty()) continue;
            Button b = key(e, 1, 0x00000000, theme.chipActive, theme.onSurface,
                    kaomoji ? 15 : 26, 14);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.height = dp(52);
            gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(1), dp(1), dp(1), dp(1));
            b.setLayoutParams(gp);
            b.setContentDescription("Emoji " + e);
            b.setOnClickListener(v -> {
                buzz(v);
                if (fusionMode) {
                    if (fusionFirst == null) { fusionFirst = e; render(); return; }
                    String fused = fusionFirst + e;
                    fusionMode = false; fusionFirst = null;
                    Store.addRecentEmoji(this, fused);
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(fused, 1);
                    toast("Fusión local creada");
                    render();
                    return;
                }
                Store.addRecentEmoji(this, e);
                if (canLearn()) {
                    Store.model(this).learnEmoji(previousWord, e, System.currentTimeMillis());
                    Store.saveModel(this);
                }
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
        return grid;
    }

    /** Barra inferior familiar: ABC · emoji · GIF · pegatina · :-) · borrar. */
    private View emojiTabBar(int active) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Button abc = key("ABC", 1.1f, theme.keySpecial, theme.keySpecialPressed,
                theme.onSurface, 15, 14);
        abc.setContentDescription("Volver a letras");
        abc.setOnClickListener(v -> { buzz(v); layout = Layout.LETTERS; render(); });
        bar.addView(abc);
        bar.addView(tabCell(Icons.Kind.EMOJI, null, active == 0, "Emojis", () -> {
            emojiTab = 0; layout = Layout.EMOJI; render();
        }));
        bar.addView(tabCell(null, "GIF", active == 1, "GIF locales", () -> {
            layout = Layout.GIF; render();
        }));
        bar.addView(tabCell(Icons.Kind.STICKER, null, active == 2, "Pegatinas", () -> {
            layout = Layout.STICKER; render();
        }));
        bar.addView(tabCell(null, ":-)", active == 3, "Kaomoji", () -> {
            emojiTab = 3; layout = Layout.EMOJI; render();
        }));
        bar.addView(deleteKey(1.1f));
        return bar;
    }

    private View tabCell(Icons.Kind kind, String text, boolean active, String desc,
                         Runnable action) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, dp(52), 1f));
        cell.setContentDescription(desc);
        cell.setClickable(true);
        cell.setFocusable(true);
        FrameLayout pill = new FrameLayout(this);
        if (active) pill.setBackground(theme.keyBg(theme.chipActive, theme.keyPressed, 999, this));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(dp(64), dp(44), Gravity.CENTER);
        cell.addView(pill, pp);
        if (kind != null) {
            Icons.IconView icon = new Icons.IconView(this, kind,
                    active ? theme.primary : theme.iconTint);
            icon.setColors(active ? theme.primary : theme.iconTint, theme.primary);
            pill.addView(icon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        } else {
            TextView t = new TextView(this);
            t.setText(text);
            t.setTextColor(active ? theme.primary : theme.iconTint);
            t.setTextSize(16);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            pill.addView(t, new FrameLayout.LayoutParams(-1, -1));
        }
        cell.setOnClickListener(v -> { buzz(v); action.run(); });
        return cell;
    }

    // ---------------- Portapapeles estilo captura ----------------
    private void openClipboard() {
        clipEditMode = false;
        clipSelectMode = false;
        clipAddMode = false;
        clipSelected.clear();
        clipActionText = null;
        layout = Layout.CLIPBOARD;
        render();
    }

    private void closeClipboard() {
        if (clipAddMode) { clipAddMode = false; noteBuffer.setLength(0); render(); return; }
        if (clipSelectMode) {
            clipSelectMode = false; clipSelected.clear(); render(); return;
        }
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
        circle.addView(icon, new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER);
        cell.addView(circle, cp);
        circle.setOnClickListener(v -> { buzz(v); action.run(); });
        return cell;
    }

    /** Cabecera captura/video en el hueco de la barra, misma altura. */
    private void buildClipboardHeader() {
        toolbarBox.setPadding(dp(6), 0, dp(6), 0);
        if (clipAddMode) {
            toolbarBox.addView(circleButton(Icons.Kind.BACK, "Cancelar nota", false,
                    theme.iconTint, this::closeClipboard));
            TextView field = new TextView(this);
            field.setText(noteBuffer.length() == 0 ? "Escribe tu nota fijada…"
                    : noteBuffer.toString() + "│");
            field.setTextColor(noteBuffer.length() == 0
                    ? theme.onSurfaceVariant : theme.onSurface);
            field.setTextSize(18);
            field.setMaxLines(1);
            field.setEllipsize(android.text.TextUtils.TruncateAt.START);
            field.setGravity(Gravity.CENTER_VERTICAL);
            field.setBackground(theme.rounded(theme.keyFill, 999, this));
            field.setPadding(dp(18), 0, dp(18), 0);
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, dp(52), 1f);
            fp.gravity = Gravity.CENTER_VERTICAL;
            toolbarBox.addView(field, fp);
            toolbarBox.addView(circleButton(Icons.Kind.CHECK, "Guardar nota fijada", true,
                    theme.primary, this::saveNoteClip));
            return;
        }
        if (clipSelectMode) {
            toolbarBox.addView(circleButton(Icons.Kind.CLOSE, "Salir de seleccionar", false,
                    theme.iconTint, this::closeClipboard));
            TextView title = new TextView(this);
            title.setText(clipSelected.isEmpty() ? "Seleccionar elementos"
                    : "Elementos seleccionados");
            title.setTextColor(theme.onSurface);
            title.setTextSize(20);
            title.setMaxLines(1);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setGravity(Gravity.CENTER_VERTICAL);
            toolbarBox.addView(title, new LinearLayout.LayoutParams(0, -1, 1f));
            toolbarBox.addView(circleButton(Icons.Kind.TRASH, "Borrar seleccionados", false,
                    clipSelected.isEmpty() ? theme.iconMuted : theme.iconTint, () -> {
                        if (clipSelected.isEmpty()) return;
                        List<Store.Clip> list = Store.clips(this);
                        list.removeIf(c -> clipSelected.contains(c.text));
                        Store.saveClips(this, list);
                        clipSelected.clear();
                        render();
                    }));
            toolbarBox.addView(circleButton(Icons.Kind.PIN, "Fijar o desfijar seleccionados",
                    false, clipSelected.isEmpty() ? theme.iconMuted : theme.iconTint, () -> {
                        if (clipSelected.isEmpty()) return;
                        List<Store.Clip> next = new ArrayList<>();
                        for (Store.Clip c : Store.clips(this))
                            next.add(clipSelected.contains(c.text)
                                    ? new Store.Clip(c.text, !c.pinned, c.time) : c);
                        Store.saveClips(this, next);
                        clipSelected.clear();
                        render();
                    }));
            if (clipSelected.isEmpty()) {
                toolbarBox.addView(circleButton(Icons.Kind.PLUS, "Añadir elemento manual", false,
                        theme.iconTint, () -> {
                            clipAddMode = true;
                            noteBuffer.setLength(0);
                            currentWord.setLength(0);
                            render();
                        }));
            } else {
                FrameLayout checkCell = new FrameLayout(this);
                checkCell.setLayoutParams(new LinearLayout.LayoutParams(dp(56), -1));
                FrameLayout blue = new FrameLayout(this);
                blue.setBackground(theme.keyBg(theme.enterFill, theme.enterPressed, 999, this));
                blue.setContentDescription("Confirmar selección");
                blue.setClickable(true);
                Icons.IconView check = new Icons.IconView(this, Icons.Kind.CHECK, 0xffffffff);
                check.setColors(0xffffffff, 0xffffffff);
                blue.addView(check, new FrameLayout.LayoutParams(dp(27), dp(27), Gravity.CENTER));
                blue.setOnClickListener(v -> { buzz(v); closeClipboard(); });
                checkCell.addView(blue, new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER));
                toolbarBox.addView(checkCell);
            }
            return;
        }
        toolbarBox.addView(circleButton(Icons.Kind.BACK, "Volver al teclado", false,
                theme.iconTint, this::closeClipboard));
        TextView title = new TextView(this);
        title.setText("Portapapeles");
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
        toolbarBox.addView(circleButton(Icons.Kind.PENCIL, "Seleccionar elementos",
                false, theme.iconTint, () -> {
                    clipSelectMode = true;
                    clipSelected.clear();
                    clipActionText = null;
                    render();
                }));
    }

    private void saveNoteClip() {
        String note = noteBuffer.toString().trim();
        if (note.isEmpty()) { toast("Escribe algo primero"); return; }
        List<Store.Clip> list = Store.clips(this);
        list.removeIf(c -> c.text.equals(note));
        list.add(0, new Store.Clip(note, true, System.currentTimeMillis()));
        Store.saveClips(this, list);
        clipAddMode = false;
        noteBuffer.setLength(0);
        toast("Nota fijada");
        render();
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
        LinearLayout sections = new LinearLayout(this);
        sections.setOrientation(LinearLayout.VERTICAL);
        sections.setPadding(dp(6), dp(2), dp(6), dp(8));
        List<Store.Clip> recent = new ArrayList<>(), pinned = new ArrayList<>();
        for (Store.Clip c : clips) (c.pinned ? pinned : recent).add(c);
        if (!recent.isEmpty()) {
            sections.addView(clipSectionTitle("Reciente"));
            sections.addView(clipGrid(recent));
        }
        if (!pinned.isEmpty()) {
            sections.addView(clipSectionTitle("Fijado"));
            sections.addView(clipGrid(pinned));
        }
        scroll.addView(sections);
        return scroll;
    }

    private TextView clipSectionTitle(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(theme.onSurfaceVariant);
        t.setTextSize(15);
        t.setPadding(dp(8), dp(10), dp(8), dp(2));
        return t;
    }
    private GridLayout clipGrid(List<Store.Clip> clips) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        for (Store.Clip clip : clips) grid.addView(clipCard(clip));
        return grid;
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
        Icons.Kind clipKind = Store.isLocationClip(clip.text) ? Icons.Kind.MAP_PIN
                : Store.isEmailClip(clip.text) ? Icons.Kind.MAIL
                : Store.isPhoneClip(clip.text) ? Icons.Kind.PHONE
                : Store.isUrlClip(clip.text) ? Icons.Kind.LINK : null;
        if (clipKind != null) {
            Icons.IconView link = new Icons.IconView(this, clipKind, theme.iconTint);
            link.setColors(theme.iconTint, theme.primary);
            top.addView(link, new LinearLayout.LayoutParams(dp(23), dp(23)));
        }
        View spacer = new View(this);
        top.addView(spacer, new LinearLayout.LayoutParams(0, dp(20), 1f));
        if (clipSelectMode) {
            boolean sel = clipSelected.contains(clip.text);
            FrameLayout circle = new FrameLayout(this);
            circle.setBackground(theme.keyBg(sel ? theme.enterFill : theme.chipFill,
                    theme.keyPressed, 999, this));
            circle.setContentDescription(sel ? "Seleccionado" : "Seleccionar");
            if (sel) {
                Icons.IconView check = new Icons.IconView(this, Icons.Kind.CHECK, 0xffffffff);
                check.setColors(0xffffffff, 0xffffffff);
                circle.addView(check, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            }
            top.addView(circle, new LinearLayout.LayoutParams(dp(30), dp(30)));
        } else if (clip.pinned && !actions) {
            Icons.IconView pin = new Icons.IconView(this, Icons.Kind.PIN, theme.primary);
            pin.setColors(theme.primary, theme.primary);
            pin.setContentDescription("Fijado");
            top.addView(pin, new LinearLayout.LayoutParams(dp(22), dp(22)));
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
            if (clipSelectMode) {
                if (!clipSelected.remove(clip.text)) clipSelected.add(clip.text);
                render();
                return;
            }
            if (actions && !clipEditMode) { clipActionText = null; render(); return; }
            if (clipEditMode) return;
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
        f.addView(icon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        f.setOnClickListener(v -> { buzz(v); action.run(); });
        return f;
    }

    private void pasteClip(String text) {
        clipEditMode = false;
        clipSelectMode = false;
        clipSelected.clear();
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
        // Como Gboard: al entrar, minúsculas (no hereda la mayúscula
        // automática del campo de la app).
        shift = false; capsLock = false;
        setKbLang(translatePair().split("-")[0]);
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
        headerBox.setPadding(dp(10), dp(6), dp(10), dp(2));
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
        langRow.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 0.55f));
        langRow.addView(langPill(pair[0], 1));
        FrameLayout swap = new FrameLayout(this);
        swap.setContentDescription("Intercambiar idiomas");
        swap.setClickable(true);
        swap.setFocusable(true);
        swap.setLayoutParams(new LinearLayout.LayoutParams(dp(46), -1));
        Icons.IconView swapIcon = new Icons.IconView(this, Icons.Kind.SWAP, theme.iconTint);
        swapIcon.setColors(theme.iconTint, theme.primary);
        swap.addView(swapIcon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        swap.setOnClickListener(v -> { buzz(v); swapLanguages(); });
        langRow.addView(swap);
        langRow.addView(langPill(pair[1], 2));
        langRow.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1.15f));
        headerBox.addView(langRow, new LinearLayout.LayoutParams(-1, 0, 0.92f));

        // Campo píldora translúcida con borde azul: entrada + resultado vivo.
        LinearLayout field = new LinearLayout(this);
        field.setOrientation(LinearLayout.VERTICAL);
        field.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable bg =
                theme.rounded(theme.keyFill, 999, this);
        bg.setStroke(dp(2), theme.enterFill);
        field.setBackground(bg);
        field.setPadding(dp(22), dp(2), dp(22), dp(2));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, 0, 1.08f);
        fp.setMargins(dp(2), dp(3), dp(2), dp(3));
        field.setLayoutParams(fp);
        translateInputView = new TextView(this);
        translateInputView.setTextSize(20);
        translateInputView.setGravity(Gravity.CENTER_VERTICAL);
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
        // En modo English las píldoras dicen English / Spanish (video).
        String shown = "en".equals(translatePair().split("-")[0])
                ? ("en".equals(code) ? "English" : "es".equals(code) ? "Spanish" : Brain.langName(code))
                : Brain.langName(code);
        Button b = key(shown, 1, theme.keyFill, theme.keyPressed,
                theme.onSurface, 18, 999);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(122), dp(42));
        lp.gravity = Gravity.CENTER_VERTICAL;
        b.setLayoutParams(lp);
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
        setKbLang(normalized.split("-")[0]);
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
        setKbLang(swapped.split("-")[0]);
        translateBuffer.setLength(0);
        translateBuffer.append(out);
        currentWord.setLength(0);
        shift = false; capsLock = false;
        translateNotice = "";
        render();
    }

    /** Entrada con cursor y traducción en vivo, sin reconstruir la cabecera. */
    private void updateTranslateTexts() {
        if (translateInputView == null || translateResultView == null) return;
        String in = translateBuffer.toString();
        if (in.isEmpty()) {
            translateInputView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            android.text.SpannableString ph = new android.text.SpannableString(
                    "│" + Brain.translatePlaceholder(translatePair().split("-")[0]));
            ph.setSpan(new android.text.style.ForegroundColorSpan(0xffff8a80),
                    0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            translateInputView.setText(ph);
            translateInputView.setTextColor(theme.onSurfaceVariant);
        } else {
            translateInputView.setEllipsize(android.text.TextUtils.TruncateAt.START);
            translateInputView.setText(in + "│");
            translateInputView.setTextColor(theme.onSurface);
        }
        translateResultView.setVisibility(View.VISIBLE);
        if (!translateNotice.isEmpty() && in.isEmpty()) {
            translateResultView.setText(translateNotice);
            translateResultView.setTextColor(theme.tertiary);
        } else if (in.trim().isEmpty()) {
            // Gboard: campo limpio, solo placeholder con cursor.
            translateResultView.setText("");
            translateResultView.setVisibility(View.GONE);
        } else {
            String out = Brain.translate(in, translatePair());
            translateResultView.setText("→ " + out);
            translateResultView.setTextColor(theme.secondary);
        }
    }

    private void replaceTranslateWord(String word) {
        if (!shift && !capsLock && !word.isEmpty())
            word = Character.toLowerCase(word.charAt(0)) + word.substring(1);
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

    // ---------------- Voz familiar Gboard (video 2) ----------------
    private String voiceLang() {
        return Store.prefs(this).getString("voice_lang", "es");
    }

    private FrameLayout micBadge(boolean blue) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(new LinearLayout.LayoutParams(dp(64), -1));
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(theme.keyBg(blue ? theme.enterFill : theme.keyFill,
                theme.keyPressed, 999, this));
        circle.setContentDescription(listening ? "Pausar dictado" : "Reanudar dictado");
        circle.setClickable(true);
        circle.setFocusable(true);
        Icons.IconView mic = new Icons.IconView(this, Icons.Kind.MIC,
                blue ? 0xffffffff : theme.iconTint);
        mic.setColors(blue ? 0xffffffff : theme.iconTint, theme.primary);
        circle.addView(mic, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        TextView badge = new TextView(this);
        badge.setText("us".equals(voiceLang()) ? "US" : "ES");
        badge.setTextColor(0xffffffff);
        badge.setTextSize(9);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(theme.rounded(theme.chipActive, 999, this));
        badge.setPadding(dp(4), dp(1), dp(4), dp(1));
        circle.addView(badge, new FrameLayout.LayoutParams(-2, -2,
                Gravity.END | Gravity.TOP));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(50), dp(50),
                Gravity.CENTER);
        cell.addView(circle, cp);
        circle.setOnClickListener(v -> { buzz(v); toggleVoice(); });
        circle.setOnLongClickListener(v -> {
            buzz(v); voiceMenu = true; render(); return true;
        });
        return cell;
    }

    /** Barra: ← círculo · Habla ahora/Escuchando... · chevrones abajo · mic ES. */
    private void buildVoiceBar() {
        toolbarBox.setPadding(dp(6), 0, dp(6), 0);
        toolbarBox.addView(circleButton(Icons.Kind.BACK, "Salir de voz", false,
                theme.iconTint, this::exitVoice));
        TextView status = new TextView(this);
        status.setText(voiceStatus);
        status.setTextColor(theme.onSurface);
        status.setTextSize(19);
        status.setGravity(Gravity.CENTER);
        status.setContentDescription(voiceStatus + ". Toque largo para más opciones");
        status.setOnLongClickListener(v -> {
            buzz(v); voiceMenu = true; render(); return true;
        });
        toolbarBox.addView(status, new LinearLayout.LayoutParams(0, -1, 1f));
        toolbarBox.addView(circleButton(Icons.Kind.CHEVRONS_DOWN,
                "Colapsar a píldora de voz", false, theme.iconTint, () -> {
                    voiceUi = 2; render();
                }));
        toolbarBox.addView(micBadge(true));
    }

    /** Píldora flotante inferior: ES · teclado · Escuchando... · borrar · mic ES. */
    private View voicePill() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(theme.keyBg(theme.surfaceLow, theme.keyPressed, 999, this));
        pill.setPadding(dp(10), dp(6), dp(6), dp(6));
        TextView lang = new TextView(this);
        lang.setText("us".equals(voiceLang()) ? "US" : "ES");
        lang.setTextColor(theme.onSurface);
        lang.setTextSize(16);
        lang.setTypeface(Typeface.DEFAULT_BOLD);
        lang.setGravity(Gravity.CENTER);
        lang.setBackground(theme.rounded(theme.keyFill, 999, this));
        lang.setContentDescription("Idioma de voz. Toque largo para opciones");
        lang.setOnLongClickListener(v -> {
            buzz(v); voiceMenu = true; render(); return true;
        });
        pill.addView(lang, new LinearLayout.LayoutParams(dp(52), dp(52)));
        FrameLayout kb = new FrameLayout(this);
        kb.setContentDescription("Mostrar teclado completo");
        kb.setClickable(true);
        Icons.IconView kbIcon = new Icons.IconView(this, Icons.Kind.KEYBOARD, theme.iconTint);
        kbIcon.setColors(theme.iconTint, theme.primary);
        kb.addView(kbIcon, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        kb.setOnClickListener(v -> { buzz(v); voiceUi = 1; render(); });
        pill.addView(kb, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView status = new TextView(this);
        status.setText(voiceStatus);
        status.setTextColor(theme.onSurface);
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setOnLongClickListener(v -> {
            buzz(v); voiceMenu = true; render(); return true;
        });
        pill.addView(status, new LinearLayout.LayoutParams(0, -1, 1f));
        FrameLayout del = deleteKey(0f);
        del.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
        pill.addView(del);
        pill.addView(micBadge(true));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, dp(76),
                Gravity.BOTTOM);
        pp.setMargins(dp(10), 0, dp(10), dp(12));
        wrap.addView(pill, pp);
        return wrap;
    }

    /** Menú contextual video 2: mostrar… + ES Español (España) ✓ / US English. */
    private View voiceContextMenu() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(8), dp(14), dp(8));
        Object[][] rows = {
            {Icons.Kind.CLIPBOARD, "Mostrar portapapeles", (Runnable) () -> {
                voiceMenu = false; voiceUi = 0; stopVoice(); openClipboard(); }},
            {Icons.Kind.TRANSLATE, "Mostrar traductor", (Runnable) () -> {
                voiceMenu = false; voiceUi = 0; stopVoice(); openTranslator(); }},
            {Icons.Kind.EMOJI, "Mostrar teclado de emojis", (Runnable) () -> {
                voiceMenu = false; voiceUi = 0; stopVoice();
                emojiTab = 0; layout = Layout.EMOJI; render(); }},
            {Icons.Kind.KEYBOARD, "Mostrar teclado de símbolos", (Runnable) () -> {
                voiceMenu = false; voiceUi = 0; stopVoice();
                layout = Layout.SYMBOLS; render(); }},
            {Icons.Kind.GRID, "Cambiar a barra de herramientas", (Runnable) () -> {
                voiceMenu = false; exitVoice(); }},
        };
        for (Object[] r : rows) box.addView(contextRow((Icons.Kind) r[0], (String) r[1],
                null, false, (Runnable) r[2]), menuRowLp());
        View sep = new View(this);
        sep.setBackgroundColor(theme.outlineVariant);
        box.addView(sep, new LinearLayout.LayoutParams(-1, dp(1)));
        boolean es = !"us".equals(voiceLang());
        box.addView(contextRow(null, "ES   Español (España)", es, true, () -> {
            Store.prefs(this).edit().putString("voice_lang", "es")
                    .putString("kb_lang", "es").apply();
            voiceMenu = false; restartVoiceIfNeeded(); render();
        }), menuRowLp());
        box.addView(contextRow(null, "US   English (US)", !es, true, () -> {
            Store.prefs(this).edit().putString("voice_lang", "us")
                    .putString("kb_lang", "en").apply();
            voiceMenu = false; restartVoiceIfNeeded(); render();
        }), menuRowLp());
        return box;
    }

    private View contextRow(Icons.Kind kind, String text, Boolean checked,
                            boolean langRow, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(theme.keyBg(theme.surfaceLow, theme.keyPressed, 16, this));
        row.setPadding(dp(18), 0, dp(14), 0);
        row.setClickable(true);
        row.setContentDescription(text);
        if (kind != null) {
            Icons.IconView icon = new Icons.IconView(this, kind, theme.iconTint);
            icon.setColors(theme.iconTint, theme.primary);
            row.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));
        }
        TextView t = new TextView(this);
        t.setText((kind != null ? "   " : "") + text);
        t.setTextColor(langRow && Boolean.TRUE.equals(checked)
                ? theme.primary : theme.onSurface);
        t.setTextSize(18);
        t.setMaxLines(1);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (Boolean.TRUE.equals(checked)) {
            Icons.IconView check = new Icons.IconView(this, Icons.Kind.CHECK, theme.primary);
            check.setColors(theme.primary, theme.primary);
            row.addView(check, new LinearLayout.LayoutParams(dp(26), dp(26)));
        }
        row.setOnClickListener(v -> { buzz(v); action.run(); });
        return row;
    }

    private void exitVoice() {
        stopVoice();
        voiceUi = 0;
        voiceMenu = false;
        voiceStatus = "Habla ahora";
        layout = Layout.LETTERS;
        render();
    }

    private void restartVoiceIfNeeded() {
        if (voiceUi != 0 && listening) {
            stopVoice();
            handler.postDelayed(this::toggleVoice, 250);
        }
    }

    private void shareKeyboard() {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, "Teclado DevCenterX");
            send.putExtra(Intent.EXTRA_TEXT,
                    "Teclado DevCenterX: Matrix, todo local y sin internet. "
                    + "https://github.com/DevCenterX/DevCenterX-Keyboard");
            Intent chooser = Intent.createChooser(send, "Compartir Teclado DevCenterX");
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(chooser);
        } catch (Exception e) {
            toast("No se pudo compartir");
        }
    }

    private void pushUndo(String text, boolean wasDelete) {
        if (text == null || text.isEmpty() || passwordField) return;
        undoStack.push(new String[]{text, wasDelete ? "1" : "0"});
        while (undoStack.size() > 20) undoStack.removeLast();
        undoText = text; undoWasDelete = wasDelete;
    }
    private void undoLast() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || undoStack.isEmpty()) { toast("Nada que deshacer"); return; }
        String[] last = undoStack.pop();
        if ("1".equals(last[1])) ic.commitText(last[0], 1);
        else ic.deleteSurroundingText(last[0].length(), 0);
        toast("Deshecho");
        undoText = undoStack.isEmpty() ? "" : undoStack.peek()[0];
        layout = Layout.LETTERS;
        render();
    }

    // ---------------- Voz ----------------
    private void toggleVoice() {
        if (passwordField) { toast("Voz desactivada en contraseñas"); return; }
        if (listening) {
            stopVoice();
            voiceStatus = "Pausado";
            render();
            return;
        }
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
                @Override public void onReadyForSpeech(Bundle p) {
                    voiceStatus = "Escuchando...";
                    render();
                }
                @Override public void onBeginningOfSpeech() {
                    voiceStatus = "Escuchando...";
                }
                @Override public void onRmsChanged(float v) { }
                @Override public void onBufferReceived(byte[] b) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onError(int error) {
                    listening = false;
                    voiceStatus = error == SpeechRecognizer.ERROR_NO_MATCH
                            || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                            ? "Habla ahora" : "Toca el micrófono para seguir";
                    render();
                }
                @Override public void onResults(Bundle results) {
                    listening = false;
                    voiceStatus = "Escuchando...";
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
                            if (canLearn()) {
                                for (String w : spoken.split("\\s+")) {
                                    learnWord(w.toLowerCase(Locale.ROOT), false);
                                    advanceContext(w.toLowerCase(Locale.ROOT));
                                }
                            }
                        }
                    }
                    render();
                    // Dictado continuo familiar: sigue escuchando en la píldora/barra.
                    if (voiceUi != 0) handler.postDelayed(() -> {
                        if (voiceUi != 0 && !listening) toggleVoice();
                    }, 350);
                }
                @Override public void onPartialResults(Bundle p) { }
                @Override public void onEvent(int t, Bundle p) { }
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                "us".equals(voiceLang()) ? "en-US" : "es-ES");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        if (voiceUi == 0) voiceUi = 1;
        voiceStatus = "Habla ahora";
        try {
            recognizer.startListening(intent);
            listening = true;
        } catch (Exception e) {
            listening = false;
            voiceStatus = "Toca el micrófono para seguir";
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
        // Sonido agradable y bajito, ajustable/apagable.
        if (Store.bool(this, "sound", false)) {
            try {
                AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                String sl = Store.prefs(this).getString("sound_level", "normal");
                float vol = "suave".equals(sl) ? 0.15f : "fuerte".equals(sl) ? 0.6f : 0.32f;
                if (am != null) am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, vol);
            } catch (Exception ignored) { }
        }
        if (!Store.bool(this, "vibration", true)) return;
        // Háptica fina: pulso corto con amplitud según nivel, sin zumbido largo.
        String vl = Store.prefs(this).getString("vib_level", "normal");
        int amp = "suave".equals(vl) ? 45 : "fuerte".equals(vl) ? 170 : 95;
        long ms = "suave".equals(vl) ? 5 : "fuerte".equals(vl) ? 14 : 8;
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator())
                vib.vibrate(VibrationEffect.createOneShot(ms, amp));
            else v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        } catch (Exception ignored) {
            try { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); }
            catch (Exception ignored2) { }
        }
    }
    /** Enter/check satisfactorio: pulso un poco más presente, sutil. */
    private void buzzConfirm(View v) {
        buzz(v);
        if (!Store.bool(this, "vibration", true) || !feelOn()) return;
        handler.postDelayed(() -> {
            try {
                Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (vib != null && vib.hasVibrator())
                    vib.vibrate(VibrationEffect.createOneShot(12, 130));
            } catch (Exception ignored) { }
        }, 45);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    void nextKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showInputMethodPicker();
    }
}
