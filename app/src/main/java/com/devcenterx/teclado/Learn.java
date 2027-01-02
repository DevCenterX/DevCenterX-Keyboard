package com.devcenterx.teclado;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Motor de aprendizaje local v6 (sin Android, probado en JVM).
 * Se entrena solo con lo que el usuario confirma: palabra escrita,
 * corrección aceptada/rechazada, glide, emoji, frase repetida y atajo.
 * Pesos = frecuencia × recencia (decaimiento ~30 días) × contexto,
 * con límites duros y limpieza. Si deshace una corrección, esa
 * corrección pierde confianza y deja de repetirse; si la acepta, sube.
 * Serialización en texto con cabecera y líneas tolerantes: una línea
 * corrupta se salta, nunca tumba el teclado.
 */
final class Learn {
    private Learn() {}

    static final int MAX_WORDS = 4000;
    static final int MAX_BIGRAMS = 6000;
    static final int MAX_TRIGRAMS = 4000;
    static final int MAX_PHRASES = 1500;
    static final int MAX_CORRECTIONS = 2000;
    static final int MAX_PERSONAL = 2000;
    static final int MAX_SHORTCUTS = 500;
    static final int MAX_EMOJI_CTX = 1000;
    static final long DAY = 86400000L;

    static final class Entry {
        double count; long last;
        Entry(double c, long l) { count = c; last = l; }
        double score(long now) {
            double days = Math.max(0, (now - last) / (double) DAY);
            return count * (0.35 + 0.65 * Math.exp(-days / 30.0));
        }
    }

    static final class Model {
        final Map<String, Entry> words = new LinkedHashMap<>();
        final Map<String, Entry> bigrams = new LinkedHashMap<>();   // "prev palabra"
        final Map<String, Entry> trigrams = new LinkedHashMap<>();  // "a b palabra"
        final Map<String, Entry> phrases = new LinkedHashMap<>();   // frase repetida
        final Map<String, double[]> corrections = new LinkedHashMap<>(); // "orig>fix" -> [aceptadas, rechazadas]
        final Map<String, Entry> emojiCtx = new LinkedHashMap<>();  // "palabra emoji"
        final Map<String, Entry> shortcutUse = new LinkedHashMap<>();
        final Set<String> personal = new LinkedHashSet<>();
        final Map<String, String> shortcuts = new LinkedHashMap<>();
        long hits;    // correcciones/sugerencias aceptadas
        long misses;  // rechazadas/deshacidas
        long trained; // eventos de entrenamiento totales
        // v6.1 caché del mapa aprendido: reconstruirlo (miles de
        // entradas con exp) en cada sugerencia pesaba al teclear.
        private transient Map<String, Integer> learnedCache;
        private transient long learnedCacheKey = -1;
        Map<String, Integer> learnedInt(long now) {
            // Clave por tamaño/minuto: los pesos pueden ir 1 min
            // atrasados sin que se note; palabras nuevas cambian tamaño.
            long key = words.size() * 1000003L + personal.size() * 31L
                    + (now / 60000L);
            if (learnedCache != null && key == learnedCacheKey)
                return learnedCache;
            Map<String, Integer> out = new HashMap<>();
            for (Map.Entry<String, Entry> e : words.entrySet())
                out.put(e.getKey(), (int) Math.max(1, Math.round(e.getValue().score(now))));
            for (String w : personal) out.put(w, 50);
            learnedCache = out;
            learnedCacheKey = key;
            return out;
        }
        private transient Map<String, Double> scoresCache;
        private transient Map<String, Integer> bigramsCache;
        private transient long scoresCacheKey = -1;
        private long cacheKey(long now) {
            return words.size() * 1000003L + bigrams.size() * 31L
                    + personal.size() + (now / 60000L);
        }
        Map<String, Double> learnedScores(long now) {
            long key = cacheKey(now);
            if (scoresCache != null && key == scoresCacheKey) return scoresCache;
            Map<String, Double> scores = new HashMap<>();
            for (Map.Entry<String, Entry> e : words.entrySet())
                scores.put(e.getKey(), e.getValue().score(now));
            for (String w : personal) scores.put(w, 60.0);
            Map<String, Integer> bg = new HashMap<>();
            for (Map.Entry<String, Entry> e : bigrams.entrySet())
                bg.put(e.getKey(), (int) Math.max(1, Math.round(e.getValue().score(now))));
            scoresCache = scores;
            bigramsCache = bg;
            scoresCacheKey = key;
            return scores;
        }
        Map<String, Integer> learnedBigrams(long now) {
            learnedScores(now);
            return bigramsCache;
        }

