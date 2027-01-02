package com.devcenterx.teclado;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Todo local: preferencias privadas de la app. Sin red, sin cuenta. */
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
        prefs(c).edit().remove("clips").remove("learned").remove("emoji_recent").apply();
    }
}
