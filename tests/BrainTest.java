package com.devcenterx.teclado;
import java.lang.reflect.*;
import java.util.*;

/** Pruebas JVM v5.1. Con Smart presente prueba lo nuevo; sin él (v5.0) usa la API vieja. */
public class BrainTest {
    static int pass, fail; static List<String> fails = new ArrayList<>();
    static boolean hasSmart;
    static String fix(String w, String lang, String prev) throws Exception {
        if (hasSmart) {
            Method m = Class.forName("com.devcenterx.teclado.Smart")
                .getDeclaredMethod("autocorrect", String.class, String.class, String.class,
                        boolean.class, Map.class);
            m.setAccessible(true);
            Map<String,Integer> learned = new HashMap<>(); learned.put("xochimilco", 5);
            return (String) m.invoke(null, w, lang, prev, prev == null || prev.isEmpty(), learned);
        }
        return "en".equals(lang) ? Brain.correctionForEn(w) : Brain.correctionFor(w);
    }
    static void t(String w, String lang, String prev, String expected) {
        try {
            String got = fix(w, lang, prev);
            boolean ok = expected == null ? got == null : expected.equals(got);
            if (ok) pass++; else { fail++; fails.add(w + " (" + lang + ", prev=" + prev + ") -> " + got + " esperaba " + expected); }
        } catch (Exception e) { fail++; fails.add(w + " EX " + e); }
    }
    @SuppressWarnings("unchecked")
    static List<String> predict(String prev, String prevPrev, String lang) throws Exception {
        if (hasSmart) {
            Method m = Class.forName("com.devcenterx.teclado.Smart").getDeclaredMethod(
                "suggestSmart", String.class, String.class, Map.class, Map.class,
                String.class, String.class, boolean.class, boolean.class);
            m.setAccessible(true);
            return (List<String>) m.invoke(null, "", lang, new HashMap<>(), new HashMap<>(),
                    prev, prevPrev, true, true);
        }
        return Brain.suggest("", new HashMap<>(), prev);
    }
    static void tp(String prev, String prevPrev, String lang, String expectedFirst) {
        try {
            List<String> got = predict(prev, prevPrev, lang);
            if (!got.isEmpty() && expectedFirst.equals(got.get(0))) pass++;
            else { fail++; fails.add("predice tras '" + prevPrev + " " + prev + "' -> " + got + " esperaba " + expectedFirst); }
        } catch (Exception e) { fail++; fails.add("predice EX " + e); }
    }
    static void tg(String path, String lang, String expected) {
        try {
            String got;
            if (hasSmart) {
                Method m = Class.forName("com.devcenterx.teclado.Smart").getDeclaredMethod(
                    "glideSmart", String.class, String.class, Map.class, String.class);
                m.setAccessible(true);
                got = (String) m.invoke(null, path, lang, new HashMap<>(), "");
            } else got = Brain.glide(path, new HashMap<>());
            if (expected.equals(got)) pass++;
            else { fail++; fails.add("glide " + path + " -> " + got + " esperaba " + expected); }
        } catch (Exception e) { fail++; fails.add("glide EX " + e); }
    }
    public static void main(String[] a) throws Exception {
        try { Class.forName("com.devcenterx.teclado.Smart"); hasSmart = true; }
        catch (ClassNotFoundException e) { hasSmart = false; }
        // ES acentos y explícitas
        t("tambien","es","", "también"); t("corazon","es","mi","corazón");
        t("telefono","es","el","teléfono"); t("despues","es","","después");
        t("facil","es","es","fácil"); t("cancion","es","la","canción");
        t("qeu","es","","que"); t("xq","es","","porque"); t("grasias","es","","gracias");
        t("holaa","es","","hola"); t("mexico","es","en","México");
        t("youtube","es","en","YouTube"); t("devcenterx","es","","DevCenterX");
        // ES pegadas / repetidas / distancia / vecinas / transposición
        t("holacomo","es","","hola como"); t("porfavor","es","","por favor");
        t("muchasgracias","es","","muchas gracias"); t("buenastardes","es","","buenas tardes");
        t("graciasss","es","","gracias"); t("hoola","es","","hola");
        t("escirbir","es","quiero","escribir"); t("telefomo","es","el","teléfono");
        t("prueva","es","la","prueba"); t("nesesito","es","","necesito");
        t("computdora","es","la","computadora"); t("mensage","es","el","mensaje");
        t("xochimilko","es","en","xochimilco");
        // ES contexto
        t("que","es","sé","qué"); t("como","es","sabes","cómo");
        t("esta","es","ella","está"); t("si","es","que","sí"); t("mas","es","quiero","más");
        // EN
        t("teh","en","","the"); t("dont","en","I","don't"); t("cant","en","I","can't");
        t("recieve","en","","receive"); t("adress","en","","address");
        t("tomorow","en","","tomorrow"); t("becuse","en","","because");
        t("thnaks","en","","thanks"); t("writting","en","","writing");
        t("freind","en","","friend"); t("enviroment","en","","environment");
        t("i","en","","I"); t("monday","en","on","Monday"); t("thankyou","en","","thank you");
        t("helllo","en","","hello"); t("computr","en","the","computer");
        // NO corregir lo correcto/ambiguo
        t("hola","es","",null); t("gracias","es","muchas",null); t("casa","es","la",null);
        t("esta","es","en",null); t("si","es","sé",null); t("que","es","quiero",null);
        t("como","es","así",null); t("hello","en","",null); t("thanks","en","",null);
        t("house","en","the",null); t("were","en","we",null); t("ill","en","I feel",null);
        t("12345","es","",null); t("hola@mundo","es","",null);
        // Predicción
        tp("buenos","","es","días"); tp("gracias","muchas","es","por");
        tp("quiero","","es","que"); tp("good","","en","morning");
        tp("you","thank","en","very");
        // Glide
        tg("hola","es","hola"); tg("grcias","es","gracias"); tg("telefno","es","teléfono");
        tg("helo","en","hello"); tg("gracias","es","gracias");
        System.out.println((hasSmart ? "v5.1 Smart" : "v5.0 Brain") + ": " + pass + "/" + (pass+fail) + " aciertos");
        for (String f : fails) System.out.println("  FALLO " + f);
        if (hasSmart) {
            Class<?> sm = Class.forName("com.devcenterx.teclado.Smart");
            Method es = sm.getDeclaredMethod("dictSizeEs"); es.setAccessible(true);
            Method en = sm.getDeclaredMethod("dictSizeEn"); en.setAccessible(true);
            System.out.println("Diccionarios locales: ES=" + es.invoke(null) + " EN=" + en.invoke(null));
            // Emoji sugerido
            List<String> s = predict("gracias", "", "es");
            System.out.println("Tras 'gracias' sugiere: " + s);
        }
    }
}
