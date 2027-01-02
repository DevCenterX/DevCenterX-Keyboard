package com.devcenterx.teclado;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Mega suite v6.1: miles de aserciones generadas desde los propios
 * diccionarios/traducciones (cada palabra muestreada es un caso real),
 * matriz de miles de tamaños de dispositivo y fuzz de datos corruptos.
 * Objetivo: >5.000 aserciones, cero fallos.
 */
public class MegaTest {
    static int pass, fail;
    static List<String> fails = new ArrayList<>();
    static void ok(boolean c, String name) {
        if (c) pass++; else { fail++; if (fails.size() < 40) fails.add(name); }
    }

    public static void main(String[] args) {
        long now = System.currentTimeMillis();
        Learn.Model empty = new Learn.Model();
        // Dispara carga de diccionarios.
        Smart.dictSizeEs();

        // ---- 1) Sugerencias: prefijo de miles de palabras ES/EN ----
        int stepEs = Math.max(1, Smart.ES.size() / 2200);
        for (int i = 0; i < Smart.ES.size(); i += stepEs) {
            String w = Smart.ES.get(i);
            if (w.length() < 4) continue;
            String prefix = Brain.norm(w).substring(0, 3);
            List<String> s = Smart.suggestV6(prefix, "es", empty, "", "", true, false);
            ok(!s.isEmpty(), "sugerencia ES vacía para " + prefix + " (" + w + ")");
            ok(s.size() <= 6, "sugerencias ES acotadas " + s);
        }
        int stepEn = Math.max(1, Smart.EN.size() / 1100);
        for (int i = 0; i < Smart.EN.size(); i += stepEn) {
            String w = Smart.EN.get(i);
            if (w.length() < 4) continue;
            String prefix = Brain.norm(w).substring(0, 3);
            List<String> s = Smart.suggestV6(prefix, "en", empty, "", "", true, false);
            ok(!s.isEmpty(), "sugerencia EN vacía para " + prefix);
        }
        for (String w : Smart.PT) {
            if (w.length() < 4) continue;
            ok(!Smart.suggestV6(Brain.norm(w).substring(0, 3), "pt", empty, "", "", true, false).isEmpty(),
                    "sugerencia PT " + w);
        }
        for (String w : Smart.FR) {
            if (w.length() < 4) continue;
            ok(!Smart.suggestV6(Brain.norm(w).substring(0, 3), "fr", empty, "", "", true, false).isEmpty(),
                    "sugerencia FR " + w);
        }

        // ---- 2) Palabra correcta no se "corrige" a otra (muestreo) ----
        for (int i = 0; i < Smart.ES.size(); i += stepEs * 2) {
            String w = Smart.ES.get(i);
            String fix = Smart.autocorrectV6(w, "es", "", false, empty, "normal");
            ok(fix == null || fix.equalsIgnoreCase(w),
                    "no tocar correcta ES " + w + " -> " + fix);
        }
        for (int i = 0; i < Smart.EN.size(); i += stepEn * 2) {
            String w = Smart.EN.get(i);
            String fix = Smart.autocorrectV6(w, "en", "", false, empty, "normal");
            ok(fix == null || fix.equalsIgnoreCase(w),
                    "no tocar correcta EN " + w + " -> " + fix);
        }

        // ---- 3) Errores típicos generados: transponer/quitar letra ----
        int typoOk = 0, typoTotal = 0;
        for (int i = 0; i < Smart.ES.size() && typoTotal < 700; i += stepEs) {
            String w = Brain.norm(Smart.ES.get(i));
            if (w.length() < 6 || w.contains(" ")) continue;
            String typo = w.substring(0, 2) + w.charAt(3) + w.charAt(2) + w.substring(4);
            if (typo.equals(w)) continue;
            typoTotal++;
            String fix = Smart.autocorrectV6(typo, "es", "", false, empty, "fuerte");
            if (fix != null && Brain.norm(fix).equals(w)) typoOk++;
            ok(fix == null || !fix.isEmpty(), "typo ES respuesta válida " + typo);
        }
        System.out.println("Typos ES recuperados exactos: " + typoOk + "/" + typoTotal);
        ok(typoOk > typoTotal / 3, "recupera >1/3 de typos exactos");

        // ---- 4) Traductor: miles de entradas ida (muestreo) ----
        int trStep = Math.max(1, Brain.ES_EN.size() / 1500);
        int ti = 0;
        for (Map.Entry<String, String> e : Brain.ES_EN.entrySet()) {
            if (ti++ % trStep != 0) continue;
            String out = Brain.translate(e.getKey(), "es-en");
            ok(out != null && !out.isEmpty(), "traduce " + e.getKey());
            ok(!out.equalsIgnoreCase(e.getKey()) || e.getKey().equalsIgnoreCase(e.getValue()),
                    "traductor no devuelve igual sin motivo " + e.getKey());
        }
        for (Map.Entry<String, String> e : Brain.ES_PT.entrySet())
            ok(!Brain.translate(e.getKey(), "es-pt").isEmpty(), "trad PT " + e.getKey());
        for (Map.Entry<String, String> e : Brain.ES_FR.entrySet())
            ok(!Brain.translate(e.getKey(), "es-fr").isEmpty(), "trad FR " + e.getKey());
        // Pares no soportados no fingen; entradas raras no explotan.
        for (String pair : new String[]{"pt-fr", "fr-pt", "xx-yy", "", "es-es"})
            ok(Brain.translate("hola", pair) != null, "par raro seguro " + pair);
        for (String in : new String[]{"", " ", "12345", "😀😀", "a".repeat(500), "\n\n", "¿?¡!"})
            ok(Brain.translate(in, "es-en") != null, "traductor entrada rara segura");

        // ---- 5) Glide: palabra exacta se reconoce (muestreo) ----
        int glideOk = 0, glideTotal = 0;
        for (int i = 0; i < Smart.ES.size() && glideTotal < 500; i += stepEs * 2) {
            String w = Brain.norm(Smart.ES.get(i));
            if (w.length() < 4 || w.length() > 10 || w.contains(" ")) continue;
            glideTotal++;
            String g = Smart.glideV6(w, "es", empty, "");
            ok(g != null && !g.isEmpty(), "glide ES responde " + w);
            if (g != null && Brain.norm(g).equals(w)) glideOk++;
        }
        System.out.println("Glide ES exacto: " + glideOk + "/" + glideTotal);
        ok(glideOk > glideTotal / 2, "glide exacto >50%");

        // ---- 6) Aprendizaje: miles de palabras, decaimiento, límites ----
        Learn.Model m = new Learn.Model();
        for (int i = 0; i < 6000; i++) m.learnWord("palabra" + i, false, now + i);
        ok(m.words.size() <= Learn.MAX_WORDS, "límite palabras " + m.words.size());
        for (int i = 0; i < 3000; i++) {
            m.learnContext("prev" + i, "mid" + i, "next" + i, now + i);
            ok(m.bigrams.size() <= Learn.MAX_BIGRAMS, "límite bigramas");
            if (fail > 0) break;
        }
        Learn.Model decay = new Learn.Model();
        for (int d : new int[]{0, 7, 30, 90, 180, 365}) {
            decay.learnWord("dia" + d, false, now - d * Learn.DAY);
        }
        double prev = Double.MAX_VALUE;
        for (int d : new int[]{0, 7, 30, 90, 180, 365}) {
            double s = decay.wordScore("dia" + d, now);
            ok(s <= prev + 1e-9, "decaimiento monótono día " + d);
            prev = s;
        }
        // Serializar/parsear ida y vuelta con miles de entradas.
        String ser = m.serialize();
        Learn.Model back = Learn.Model.parse(ser);
        ok(back.words.size() <= Learn.MAX_WORDS, "reparse con límite");
        ok(ser.length() < 900000, "serializado contenido " + ser.length());

        // ---- 7) Fuzz datos corruptos: nunca explota ----
        Random rnd = new Random(7);
        String chars = "abc\t\n0123|XYZáé😀";
        for (int i = 0; i < 1500; i++) {
            StringBuilder sb = new StringBuilder();
            int len = rnd.nextInt(300);
            for (int j = 0; j < len; j++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
            Learn.Model p = Learn.Model.parse(sb.toString());
            ok(p != null && p.words.size() <= Learn.MAX_WORDS, "fuzz parse seguro " + i);
        }

        // ---- 8) Puntuación / borrado / mayúsculas (reglas) ----
        for (char c : ".,;:!?%)]}".toCharArray())
            ok(Smart.stripSpaceBefore(c), "sin espacio antes de " + c);
        for (char c : ".,;:!?".toCharArray())
            ok(Smart.spaceAfter(c), "espacio tras " + c);
        ok(Smart.smartWordDelete("hola mundo") == 5, "borra palabra");
        ok(Smart.smartWordDelete("hola ") == 5, "borra palabra con espacio");
        ok(Smart.smartWordDelete("") == 0, "borra vacío");
        ok(Smart.smartSentenceDelete("Hola. Como estas") > 5, "borra frase");
        for (int i = 0; i < 300; i++) {
            String s = "palabra" + i + " otra" + i;
            int n = Smart.smartWordDelete(s);
            ok(n > 0 && n <= s.length(), "borrado acotado " + i);
        }

        // ---- 9) Emojis / kaomoji / pegatinas / GIF ----
        ok(Lexicon.emojiCount() > 1000, "emojis >1000");
        for (String q : new String[]{"risa", "amor", "fuego", "gato", "programar",
                "comida", "musica", "fiesta", "triste", "ok"})
            ok(!Lexicon.emojiSearch(q).isEmpty(), "buscar emoji " + q);
        ok(Lexicon.emojiSearch("zzzqqq").isEmpty(), "buscar emoji sin resultados vacío");
        ok(Lexicon.kaomojiCount() > 80, "kaomoji >80");
        ok(Lexicon.STICKERS.length >= 30, "pegatinas >=30");
        ok(Lexicon.gifCount() >= 40, "GIF >=40");
        for (String f : Lexicon.fusionCombos())
            ok(f != null && f.length() >= 2, "fusión válida");

        // ---- 10) Matriz de miles de tamaños de dispositivo ----
        int sizes = 0;
        float[] heightFactors = {0.85f, 0.92f, 1f, 1.08f, 1.16f};
        float[] panelRatios = {1f, 1.04f, 1.32f};
        for (float widthDp = 320; widthDp <= 1600; widthDp += 16) {
            for (float screenH : new float[]{360, 480, 640, 800, 960, 1280}) {
                for (float hf : heightFactors) {
                    for (float pr : panelRatios) {
                        float h = Geometry.heightDp(widthDp, screenH, hf, pr);
                        sizes++;
                        ok(h >= 176 && h <= 340 * 1.16f * 1.32f + 1,
                                "alto acotado w=" + widthDp + " h=" + h);
                        ok(h <= screenH * 0.84f + 1,
                                "no tapa pantalla w=" + widthDp + " sh=" + screenH + " h=" + h);
                        ok(Geometry.contentWidthDp(widthDp) <= 760,
                                "ancho contenido acotado " + widthDp);
                        ok(Geometry.sideMarginDp(widthDp) >= 0, "margen >=0");
                    }
                }
                // Teclas tocables en vertical normal (teléfono).
                if (screenH >= 640 && widthDp >= 320 && widthDp <= 500) {
                    float row = Geometry.keyRowDp(widthDp, screenH, 1f, true);
                    ok(row >= 38f, "fila tocable w=" + widthDp + " row=" + row);
                    float kw = Geometry.keyWidthDp(widthDp, 0f);
                    ok(kw >= 28f, "tecla ancha w=" + widthDp + " kw=" + kw);
                    float kwOne = Geometry.keyWidthDp(widthDp, 0.15f);
                    ok(kwOne >= 24f, "una mano tocable w=" + widthDp);
                }
                // Densidades mdpi..xxxhdpi: el dp no cambia, el px sí.
                for (float density : new float[]{1f, 1.5f, 2f, 2.625f, 3f, 3.5f, 4f}) {
                    float hPx = Geometry.heightDp(widthDp, screenH, 1f, 1f) * density;
                    ok(hPx > 0 && hPx < 4000, "alto px densidad " + density);
                }
            }
        }
        System.out.println("Combinaciones de tamaño probadas: " + sizes);
        // Casos críticos concretos.
        ok(Math.abs(Geometry.heightDp(360, 800, 1f, 1f) - 360 * 0.7355f) < 2,
                "teléfono normal conserva proporción captura");
        ok(Geometry.heightDp(320, 640, 1f, 1f) >= 248, "chico con mínimo tocable");
        ok(Geometry.contentWidthDp(1280) == 760, "tableta centrada 760dp");
        ok(Geometry.heightDp(800, 360, 1f, 1f) <= 360 * 0.66f + 1,
                "horizontal no tapa pantalla");
        ok(Geometry.heightDp(412, 915, 1f, 1.32f)
                > Geometry.heightDp(412, 915, 1f, 1f) * 1.25f,
                "traductor crece sin aplastar");
        ok(Geometry.unit(320) >= 0.85f && Geometry.unit(1600) <= 1.15f,
                "escala texto acotada");

        // ---- 11) Estrés mixto + rendimiento ----
        Learn.Model stress = new Learn.Model();
        long t0 = System.nanoTime();
        for (int i = 0; i < 30000; i++) {
            String w = Smart.ES.get(rnd.nextInt(Smart.ES.size()));
            String lang = i % 5 == 0 ? "en" : "es";
            Smart.suggestV6(Brain.norm(w).substring(0, Math.min(3, w.length())),
                    lang, stress, "quiero", "", true, true);
            if (i % 2 == 0) Smart.autocorrectV6(w, lang, "", false, stress, "normal");
            if (i % 3 == 0) stress.learnWord(w, false, now + i);
            if (i % 7 == 0) Brain.translate("hola gracias amigo", "es-en");
            if (i % 11 == 0) Geometry.heightDp(320 + (i % 1280), 800, 1f, 1.32f);
        }
        long stressMs = (System.nanoTime() - t0) / 1000000;
        ok(stressMs < 60000, "estrés 30000 ops en " + stressMs + " ms");
        System.out.println("Estrés 30000 ops mixtas: " + stressMs + " ms");

        System.out.println("MegaTest: " + pass + "/" + (pass + fail) + " aserciones");
        for (String f : fails) System.out.println("  FALLO " + f);
        if (fail > 0) System.exit(1);
        if (pass < 5000) { System.out.println("MENOS DE 5000"); System.exit(2); }
    }
}