        // ---------- entrenamiento ----------
        private static boolean validWord(String w) {
            return w != null && w.length() >= 2 && w.length() <= 32
                    && w.matches("[A-Za-záéíóúüñÁÉÍÓÚÜÑçàèêôõã']+");
        }
        private void bump(Map<String, Entry> m, String key, double by, int cap, long now) {
            if (key == null || key.isEmpty() || key.length() > 120) return;
            Entry e = m.get(key);
            if (e == null) { e = new Entry(0, now); m.put(key, e); }
            e.count = Math.min(999, e.count + by);
            e.last = now;
            if (m.size() > cap) prune(m, cap, now);
        }
        private void prune(Map<String, Entry> m, int cap, long now) {
            if (m.size() <= cap) return;
            // v6.1 histéresis: podar hasta cap-512 de una vez. Sin esto,
            // cada palabra nueva sobre el límite ordenaba todo el mapa
            // (miles de entradas) y el tecleo se sentía pesado.
            int target = Math.max(1, cap - 512);
            List<Map.Entry<String, Entry>> all = new ArrayList<>(m.entrySet());
            all.sort(Comparator.comparingDouble(e -> e.getValue().score(now)));
            int remove = m.size() - target;
            for (int i = 0; i < remove; i++) m.remove(all.get(i).getKey());
        }
        /** Limpieza: quita lo viejo y casi sin uso; respeta límites. */
        void cleanup(long now) {
            cleanupMap(words, MAX_WORDS, now);
            cleanupMap(bigrams, MAX_BIGRAMS, now);
            cleanupMap(trigrams, MAX_TRIGRAMS, now);
            cleanupMap(phrases, MAX_PHRASES, now);
            cleanupMap(emojiCtx, MAX_EMOJI_CTX, now);
            if (corrections.size() > MAX_CORRECTIONS) {
                List<String> keys = new ArrayList<>(corrections.keySet());
                for (int i = 0; i < keys.size() - MAX_CORRECTIONS; i++) corrections.remove(keys.get(i));
            }
        }
        private void cleanupMap(Map<String, Entry> m, int cap, long now) {
            m.entrySet().removeIf(e -> e.getValue().count < 1.5
                    && now - e.getValue().last > 180 * DAY);
            prune(m, cap, now);
        }

