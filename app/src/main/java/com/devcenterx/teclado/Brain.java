package com.devcenterx.teclado;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sugerencias, correcciones y traductor 100% locales.
 * Sin red: diccionario propio + palabras aprendidas en el teléfono.
 */
final class Brain {
    private Brain() {}

    static final String[] WORDS = {
        "hola","gracias","por","favor","sí","no","bien","mal","hoy","mañana","ayer","ahora","después","antes",
        "quiero","puedo","puedes","tengo","tienes","estoy","estás","está","estamos","voy","vas","va","vamos",
        "qué","cómo","cuándo","dónde","porque","cuánto","cuál","quién","también","tampoco","siempre","nunca",
        "casa","trabajo","escuela","familia","amigo","amiga","hermano","hermana","mamá","papá","hijo","hija",
        "celular","teléfono","computadora","internet","mensaje","correo","foto","video","videojuego","juego",
        "dinero","precio","cuenta","banco","tienda","mercado","comida","agua","café","pan","carne","pollo",
        "buenos","días","buenas","tardes","noches","feliz","cumpleaños","felicidades","suerte","ánimo",
        "necesito","ayuda","problema","solución","pregunta","respuesta","idea","proyecto","empresa","negocio",
        "cliente","servicio","producto","página","aplicación","programa","código","sistema","archivo","carpeta",
        "grande","pequeño","nuevo","nueva","bueno","buena","mejor","rápido","lento","fácil","difícil","importante",
        "mucho","mucha","poco","poca","todo","toda","nada","algo","alguien","nadie","cada","otro","otra","mismo",
        "llegar","salir","entrar","volver","quedar","seguir","empezar","terminar","hacer","decir","ver","saber",
        "pensar","creer","sentir","vivir","comer","dormir","trabajar","estudiar","jugar","comprar","vender","pagar",
        "enviar","recibir","llamar","escribir","leer","escuchar","hablar","mirar","buscar","encontrar","esperar",
        "lunes","martes","miércoles","jueves","viernes","sábado","domingo","semana","mes","año","hora","minuto",
        "uno","dos","tres","cuatro","cinco","seis","siete","ocho","nueve","diez","cien","mil","primero","segundo",
        "rojo","azul","verde","negro","blanco","amarillo","naranja","rosa","morado","gris","color","diseño","estilo",
        "devcenterx","agentix","teclado","herramienta","herramientas","gratis","premium","oscuro","claro","tema",
        "vale","claro","perfecto","genial","increíble","excelente","listo","lista","hecho","probado","funciona",
        "perdón","disculpa","entiendo","seguro","quizás","tal","vez","ojalá","claro","obvio","exacto","justo",
        "arriba","abajo","izquierda","derecha","cerca","lejos","dentro","fuera","entre","sobre","bajo","desde","hasta",
        "con","sin","para","por","pero","aunque","entonces","además","mientras","según","contra","hacia","durante"
    };

    static final Map<String, String> CORRECTIONS = new HashMap<>();
    static {
        String[][] pairs = {
            {"qeu","que"},{"qe","que"},{"xq","porque"},{"porq","porque"},{"tambien","también"},
            {"despues","después"},{"mas","más"},{"si","sí"},{"esta","está"},{"estan","están"},
            {"telefono","teléfono"},{"codigo","código"},{"pagina","página"},{"aplicacion","aplicación"},
            {"informacion","información"},{"direccion","dirección"},{"numero","número"},{"facil","fácil"},
            {"dificil","difícil"},{"rapido","rápido"},{"miercoles","miércoles"},{"sabado","sábado"},
            {"dia","día"},{"dias","días"},{"manana","mañana"},{"nino","niño"},{"nina","niña"},
            {"graicas","gracias"},{"holaa","hola"},{"buen","buen"},{"aser","hacer"},{"abia","había"},
            {"hiva","iba"},{"vamosa","vamos a"},{"nose","no sé"},{"nosee","no sé"},{"aver","a ver"},
            {"haber","a ver"},{"osea","o sea"},{"enserio","en serio"},{"deverdad","de verdad"}
        };
        for (String[] p : pairs) CORRECTIONS.put(p[0], p[1]);
    }

