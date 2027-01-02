package com.devcenterx.teclado;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Todo local: preferencias privadas de la app. Sin red, sin cuenta.
 * v6: modelo de aprendizaje en caché (sin parsear al teclear), guardado
 * en segundo plano con debounce, recuperación de datos corruptos,
 * incógnito y exportar/importar a archivo local elegido por el usuario.
 */
final class Store {
    private Store() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("devcenterx_keyboard", Context.MODE_PRIVATE);
    }

    static boolean bool(Context c, String key, boolean def) { return prefs(c).getBoolean(key, def); }
    static void setBool(Context c, String key, boolean v) { prefs(c).edit().putBoolean(key, v).apply(); }

    // ---- Portapapeles ----
    static final class Clip {
        final String text; final boolean pinned; final long time;
        Clip(String t, boolean p, long ts) { text = t; pinned = p; time = ts; }
    }

    static List<Clip> clips(Context c) {
        List<Clip> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString("clips", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Clip(o.getString("t"), o.optBoolean("p"), o.optLong("ts")));
            }
        } catch (Exception ignored) { }
        out.sort((x, y) -> x.pinned != y.pinned ? (x.pinned ? -1 : 1) : Long.compare(y.time, x.time));
        return out;
    }

    static void saveClips(Context c, List<Clip> clips) {
        try {
            JSONArray a = new JSONArray();
            for (Clip cl : clips) {
                JSONObject o = new JSONObject();
                o.put("t", cl.text); o.put("p", cl.pinned); o.put("ts", cl.time);
                a.put(o);
            }
            prefs(c).edit().putString("clips", a.toString()).apply();
        } catch (Exception ignored) { }
    }

    /** ¿Se guarda este clip? Historial apagado o código sensible: no. */
    static boolean shouldSaveClip(String text, boolean historyOn) {
        if (!historyOn || text == null) return false;
        String t = text.trim();
        if (t.isEmpty() || t.length() > 2000) return false;
        return !isSensitiveClip(t);
    }

    /** Códigos de un solo uso evidentes, solos o con su etiqueta. */
    static boolean isSensitiveClip(String text) {
        if (text == null) return false;
        String t = text.trim();
        if (t.matches("\\d{4,8}")) return true;
        return t.matches("(?is).*(código|codigo|otp|verificación|verificacion|clave temporal)"
                + "[^0-9]{0,24}\\d{4,8}.*");
    }

    static boolean isUrlClip(String text) {
        if (text == null) return false;
        String t = text.trim().toLowerCase(java.util.Locale.ROOT);
        return t.startsWith("http://") || t.startsWith("https://") || t.startsWith("www.");
    }

    static boolean isEmailClip(String text) {
        return text != null && text.trim().matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }
    static boolean isPhoneClip(String text) {
        if (text == null) return false;
        String t = text.trim();
        return t.matches("^[+()\\-\\s0-9]{6,20}$") && t.replaceAll("\\D", "").length() >= 6;
    }
    static boolean isLocationClip(String text) {
        if (text == null) return false;
        String t = text.trim().toLowerCase(java.util.Locale.ROOT);
        return t.contains("maps.google") || t.contains("goo.gl/maps")
                || t.matches("^-?\\d{1,3}\\.\\d+\\s*,\\s*-?\\d{1,3}\\.\\d+$")
                || t.startsWith("ubicación:") || t.startsWith("ubicacion:");
    }

    static void addClip(Context c, String text) {
        // El interruptor del panel manda de verdad: apagado, no se guarda nada.
        if (!shouldSaveClip(text, bool(c, "clipboard_on", true))) return;
        String t = text.trim();
        List<Clip> list = clips(c);
        boolean pinned = false;
        for (Clip cl : list) if (cl.text.equals(t)) pinned = cl.pinned;
        list.removeIf(cl -> cl.text.equals(t));
        list.add(0, new Clip(t, pinned, System.currentTimeMillis()));
        while (list.size() > 30) {
            int idx = -1;
            for (int i = list.size() - 1; i >= 0; i--) if (!list.get(i).pinned) { idx = i; break; }
            if (idx < 0) break;
            list.remove(idx);
        }
        saveClips(c, list);
    }

    // ---- Palabras aprendidas ----
    static Map<String, Integer> learned(Context c) {
        Map<String, Integer> map = new HashMap<>();
        try {
            JSONObject o = new JSONObject(prefs(c).getString("learned", "{}"));
            JSONArray names = o.names();
            if (names != null) for (int i = 0; i < names.length(); i++) {
                String k = names.getString(i);
                map.put(k, o.optInt(k, 1));
            }
        } catch (Exception ignored) { }
        return map;
    }

    static void learn(Context c, String word) {
        if (word == null) return;
        String w = word.toLowerCase(java.util.Locale.ROOT).trim();
        if (w.length() < 2 || w.length() > 30 || !w.matches("[a-záéíóúüñ]+")) return;
        Map<String, Integer> map = learned(c);
        map.put(w, Math.min(999, map.getOrDefault(w, 0) + 1));
        if (map.size() > 800) {
            map.entrySet().stream().min(Map.Entry.comparingByValue())
                    .ifPresent(e -> map.remove(e.getKey()));
        }
        prefs(c).edit().putString("learned", new JSONObject(map).toString()).apply();
    }

    static boolean forget(Context c, String word) {
        if (word == null) return false;
        Map<String, Integer> map = learned(c);
        boolean removed = map.remove(word.toLowerCase(java.util.Locale.ROOT)) != null;
        if (removed) prefs(c).edit().putString("learned", new JSONObject(map).toString()).apply();
        try {
            JSONObject o = new JSONObject(prefs(c).getString("learned2", "{}"));
            if (o.remove(word) != null || o.remove(word.toLowerCase(java.util.Locale.ROOT)) != null) {
                prefs(c).edit().putString("learned2", o.toString()).apply();
                removed = true;
            }
        } catch (Exception ignored) { }
        return removed;
    }

    static List<String> recentEmojis(Context c) {
        List<String> out = new ArrayList<>();
        String s = prefs(c).getString("emoji_recent", "");
        if (!s.isEmpty()) for (String e : s.split("\u0001")) if (!e.isEmpty()) out.add(e);
        return out;
    }

    static void addRecentEmoji(Context c, String emoji) {
        List<String> list = recentEmojis(c);
        list.remove(emoji);
        list.add(0, emoji);
        while (list.size() > 24) list.remove(list.size() - 1);
        prefs(c).edit().putString("emoji_recent", String.join("\u0001", list)).apply();
    }

    static void clearPersonal(Context c) {
        synchronized (MODEL_LOCK) { cachedModel = new Learn.Model(); }
        prefs(c).edit().remove("clips").remove("learned").remove("learned2")
                .remove("bigrams").remove("emoji_recent").remove("learn_model_v6")
                .remove("learn_model_corrupt_backup").apply();
    }
    static void clearLearningOnly(Context c) {
        Learn.Model m = model(c);
        synchronized (MODEL_LOCK) {
            Learn.Model fresh = new Learn.Model();
            fresh.personal.addAll(m.personal);
            fresh.shortcuts.putAll(m.shortcuts);
            cachedModel = fresh;
        }
        saveModel(c);
    }
    // ---- Aprendizaje v5.1: frecuencia + recencia, bigramas, nombres ----
    // Formato learned2: {"palabra":"conteo|ultimoUsoMs"}; migra el viejo.
    static java.util.Map<String, Double> learnedScores(Context c) {
        java.util.Map<String, Double> out = new java.util.HashMap<>();
        long now = System.currentTimeMillis();
        try {
            JSONObject o = new JSONObject(prefs(c).getString("learned2", "{}"));
            JSONArray names = o.names();
            if (names != null) for (int i = 0; i < names.length(); i++) {
                String k = names.getString(i);
                String[] parts = o.optString(k, "1|0").split("\\|");
                double count = Double.parseDouble(parts[0]);
                long last = parts.length > 1 ? Long.parseLong(parts[1]) : 0;
                double days = Math.max(0, (now - last) / 86400000.0);
                double recency = Math.exp(-days / 30.0); // decae en ~1 mes
                out.put(k, count * (0.4 + 0.6 * recency));
            }
        } catch (Exception ignored) { }
        if (out.isEmpty()) for (java.util.Map.Entry<String, Integer> e : learned(c).entrySet())
            out.put(e.getKey(), e.getValue().doubleValue());
        return out;
    }

    /** Aprende palabra (conserva mayúscula de nombre propio) si está activado. */
    static void learnSmart(Context c, String word, boolean properName) {
        if (!bool(c, "learn_on", true) || word == null) return;
        String w = word.trim();
        if (w.length() < 2 || w.length() > 30 || !w.matches("[A-Za-záéíóúüñÁÉÍÓÚÜÑ']+")) return;
        if (!properName) w = w.toLowerCase(java.util.Locale.ROOT);
        try {
            JSONObject o = new JSONObject(prefs(c).getString("learned2", "{}"));
            String[] parts = o.optString(w, "0|0").split("\\|");
            int count = Math.min(999, Integer.parseInt(parts[0]) + 1);
            o.put(w, count + "|" + System.currentTimeMillis());
            if (o.length() > 1200) { // poda la menos usada
                JSONArray names = o.names(); String worst = null; int worstN = Integer.MAX_VALUE;
                if (names != null) for (int i = 0; i < names.length(); i++) {
                    String k = names.getString(i);
                    int n = Integer.parseInt(o.optString(k, "0|0").split("\\|")[0]);
                    if (n < worstN) { worstN = n; worst = k; }
                }
                if (worst != null) o.remove(worst);
            }
            prefs(c).edit().putString("learned2", o.toString()).apply();
        } catch (Exception ignored) { }
        learn(c, w.toLowerCase(java.util.Locale.ROOT));
    }

    static java.util.Map<String, Integer> learnedBigrams(Context c) {
        java.util.Map<String, Integer> out = new java.util.HashMap<>();
        try {
            JSONObject o = new JSONObject(prefs(c).getString("bigrams", "{}"));
            JSONArray names = o.names();
            if (names != null) for (int i = 0; i < names.length(); i++) {
                String k = names.getString(i);
                out.put(k, o.optInt(k, 1));
            }
        } catch (Exception ignored) { }
        return out;
    }

    static void learnBigram(Context c, String prev, String word) {
        if (!bool(c, "learn_on", true) || prev == null || word == null) return;
        String a = prev.toLowerCase(java.util.Locale.ROOT).trim();
        String b = word.toLowerCase(java.util.Locale.ROOT).trim();
        if (a.length() < 2 || b.length() < 2 || a.length() > 24 || b.length() > 24) return;
        if (!a.matches("[a-záéíóúüñ']+") || !b.matches("[a-záéíóúüñ']+")) return;
        try {
            JSONObject o = new JSONObject(prefs(c).getString("bigrams", "{}"));
            String key = a + " " + b;
            o.put(key, Math.min(999, o.optInt(key, 0) + 1));
            if (o.length() > 1500) {
                JSONArray names = o.names(); String worst = null; int worstN = Integer.MAX_VALUE;
                if (names != null) for (int i = 0; i < names.length(); i++) {
                    String k = names.getString(i);
                    if (o.optInt(k, 0) < worstN) { worstN = o.optInt(k, 0); worst = k; }
                }
                if (worst != null) o.remove(worst);
            }
            prefs(c).edit().putString("bigrams", o.toString()).apply();
        } catch (Exception ignored) { }
    }

    static int learnedCount(Context c) {
        try { return new JSONObject(prefs(c).getString("learned2", "{}")).length(); }
        catch (Exception e) { return learned(c).size(); }
    }


    // ---- v6: modelo de aprendizaje (caché + segundo plano) ----
    private static final Object MODEL_LOCK = new Object();
    private static Learn.Model cachedModel;
    private static final java.util.concurrent.ScheduledExecutorService SAVER =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "devx-learn-save");
                t.setDaemon(true);
                return t;
            });
    private static java.util.concurrent.ScheduledFuture<?> pendingSave;

    static Learn.Model model(Context c) {
        synchronized (MODEL_LOCK) {
            if (cachedModel != null) return cachedModel;
            Learn.Model m = null;
            try {
                String raw = prefs(c).getString("learn_model_v6", "");
                if (raw != null && !raw.isEmpty()) {
                    if (raw.startsWith("DEVX-LEARN")) m = Learn.Model.parse(raw);
                    else {
                        // Corrupto: guardar copia y empezar limpio, sin tumbar.
                        prefs(c).edit().putString("learn_model_corrupt_backup",
                                raw.substring(0, Math.min(20000, raw.length()))).apply();
                    }
                }
            } catch (Exception ignored) { }
            if (m == null) {
                m = new Learn.Model();
                migrateLegacy(c, m);
            }
            m.cleanup(System.currentTimeMillis());
            cachedModel = m;
            return m;
        }
    }
    private static void migrateLegacy(Context c, Learn.Model m) {
        try {
            long now = System.currentTimeMillis();
            for (Map.Entry<String, Double> e : learnedScores(c).entrySet())
                m.words.put(e.getKey(), new Learn.Entry(
                        Math.min(99, Math.max(1, e.getValue())), now));
            for (Map.Entry<String, Integer> e : learnedBigrams(c).entrySet())
                m.bigrams.put(e.getKey(), new Learn.Entry(
                        Math.min(99, Math.max(1, e.getValue())), now));
        } catch (Exception ignored) { }
    }
    /** Guarda en segundo plano (debounce 800 ms): nunca bloquea al teclear. */
    static void saveModel(Context c) {
        final Context app = c.getApplicationContext();
        synchronized (MODEL_LOCK) {
            if (pendingSave != null) pendingSave.cancel(false);
            pendingSave = SAVER.schedule(() -> {
                try {
                    String data;
                    synchronized (MODEL_LOCK) {
                        if (cachedModel == null) return;
                        cachedModel.cleanup(System.currentTimeMillis());
                        data = cachedModel.serialize();
                    }
                    prefs(app).edit().putString("learn_model_v6", data).apply();
                } catch (Exception ignored) { }
            }, 800, java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }
    /** Calienta diccionarios en segundo plano para que teclear no espere. */
    static void warmUp() {
        SAVER.execute(() -> {
            try {
                Smart.dictSizeEs();
                Brain.translateCountEsEn();
                Lexicon.emojiCount();
            } catch (Exception ignored) { }
        });
    }
    static boolean incognito(Context c) {
        return bool(c, "incognito", false);
    }
    static boolean learningAllowed(Context c, boolean password, boolean noPersonalized) {
        return bool(c, "learn_on", true) && !incognito(c) && !password && !noPersonalized;
    }

    // ---- Exportar / importar (archivo local del usuario) ----
    private static final String[] SETTING_KEYS = {
        "theme","kb_height","one_hand","kb_lang","translate_pair","autocorrect_level",
        "vib_level","feel_level","sound_level"
    };
    private static final String[] SETTING_BOOLS = {
        "suggestions","autocorrect","prediction","emoji_suggest","learn_on","autocap",
        "glide","double_space","clipboard_on","floating","number_row","vibration",
        "sound","toolbar_clipboard","toolbar_translate","toolbar_cursor","toolbar_mic",
        "key_popup","incognito"
    };
    /** Respaldo local: ajustes + diccionario + atajos + aprendizaje. Sin portapapeles. */
    static String exportBackup(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("DEVX-BACKUP\t6\n");
        SharedPreferences pr = prefs(c);
        for (String k : SETTING_KEYS) {
            String v = pr.getString(k, null);
            if (v != null) sb.append("set\t").append(k).append('\t').append(v).append('\n');
        }
        for (String k : SETTING_BOOLS)
            if (pr.contains(k)) sb.append("setb\t").append(k).append('\t')
                    .append(pr.getBoolean(k, false)).append('\n');
        sb.append(model(c).serialize());
        return sb.toString();
    }
    /**
     * Importa fusionando aprendizaje y aplicando ajustes conocidos.
     * Devuelve false si el archivo no es un respaldo válido (no toca nada).
     */
    static boolean importBackup(Context c, String text) {
        if (text == null || text.length() > 4_000_000
                || !text.startsWith("DEVX-BACKUP")) return false;
        try {
            int learnStart = text.indexOf("DEVX-LEARN");
            if (learnStart < 0) return false;
            Learn.Model incoming = Learn.Model.parse(text.substring(learnStart));
            SharedPreferences.Editor ed = prefs(c).edit();
            java.util.Set<String> keys = new java.util.HashSet<>(
                    java.util.Arrays.asList(SETTING_KEYS));
            java.util.Set<String> bools = new java.util.HashSet<>(
                    java.util.Arrays.asList(SETTING_BOOLS));
            for (String line : text.substring(0, learnStart).split("\n")) {
                String[] f = line.split("\t", -1);
                if (f.length == 3 && f[0].equals("set") && keys.contains(f[1])
                        && f[2].length() <= 40) ed.putString(f[1], f[2]);
                else if (f.length == 3 && f[0].equals("setb") && bools.contains(f[1]))
                    ed.putBoolean(f[1], Boolean.parseBoolean(f[2]));
            }
            ed.apply();
            synchronized (MODEL_LOCK) {
                model(c).merge(incoming, System.currentTimeMillis());
            }
            saveModel(c);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