        void learnWord(String word, boolean proper, long now) {
            if (!validWord(word)) return;
            String w = proper ? word : word.toLowerCase(Locale.ROOT);
            bump(words, w, 1, MAX_WORDS, now);
            trained++;
        }
        void learnContext(String prevPrev, String prev, String word, long now) {
            if (!validWord(word)) return;
            String w = word.toLowerCase(Locale.ROOT);
            if (validWord(prev))
                bump(bigrams, Brain.norm(prev) + " " + w, 1, MAX_BIGRAMS, now);
            if (validWord(prev) && validWord(prevPrev))
                bump(trigrams, Brain.norm(prevPrev) + " " + Brain.norm(prev) + " " + w,
                        1, MAX_TRIGRAMS, now);
            trained++;
        }
        /** Frase repetida: si la misma secuencia vuelve, sube mucho. */
        void learnPhrase(String phrase, long now) {
            if (phrase == null) return;
            String p = phrase.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            if (p.length() < 5 || p.length() > 90 || !p.contains(" ")) return;
            bump(phrases, p, 1, MAX_PHRASES, now);
            trained++;
        }
        void learnEmoji(String prevWord, String emoji, long now) {
            if (emoji == null || emoji.isEmpty() || emoji.length() > 16) return;
            String key = (validWord(prevWord) ? Brain.norm(prevWord) : "*") + " " + emoji;
            bump(emojiCtx, key, 1, MAX_EMOJI_CTX, now);
            trained++;
        }
        void learnShortcutUse(String shortcut, long now) {
            if (shortcut == null) return;
            bump(shortcutUse, shortcut.toLowerCase(Locale.ROOT), 1, MAX_SHORTCUTS, now);
            trained++;
        }
        void learnGlide(String word, boolean accepted, long now) {
            if (!validWord(word)) return;
            if (accepted) { learnWord(word, false, now); hits++; }
            else {
                Entry e = words.get(word.toLowerCase(Locale.ROOT));
                if (e != null) e.count = Math.max(0, e.count - 0.7);
                misses++;
            }
            trained++;
        }
        void recordCorrection(String original, String fix, boolean accepted, long now) {
            if (original == null || fix == null) return;
            String key = Brain.norm(original) + ">" + Brain.norm(fix);
            double[] v = corrections.get(key);
            if (v == null) { v = new double[2]; corrections.put(key, v); }
            if (accepted) { v[0] = Math.min(99, v[0] + 1); hits++; }
            else { v[1] = Math.min(99, v[1] + 1); misses++; }
            if (corrections.size() > MAX_CORRECTIONS) cleanup(now);
            trained++;
        }
        /**
         * Confianza aprendida de una corrección: 1 neutra, sube si se
         * acepta, baja fuerte si se deshace. Con 2 rechazos y ninguna
         * aceptación queda bloqueada (no se repite).
         */
        double correctionTrust(String original, String fix) {
            if (original == null || fix == null) return 1;
            double[] v = corrections.get(Brain.norm(original) + ">" + Brain.norm(fix));
            if (v == null) return 1;
            if (v[1] >= 2 && v[0] == 0) return 0;
            return Math.max(0.05, Math.min(2.5, 1 + 0.35 * v[0] - 0.55 * v[1]));
        }
        boolean correctionBlocked(String original, String fix) {
            return correctionTrust(original, fix) == 0;
        }
        /** Umbral adaptativo global: si acierta mucho, corrige un poco más. */
        double adaptiveFactor() {
            long total = hits + misses;
            if (total < 8) return 1;
            double acc = hits / (double) total;
            return acc > 0.85 ? 0.9 : acc < 0.5 ? 1.25 : 1;
        }
        double accuracy() {
            long total = hits + misses;
            return total == 0 ? -1 : hits / (double) total;
        }

        // ---------- consulta ----------
        double wordScore(String word, long now) {
            if (word == null) return 0;
            Entry e = words.get(word);
            if (e == null) e = words.get(word.toLowerCase(Locale.ROOT));
            double s = e == null ? 0 : e.score(now);
            if (personal.contains(word) || personal.contains(word.toLowerCase(Locale.ROOT)))
                s += 50;
            return s;
        }
        boolean knows(String word) {
            if (word == null) return false;
            String n = Brain.norm(word);
            if (personal.contains(word) || personal.contains(word.toLowerCase(Locale.ROOT)))
                return true;
            for (String k : words.keySet()) if (Brain.norm(k).equals(n)) return true;
            return false;
        }
        /** Predicción personal: trigrama > bigrama > frase repetida. */
        List<String> predict(String prevPrev, String prev, long now) {
            Map<String, Double> cand = new HashMap<>();
            if (prev != null && !prev.isEmpty()) {
                String bp = Brain.norm(prev) + " ";
                for (Map.Entry<String, Entry> e : bigrams.entrySet())
                    if (e.getKey().startsWith(bp))
                        cand.merge(e.getKey().substring(bp.length()),
                                e.getValue().score(now) * 10, Double::sum);
                if (prevPrev != null && !prevPrev.isEmpty()) {
                    String tp = Brain.norm(prevPrev) + " " + Brain.norm(prev) + " ";
                    for (Map.Entry<String, Entry> e : trigrams.entrySet())
                        if (e.getKey().startsWith(tp))
                            cand.merge(e.getKey().substring(tp.length()),
                                    e.getValue().score(now) * 25, Double::sum);
                }
                // Frases repetidas que empiezan con el contexto.
                String ctx = (prevPrev == null || prevPrev.isEmpty()
                        ? Brain.norm(prev) : Brain.norm(prevPrev) + " " + Brain.norm(prev)) + " ";
                for (Map.Entry<String, Entry> e : phrases.entrySet()) {
                    String p = Brain.norm(e.getKey());
                    if (p.startsWith(ctx)) {
                        String rest = p.substring(ctx.length());
                        String next = rest.split(" ")[0];
                        if (!next.isEmpty())
                            cand.merge(next, e.getValue().score(now) * 18, Double::sum);
                    }
                }
            }
            List<Map.Entry<String, Double>> sorted = new ArrayList<>(cand.entrySet());
            sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
            List<String> out = new ArrayList<>();
            for (Map.Entry<String, Double> e : sorted) {
                if (out.size() >= 3) break;
                if (!out.contains(e.getKey())) out.add(e.getKey());
            }
            return out;
        }
        String emojiFor(String prevWord, long now) {
            String best = null; double bestScore = 1.5; // mínimo 2 usos
            String prefix = (validWord(prevWord) ? Brain.norm(prevWord) : "*") + " ";
            for (Map.Entry<String, Entry> e : emojiCtx.entrySet()) {
                if (!e.getKey().startsWith(prefix)) continue;
                double s = e.getValue().score(now);
                if (s > bestScore) { bestScore = s; best = e.getKey().substring(prefix.length()); }
            }
            return best;
        }
        String expandShortcut(String word) {
            if (word == null) return null;
            return shortcuts.get(word.toLowerCase(Locale.ROOT));
        }
        boolean addPersonal(String word) {
            if (!validWord(word) || personal.size() >= MAX_PERSONAL) return false;
            return personal.add(word.trim());
        }
        boolean removePersonal(String word) {
            return word != null && (personal.remove(word)
                    || personal.remove(word.toLowerCase(Locale.ROOT)));
        }
        boolean addShortcut(String shortcut, String expansion) {
            if (shortcut == null || expansion == null) return false;
            String s = shortcut.trim().toLowerCase(Locale.ROOT);
            String e = expansion.trim();
            if (s.length() < 2 || s.length() > 24 || e.isEmpty() || e.length() > 300
                    || s.contains(" ") || shortcuts.size() >= MAX_SHORTCUTS
                    && !shortcuts.containsKey(s)) return false;
            shortcuts.put(s, e);
            return true;
        }
        boolean removeShortcut(String shortcut) {
            return shortcut != null && shortcuts.remove(shortcut.toLowerCase(Locale.ROOT)) != null;
        }
        void forgetWord(String word) {
            if (word == null) return;
            words.remove(word);
            words.remove(word.toLowerCase(Locale.ROOT));
            removePersonal(word);
        }
        int learnedWords() { return words.size(); }
        int learnedPhrases() { return bigrams.size() + trigrams.size() + phrases.size(); }
        int learnedCorrections() { return corrections.size(); }