    static final Map<String, List<String>> NEXT = new HashMap<>();
    static {
        NEXT.put("buenos", Arrays.asList("días", "tardes"));
        NEXT.put("buenas", Arrays.asList("tardes", "noches"));
        NEXT.put("por", Arrays.asList("favor", "eso", "qué"));
        NEXT.put("muchas", Arrays.asList("gracias"));
        NEXT.put("feliz", Arrays.asList("cumpleaños", "día"));
        NEXT.put("quiero", Arrays.asList("que", "ir", "ver"));
        NEXT.put("voy", Arrays.asList("a", "para"));
        NEXT.put("estoy", Arrays.asList("bien", "en", "aquí"));
        NEXT.put("tengo", Arrays.asList("que", "una", "un"));
        NEXT.put("gracias", Arrays.asList("por", "a"));
    }

    static String norm(String s) {
        String n = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "");
    }

    /** Hasta 3 sugerencias: aprendidas primero, luego diccionario. */
    static List<String> suggest(String prefix, Map<String, Integer> learned, String previousWord) {
        List<String> out = new ArrayList<>();
        if (prefix == null || prefix.isEmpty()) {
            if (previousWord != null) {
                List<String> next = NEXT.get(norm(previousWord));
                if (next != null) out.addAll(next);
            }
            for (String w : new String[]{"hola", "gracias", "sí"}) if (!out.contains(w)) out.add(w);
            return out.subList(0, Math.min(3, out.size()));
        }
        String p = norm(prefix);
        List<Map.Entry<String, Integer>> hits = new ArrayList<>();
        for (Map.Entry<String, Integer> e : learned.entrySet()) {
            if (norm(e.getKey()).startsWith(p) && !norm(e.getKey()).equals(p)) hits.add(e);
        }
        hits.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        for (Map.Entry<String, Integer> e : hits) if (out.size() < 3) out.add(e.getKey());
        for (String w : WORDS) {
            if (out.size() >= 3) break;
            if (norm(w).startsWith(p) && !norm(w).equals(p) && !out.contains(w)) out.add(w);
        }
        // Corrección como sugerencia central si existe.
        String fix = CORRECTIONS.get(p);
        if (fix != null && !out.contains(fix)) {
            if (out.size() >= 3) out.remove(out.size() - 1);
            out.add(Math.min(1, out.size()), fix);
        }
        return out;
    }

    static String correctionFor(String word) {
        if (word == null) return null;
        return CORRECTIONS.get(norm(word));
    }

    // ---------------- Traductor local ----------------
    static final Map<String, String> ES_EN = new LinkedHashMap<>();
    static final Map<String, String> ES_PT = new LinkedHashMap<>();
    static final Map<String, String> ES_FR = new LinkedHashMap<>();
    static {
        String[][] en = {
            {"hola","hello"},{"gracias","thank you"},{"por favor","please"},{"sí","yes"},{"no","no"},
            {"buenos días","good morning"},{"buenas tardes","good afternoon"},{"buenas noches","good night"},
            {"feliz cumpleaños","happy birthday"},{"cómo estás","how are you"},{"estoy bien","I am fine"},
            {"te quiero","I love you"},{"nos vemos","see you"},{"hasta luego","see you later"},
            {"casa","house"},{"trabajo","work"},{"escuela","school"},{"familia","family"},{"amigo","friend"},
            {"celular","phone"},{"computadora","computer"},{"mensaje","message"},{"correo","email"},
            {"dinero","money"},{"precio","price"},{"comida","food"},{"agua","water"},{"café","coffee"},
            {"hoy","today"},{"mañana","tomorrow"},{"ayer","yesterday"},{"ahora","now"},{"después","later"},
            {"quiero","I want"},{"necesito","I need"},{"puedo","I can"},{"tengo","I have"},{"voy","I go"},
            {"grande","big"},{"pequeño","small"},{"nuevo","new"},{"bueno","good"},{"mejor","better"},
            {"rápido","fast"},{"fácil","easy"},{"difícil","hard"},{"gratis","free"},{"importante","important"},
            {"uno","one"},{"dos","two"},{"tres","three"},{"cuatro","four"},{"cinco","five"},
            {"rojo","red"},{"azul","blue"},{"verde","green"},{"negro","black"},{"blanco","white"},
            {"ayuda","help"},{"problema","problem"},{"pregunta","question"},{"respuesta","answer"},
            {"empresa","company"},{"negocio","business"},{"cliente","client"},{"servicio","service"},
            {"página","page"},{"aplicación","app"},{"código","code"},{"archivo","file"},{"juego","game"},
            {"semana","week"},{"mes","month"},{"año","year"},{"hora","hour"},{"día","day"},
            {"bien","well"},{"mal","bad"},{"mucho","a lot"},{"poco","little"},{"todo","everything"},
            {"nada","nothing"},{"algo","something"},{"siempre","always"},{"nunca","never"},{"también","also"}
        };
        for (String[] p : en) ES_EN.put(p[0], p[1]);
        String[][] pt = {
            {"hola","olá"},{"gracias","obrigado"},{"por favor","por favor"},{"sí","sim"},{"no","não"},
            {"buenos días","bom dia"},{"buenas noches","boa noite"},{"casa","casa"},{"trabajo","trabalho"},
            {"celular","celular"},{"dinero","dinheiro"},{"comida","comida"},{"agua","água"},{"hoy","hoje"},
            {"mañana","amanhã"},{"quiero","quero"},{"necesito","preciso"},{"grande","grande"},{"nuevo","novo"},
            {"bueno","bom"},{"gratis","grátis"},{"ayuda","ajuda"},{"empresa","empresa"},{"juego","jogo"}
        };
        for (String[] p : pt) ES_PT.put(p[0], p[1]);
        String[][] fr = {
            {"hola","bonjour"},{"gracias","merci"},{"por favor","s'il vous plaît"},{"sí","oui"},{"no","non"},
            {"buenos días","bonjour"},{"buenas noches","bonne nuit"},{"casa","maison"},{"trabajo","travail"},
            {"celular","téléphone"},{"dinero","argent"},{"comida","nourriture"},{"agua","eau"},{"hoy","aujourd'hui"},
            {"mañana","demain"},{"quiero","je veux"},{"necesito","j'ai besoin"},{"grande","grand"},{"nuevo","nouveau"},
            {"bueno","bon"},{"gratis","gratuit"},{"ayuda","aide"},{"empresa","entreprise"},{"juego","jeu"}
        };
        for (String[] p : fr) ES_FR.put(p[0], p[1]);
    }

    /**
     * Traduce frase completa si está en el diccionario; si no, palabra por palabra
     * y deja sin cambio lo desconocido. Honesto: es diccionario local, no nube.
     */
    static String translate(String text, String pair) {
        if (text == null || text.trim().isEmpty()) return "";
        Map<String, String> dict;
        boolean reverse = false;
        switch (pair == null ? "es-en" : pair) {
            case "en-es": dict = ES_EN; reverse = true; break;
            case "es-pt": dict = ES_PT; break;
            case "es-fr": dict = ES_FR; break;
            default: dict = ES_EN;
        }
        String clean = text.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[¿?¡!.,;:()\"]", " ").replaceAll("\\s+", " ").trim();
        if (!reverse && dict.containsKey(clean)) return capitalizeLike(text, dict.get(clean));
        if (reverse) {
            for (Map.Entry<String, String> e : dict.entrySet())
                if (e.getValue().equals(clean)) return capitalizeLike(text, e.getKey());
        }
        String[] words = clean.split("\\s+");
        List<String> out = new ArrayList<>();
        for (int i = 0; i < words.length; i++) {
            // Frases de dos palabras primero.
            if (i + 1 < words.length) {
                String two = words[i] + " " + words[i + 1];
                String hit = reverse ? reverseLookup(dict, two) : dict.get(two);
                if (hit != null) { out.add(hit); i++; continue; }
            }
            String hit = reverse ? reverseLookup(dict, words[i]) : dict.get(words[i]);
            if (hit == null && !reverse) hit = dict.get(norm(words[i]));
            out.add(hit != null ? hit : words[i]);
        }
        return capitalizeLike(text, String.join(" ", out));
    }

    private static String reverseLookup(Map<String, String> dict, String value) {
        for (Map.Entry<String, String> e : dict.entrySet())
            if (e.getValue().equals(value)) return e.getKey();
        return null;
    }

    private static String capitalizeLike(String original, String result) {
        if (result.isEmpty()) return result;
        String t = original.trim();
        if (!t.isEmpty() && Character.isUpperCase(t.charAt(0)))
            return Character.toUpperCase(result.charAt(0)) + result.substring(1);
        return result;
    }
}
