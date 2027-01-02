package com.devcenterx.teclado;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Pruebas JVM v6: aprendizaje simulado, paridad local, estrés y tiempos. */
public class V6Test {
    static int pass, fail;
    static List<String> fails = new ArrayList<>();
    static void ok(boolean cond, String name) {
        if (cond) pass++; else { fail++; fails.add(name); }
    }
    static void eq(Object got, Object want, String name) {
        ok(want == null ? got == null : want.equals(got),
                name + " -> " + got + " esperaba " + want);
    }

    public static void main(String[] args) {
        long now = System.currentTimeMillis();

        // ---- Conteos "miles" ----
        ok(Smart.dictSizeEs() > 10000, "ES >10000: " + Smart.dictSizeEs());
        ok(Smart.dictSizeEn() > 5000, "EN >5000: " + Smart.dictSizeEn());
        ok(Smart.dictSizePt() > 250, "PT básico: " + Smart.dictSizePt());
        ok(Smart.dictSizeFr() > 250, "FR básico: " + Smart.dictSizeFr());
        ok(Smart.bigramCount() > 5000, "bigramas/trigramas >5000: " + Smart.bigramCount());
        ok(Brain.translateCountEsEn() > 5000, "trad ES-EN >5000: " + Brain.translateCountEsEn());
        ok(Brain.translateCountEsPt() > 300, "trad ES-PT: " + Brain.translateCountEsPt());
        ok(Brain.translateCountEsFr() > 300, "trad ES-FR: " + Brain.translateCountEsFr());
        ok(Lexicon.emojiCount() > 1000, "emojis >1000: " + Lexicon.emojiCount());
        ok(Lexicon.kaomojiCount() > 80, "kaomoji: " + Lexicon.kaomojiCount());
        ok(Lexicon.STICKERS.length >= 30, "pegatinas: " + Lexicon.STICKERS.length);
        ok(Lexicon.gifCount() >= 40, "GIF locales: " + Lexicon.gifCount());
        ok(Lexicon.fusionCombos().size() >= 20, "fusiones: " + Lexicon.fusionCombos().size());
        ok(!Lexicon.emojiSearch("risa").isEmpty(), "buscar emoji risa");
        ok(!Lexicon.emojiSearch("programar").isEmpty(), "buscar emoji programar");

        // ---- Aprendizaje simulado: antes / después ----
        Learn.Model m = new Learn.Model();
        // Antes: no conoce su palabra ni predice su frase.
        List<String> before = Smart.suggestV6("", "es", m, "vamos", "", true, true);
        ok(!before.contains("xochimilco"), "antes no predice xochimilco: " + before);
        String fixBefore = Smart.autocorrectV6("xochimilko", "es", "en", false, m, "normal");
        // Entrena como al escribir: confirma la palabra y la frase varias veces.
        for (int i = 0; i < 6; i++) {
            m.learnWord("xochimilco", false, now);
            m.learnContext("", "vamos", "xochimilco", now);
            m.learnContext("vamos", "a", "xochimilco", now);
            m.learnPhrase("vamos a xochimilco", now);
        }
        List<String> after = Smart.suggestV6("", "es", m, "a", "vamos", true, true);
        ok(after.contains("xochimilco"), "después predice xochimilco: " + after);
        String fixAfter = Smart.autocorrectV6("xochimilko", "es", "en", false, m, "normal");
        eq(fixAfter, "xochimilco", "después corrige hacia su palabra");
        System.out.println("Ejemplo aprendizaje: antes predice " + before
                + " / corrige xochimilko->" + fixBefore
                + " | después predice " + after + " / corrige ->" + fixAfter);
        // Su palabra habitual ya no se "corrige" a otra cosa.
        eq(Smart.autocorrectV6("xochimilco", "es", "en", false, m, "normal"), null,
                "palabra aprendida no se toca");

        // Corrección aceptada sube confianza; rechazada baja y no se repite.
        Learn.Model m2 = new Learn.Model();
        eq(Smart.autocorrectV6("tambien", "es", "", true, m2, "normal"), "también",
                "corrige tambien");
        m2.recordCorrection("tambien", "también", false, now);
        ok(m2.correctionTrust("tambien", "también") < 1, "rechazo baja confianza");
        eq(Smart.autocorrectV6("tambien", "es", "", true, m2, "normal"), null,
                "tras deshacer no insiste");
        m2.recordCorrection("tambien", "también", false, now);
        ok(m2.correctionBlocked("tambien", "también"), "2 rechazos bloquean");
        Learn.Model m3 = new Learn.Model();
        for (int i = 0; i < 3; i++) m3.recordCorrection("grasias", "gracias", true, now);
        ok(m3.correctionTrust("grasias", "gracias") > 1.5, "aceptar sube confianza");
        ok(m3.accuracy() == 1.0, "precisión registrada");

        // Nivel suave: solo acentos/explícitas.
        Learn.Model m4 = new Learn.Model();
        eq(Smart.autocorrectV6("tambien", "es", "", true, m4, "suave"), "también",
                "suave corrige acento");
        eq(Smart.autocorrectV6("escirbir", "es", "quiero", false, m4, "suave"), null,
                "suave no corrige distancia");
        ok(Smart.autocorrectV6("escirbir", "es", "quiero", false, m4, "normal") != null,
                "normal corrige distancia");

        // Diccionario personal y atajos.
        Learn.Model m5 = new Learn.Model();
        ok(m5.addPersonal("Xochimilco"), "añade personal");
        eq(Smart.autocorrectV6("xochimilco", "es", "en", false, m5, "fuerte"), null,
                "personal nunca se corrige");
        ok(m5.addShortcut("dcx", "DevCenterX"), "añade atajo");
        eq(m5.expandShortcut("dcx"), "DevCenterX", "expande atajo");
        List<String> sugShort = Smart.suggestV6("dcx", "es", m5, "", "", true, true);
        ok(sugShort.contains("DevCenterX"), "sugerencia de atajo: " + sugShort);
        ok(m5.removeShortcut("dcx") && m5.expandShortcut("dcx") == null, "borra atajo");

        // Emoji aprendido por contexto.
        Learn.Model m6 = new Learn.Model();
        m6.learnEmoji("gracias", "💚", now);
        m6.learnEmoji("gracias", "💚", now);
        m6.learnEmoji("gracias", "💚", now);
        List<String> sugEmoji = Smart.suggestV6("", "es", m6, "gracias", "", true, true);
        ok(sugEmoji.contains("💚"), "emoji aprendido sugerido: " + sugEmoji);

        // Glide ES/EN/PT/FR + rechazo baja la palabra.
        eq(Smart.glideV6("hola", "es", new Learn.Model(), ""), "hola", "glide es");
        eq(Smart.glideV6("helo", "en", new Learn.Model(), ""), "hello", "glide en");
        ok(Smart.glideV6("obrigado", "pt", new Learn.Model(), "") != null, "glide pt");
        ok(Smart.glideV6("merci", "fr", new Learn.Model(), "") != null, "glide fr");
        Learn.Model mg = new Learn.Model();
        mg.learnGlide("hola", true, now);
        double s1 = mg.wordScore("hola", now);
        mg.learnGlide("hola", false, now);
        ok(mg.wordScore("hola", now) < s1, "glide rechazado baja peso");

        // Traductor: frase, conjugado, PT/FR ida y vuelta, par no soportado.
        eq(Brain.translate("hola", "es-en"), "hello", "trad hola");
        ok(Brain.translate("yo hablo", "es-en").toLowerCase().contains("speak"),
                "trad conjugado: " + Brain.translate("yo hablo", "es-en"));
        ok(Brain.translate("hablo", "es-en").toLowerCase().contains("speak"),
                "trad hablo: " + Brain.translate("hablo", "es-en"));
        eq(Brain.translate("hello", "en-es"), "hola", "trad en-es");
        ok(!Brain.translate("gracias", "es-pt").isEmpty(), "trad es-pt");
        ok(!Brain.translate("obrigado", "pt-es").isEmpty(), "trad pt-es");
        ok(!Brain.translate("gracias", "es-fr").isEmpty(), "trad es-fr");
        ok(!Brain.translate("merci", "fr-es").isEmpty(), "trad fr-es");
        eq(Brain.translate("hola", "pt-fr"), "", "par sin diccionario no finge");
        ok(Brain.isSupportedPair("pt-es") && Brain.isSupportedPair("fr-es"), "pares pt/fr-es");

        // Sugerencias PT/FR básicas.
        ok(Smart.suggestV6("obri", "pt", new Learn.Model(), "", "", true, true)
                .toString().contains("obrigado"), "sugerencia pt");
        ok(Smart.suggestV6("merc", "fr", new Learn.Model(), "", "", true, true)
                .toString().contains("merci"), "sugerencia fr");

        // Datos corruptos: se saltan líneas, se conserva lo bueno.
        Learn.Model good = new Learn.Model();
        good.learnWord("hola", false, now);
        good.addPersonal("Xochimilco");
        good.addShortcut("dcx", "DevCenterX");
        String ser = good.serialize();
        String corrupt = ser + "w\troto\tsin-numero\txyz\n???\n\t\t\nc\tmal\ns\tsolo\n"
                + "w\tmundo\t3\t" + now + "\n";
        Learn.Model parsed = Learn.Model.parse(corrupt);
        ok(parsed.words.containsKey("hola"), "corrupto conserva hola");
        ok(parsed.words.containsKey("mundo"), "corrupto conserva línea buena posterior");
        ok(parsed.personal.contains("Xochimilco"), "corrupto conserva personal");
        eq(parsed.expandShortcut("dcx"), "DevCenterX", "corrupto conserva atajo");
        ok(Learn.Model.parse(null).words.isEmpty(), "parse null seguro");
        ok(Learn.Model.parse("basura sin formato").words.isEmpty(), "parse basura seguro");
        ok(Learn.Model.parse("").words.isEmpty(), "parse vacío seguro");

        // Exportar/importar (fusión) con límites.
        Learn.Model a = new Learn.Model();
        a.learnWord("hola", false, now);
        Learn.Model b = Learn.Model.parse(ser);
        a.merge(b, now);
        ok(a.personal.contains("Xochimilco") && a.expandShortcut("dcx") != null,
                "merge importa personal+atajo");

        // Decaimiento: lo viejo pesa menos que lo reciente.
        Learn.Model md = new Learn.Model();
        md.learnWord("vieja", false, now - 120 * Learn.DAY);
        md.learnWord("nueva", false, now);
        ok(md.wordScore("nueva", now) > md.wordScore("vieja", now), "recencia pesa más");

        // ---- Estrés: miles de tecleos/correcciones/paneles (lógica) ----
        Learn.Model stress = new Learn.Model();
        Random rnd = new Random(42);
        String[] words = {"hola", "gracias", "quiero", "tambien", "escirbir", "xochimilco",
                "computadora", "mensaje", "porfavor", "hello", "thanks", "teh", "obrigado", "merci"};
        long t0 = System.nanoTime();
        int ops = 0;
        for (int i = 0; i < 20000; i++) {
            String w = words[rnd.nextInt(words.length)];
            String lang = i % 7 == 0 ? "en" : i % 11 == 0 ? "pt" : i % 13 == 0 ? "fr" : "es";
            Smart.suggestV6(w.substring(0, Math.min(3, w.length())), lang, stress,
                    "quiero", "", true, true);
            Smart.autocorrectV6(w, lang, "quiero", false, stress, "normal");
            if (i % 3 == 0) stress.learnWord(w, false, now + i);
            if (i % 5 == 0) stress.learnContext("quiero", w, "gracias", now + i);
            if (i % 17 == 0) Smart.glideV6("hola", "es", stress, "");
            if (i % 23 == 0) Brain.translate("hola gracias", "es-en");
            ops++;
        }
        long stressMs = (System.nanoTime() - t0) / 1000000;
        ok(ops == 20000, "estrés 20000 ops sin errores en " + stressMs + " ms");
        ok(stress.words.size() <= Learn.MAX_WORDS
                && stress.bigrams.size() <= Learn.MAX_BIGRAMS
                && stress.trigrams.size() <= Learn.MAX_TRIGRAMS,
                "límites de aprendizaje respetados");
        // Crecimiento descontrolado: 20000 palabras distintas -> poda.
        Learn.Model big = new Learn.Model();
        for (int i = 0; i < 20000; i++)
            big.learnWord("palabra" + letters(i), false, now + i);
        ok(big.words.size() <= Learn.MAX_WORDS,
                "poda a " + Learn.MAX_WORDS + ": " + big.words.size());
        String bigSer = big.serialize();
        ok(bigSer.length() < 600000, "serializado contenido: " + bigSer.length() + " chars");
        ok(Learn.Model.parse(bigSer).words.size() <= Learn.MAX_WORDS, "reparse con límite");

        // ---- Tiempos: sugerencias y autocorrección < 16 ms ----
        Learn.Model tm = new Learn.Model();
        for (int i = 0; i < 500; i++) tm.learnWord(words[i % words.length], false, now);
        // Calentar JIT/clases como el warmUp en segundo plano del teclado.
        for (int i = 0; i < 200; i++) {
            Smart.suggestV6("gra", "es", tm, "muchas", "", true, true);
            Smart.autocorrectV6("tambien", "es", "", true, tm, "normal");
        }
        long ts = System.nanoTime();
        int n = 2000;
        for (int i = 0; i < n; i++)
            Smart.suggestV6("gra", "es", tm, "muchas", "", true, true);
        double sugMs = (System.nanoTime() - ts) / 1e6 / n;
        ts = System.nanoTime();
        for (int i = 0; i < n; i++)
            Smart.autocorrectV6("computdora", "es", "la", false, tm, "normal");
        double fixMs = (System.nanoTime() - ts) / 1e6 / n;
        ts = System.nanoTime();
        for (int i = 0; i < 200; i++)
            Smart.glideV6("grcias", "es", tm, "muchas");
        double glideMs = (System.nanoTime() - ts) / 1e6 / 200;
        System.out.printf("Tiempos JVM: sugerencia %.3f ms, autocorrección %.3f ms, "
                + "glide %.3f ms, estrés 20000 ops %d ms%n", sugMs, fixMs, glideMs, stressMs);
        ok(sugMs < 16, "sugerencia <16ms: " + sugMs);
        ok(fixMs < 16, "autocorrección <16ms: " + fixMs);
        ok(glideMs < 50, "glide razonable: " + glideMs);

        System.out.println("V6Test: " + pass + "/" + (pass + fail) + " aciertos");
        for (String f : fails) System.out.println("  FALLO " + f);
        if (fail > 0) System.exit(1);
    }
    private static String letters(int i) {
        StringBuilder sb = new StringBuilder();
        int x = i;
        do { sb.append((char) ('a' + x % 26)); x /= 26; } while (x > 0);
        return sb.toString();
    }
}