        // ---------- serialización tolerante ----------
        private static String esc(String s) {
            return s.replace("\\", "\\\\").replace("\t", "\\t")
                    .replace("\n", "\\n").replace("\r", "");
        }
        private static String unesc(String s) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '\\' && i + 1 < s.length()) {
                    char n = s.charAt(++i);
                    sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
                } else sb.append(c);
            }
            return sb.toString();
        }
        String serialize() {
            StringBuilder sb = new StringBuilder();
            sb.append("DEVX-LEARN\t6\n");
            sb.append("stats\t").append(hits).append('\t').append(misses)
                    .append('\t').append(trained).append('\n');
            appendMap(sb, "w", words);
            appendMap(sb, "b", bigrams);
            appendMap(sb, "t", trigrams);
            appendMap(sb, "p", phrases);
            appendMap(sb, "e", emojiCtx);
            appendMap(sb, "u", shortcutUse);
            for (Map.Entry<String, double[]> e : corrections.entrySet())
                sb.append("c\t").append(esc(e.getKey())).append('\t')
                        .append(e.getValue()[0]).append('\t').append(e.getValue()[1]).append('\n');
            for (String w : personal) sb.append("d\t").append(esc(w)).append('\n');
            for (Map.Entry<String, String> e : shortcuts.entrySet())
                sb.append("s\t").append(esc(e.getKey())).append('\t')
                        .append(esc(e.getValue())).append('\n');
            return sb.toString();
        }
        private void appendMap(StringBuilder sb, String tag, Map<String, Entry> m) {
            for (Map.Entry<String, Entry> e : m.entrySet())
                sb.append(tag).append('\t').append(esc(e.getKey())).append('\t')
                        .append(e.getValue().count).append('\t')
                        .append(e.getValue().last).append('\n');
        }
        /** Parsea saltando líneas corruptas; nunca lanza. */
        static Model parse(String text) {
            Model m = new Model();
            if (text == null || text.isEmpty()) return m;
            try {
                for (String line : text.split("\n")) {
                    try {
                        if (line.isEmpty() || line.startsWith("DEVX-")) continue;
                        String[] f = line.split("\t", -1);
                        if (f.length < 2) continue;
                        switch (f[0]) {
                            case "stats":
                                if (f.length >= 4) {
                                    m.hits = Math.max(0, Long.parseLong(f[1]));
                                    m.misses = Math.max(0, Long.parseLong(f[2]));
                                    m.trained = Math.max(0, Long.parseLong(f[3]));
                                }
                                break;
                            case "w": putEntry(m.words, f, MAX_WORDS); break;
                            case "b": putEntry(m.bigrams, f, MAX_BIGRAMS); break;
                            case "t": putEntry(m.trigrams, f, MAX_TRIGRAMS); break;
                            case "p": putEntry(m.phrases, f, MAX_PHRASES); break;
                            case "e": putEntry(m.emojiCtx, f, MAX_EMOJI_CTX); break;
                            case "u": putEntry(m.shortcutUse, f, MAX_SHORTCUTS); break;
                            case "c":
                                if (f.length >= 4 && m.corrections.size() < MAX_CORRECTIONS)
                                    m.corrections.put(unesc(f[1]), new double[]{
                                            clamp(Double.parseDouble(f[2])),
                                            clamp(Double.parseDouble(f[3]))});
                                break;
                            case "d":
                                if (m.personal.size() < MAX_PERSONAL) m.personal.add(unesc(f[1]));
                                break;
                            case "s":
                                if (f.length >= 3) m.addShortcut(unesc(f[1]), unesc(f[2]));
                                break;
                            default: break; // línea desconocida/corrupta: se salta
                        }
                    } catch (Exception ignored) { /* línea corrupta: seguir */ }
                }
            } catch (Exception ignored) { }
            return m;
        }
        private static double clamp(double v) {
            return Double.isNaN(v) || Double.isInfinite(v) ? 0 : Math.max(0, Math.min(99, v));
        }
        private static void putEntry(Map<String, Entry> m, String[] f, int cap) {
            if (f.length < 4 || m.size() >= cap) return;
            double count = Double.parseDouble(f[2]);
            long last = Long.parseLong(f[3]);
            if (Double.isNaN(count) || Double.isInfinite(count)) return;
            String key = unesc(f[1]);
            if (key.isEmpty() || key.length() > 120) return;
            m.put(key, new Entry(Math.max(0, Math.min(999, count)), Math.max(0, last)));
        }
        /** Fusiona otro modelo (importar): suma conteos con límites. */
        void merge(Model other, long now) {
            if (other == null) return;
            mergeMap(words, other.words, MAX_WORDS, now);
            mergeMap(bigrams, other.bigrams, MAX_BIGRAMS, now);
            mergeMap(trigrams, other.trigrams, MAX_TRIGRAMS, now);
            mergeMap(phrases, other.phrases, MAX_PHRASES, now);
            mergeMap(emojiCtx, other.emojiCtx, MAX_EMOJI_CTX, now);
            mergeMap(shortcutUse, other.shortcutUse, MAX_SHORTCUTS, now);
            for (Map.Entry<String, double[]> e : other.corrections.entrySet()) {
                double[] v = corrections.get(e.getKey());
                if (v == null) { if (corrections.size() < MAX_CORRECTIONS)
                    corrections.put(e.getKey(), e.getValue().clone()); }
                else { v[0] = Math.min(99, v[0] + e.getValue()[0]);
                       v[1] = Math.min(99, v[1] + e.getValue()[1]); }
            }
            for (String w : other.personal) addPersonal(w);
            for (Map.Entry<String, String> e : other.shortcuts.entrySet())
                addShortcut(e.getKey(), e.getValue());
            hits += other.hits; misses += other.misses; trained += other.trained;
            cleanup(now);
        }
        private void mergeMap(Map<String, Entry> dst, Map<String, Entry> src, int cap, long now) {
            for (Map.Entry<String, Entry> e : src.entrySet()) {
                Entry cur = dst.get(e.getKey());
                if (cur == null) {
                    if (dst.size() < cap) dst.put(e.getKey(),
                            new Entry(e.getValue().count, e.getValue().last));
                } else {
                    cur.count = Math.min(999, cur.count + e.getValue().count);
                    cur.last = Math.max(cur.last, e.getValue().last);
                }
            }
            prune(dst, cap, now);
        }
    }
}
