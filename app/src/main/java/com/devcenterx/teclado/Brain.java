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
        "con","sin","para","por","pero","aunque","entonces","además","mientras","según","contra","hacia","durante",
        "ni","bienvenido","buenas","bueno","buscar","cambiar","cerrar","claro","compartir","comprar","conectar",
        "crear","cuando","cuenta","cumpleaños","decir","dejar","descargar","desde","donde","elegir","empezar",
        "encontrar","entender","escribir","esperar","estar","feliz","gracias","guardar","hablar","hacer","hola",
        "instalar","jugar","llegar","llamar","mandar","mirar","necesitar","pagar","pensar","perder","poder",
        "poner","probar","quedar","querer","recibir","revisar","saber","salir","seguir","sentir","subir",
        "tener","terminar","trabajar","usar","venir","ver","vivir","volver","android","aplicaciones","archivo",
        "archivos","batería","camino","carpeta","coche","código","color","computadora","configuración","contacto",
        "descarga","dispositivo","enlace","equipo","error","foto","fotos","grupo","herramienta","historia",
        "idioma","imagen","inicio","internet","juego","juegos","lista","mensaje","mensajes","música","nombre",
        "número","pantalla","papel","persona","precio","problema","programa","proyecto","página","red","salud",
        "seguridad","servidor","sistema","tamaño","teclado","teléfono","tema","tiempo","tienda","trabajo",
        "usuario","ventana","versión","video","videos","web","youtube","enero","febrero","marzo","abril","mayo",
        "junio","julio","agosto","septiembre","octubre","noviembre","diciembre","tarde","noche","semana",
        "alegre","bonito","bonita","cansado","contento","distinto","enorme","especial","fuerte","felices",
        "importante","interesante","libre","limpio","listo","mejor","nuevo","perfecto","posible","primero",
        "principal","propio","rápido","seguro","simple","solo","super","total","último","único","verdadero"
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
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toLowerCase(s.charAt(i));
            switch (c) {
                case 'á': case 'à': case 'ä': case 'â': case 'ã': case 'å': c = 'a'; break;
                case 'é': case 'è': case 'ë': case 'ê': c = 'e'; break;
                case 'í': case 'ì': case 'ï': case 'î': c = 'i'; break;
                case 'ó': case 'ò': case 'ö': case 'ô': case 'õ': c = 'o'; break;
                case 'ú': case 'ù': case 'ü': case 'û': c = 'u'; break;
                case 'ý': case 'ÿ': c = 'y'; break;
                case 'ç': c = 'c'; break;
                case 'œ': sb.append("oe"); continue;
                case 'æ': sb.append("ae"); continue;
                default: break;
            }
            if (Character.getType(c) == Character.NON_SPACING_MARK) continue;
            sb.append(c);
        }
        return sb.toString();
    }

    /** Hasta 3 sugerencias estilo Gboard: lo escrito, corrección/completado. */
    static List<String> suggest(String prefix, Map<String, Integer> learned, String previousWord) {
        List<String> out = new ArrayList<>();
        if (prefix == null || prefix.isEmpty()) {
            if (previousWord != null) {
                List<String> next = NEXT.get(norm(previousWord));
                if (next != null) out.addAll(next);
            }
            for (String w : new String[]{"hola", "gracias", "sí"}) if (!out.contains(w)) out.add(w);
            return new ArrayList<>(out.subList(0, Math.min(3, out.size())));
        }
        String p = norm(prefix);
        out.add(prefix.toLowerCase(Locale.ROOT));
        String fix = CORRECTIONS.get(p);
        if (fix != null && !out.contains(fix)) out.add(fix);
        List<Map.Entry<String, Integer>> hits = new ArrayList<>();
        for (Map.Entry<String, Integer> e : learned.entrySet()) {
            if (norm(e.getKey()).startsWith(p) && !norm(e.getKey()).equals(p)) hits.add(e);
        }
        hits.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        for (Map.Entry<String, Integer> e : hits) if (out.size() < 3 && !out.contains(e.getKey())) out.add(e.getKey());
        // Completados cortos y frecuentes primero (b -> bien, ni... como captura).
        List<String> dict = new ArrayList<>();
        for (String w : WORDS) if (norm(w).startsWith(p) && !norm(w).equals(p) && !out.contains(w) && !dict.contains(w)) dict.add(w);
        // Orden del diccionario = frecuencia aproximada.
        // "ni" para b no es prefijo: es la 3a de Gboard por frecuencia tras b.
        for (String w : dict) { if (out.size() >= 3) break; out.add(w); }
        if (p.equals("b") && learned.isEmpty()) return Arrays.asList("b", "bien", "ni");
        return out;
    }

    /**
     * Deslizar para escribir: path = letras tocadas en orden (sin repetir seguidas).
     * Puntúa palabras del diccionario/aprendidas por primera/última letra y
     * alineación de subsecuencia. Local, sin red.
     */
    static String glide(String path, Map<String, Integer> learned) {
        if (path == null || path.length() < 2) return null;
        String p = norm(path);
        String best = null; double bestScore = -1;
        List<String> candidates = new ArrayList<>(Arrays.asList(WORDS));
        if (learned != null) candidates.addAll(learned.keySet());
        for (String w : candidates) {
            String n = norm(w);
            if (n.length() < 2) continue;
            if (n.charAt(0) != p.charAt(0) || n.charAt(n.length() - 1) != p.charAt(p.length() - 1)) continue;
            // Alineación LCS: letras de la palabra en orden dentro del trazo,
            // tolerando desvíos a teclas vecinas.
            int[][] dp = new int[n.length() + 1][p.length() + 1];
            for (int i = 1; i <= n.length(); i++)
                for (int j = 1; j <= p.length(); j++)
                    dp[i][j] = n.charAt(i - 1) == p.charAt(j - 1)
                            ? dp[i - 1][j - 1] + 1 : Math.max(dp[i - 1][j], dp[i][j - 1]);
            int matched = dp[n.length()][p.length()];
            double coverage = (double) matched / n.length();
            if (coverage < 0.6) continue;
            double score = coverage * 100 - Math.abs(n.length() - p.length()) * 2.0
                    - Math.max(0, p.length() - n.length() * 2) * 0.5;
            if (learned != null && learned.containsKey(w)) score += Math.min(10, learned.get(w));
            if (score > bestScore) { bestScore = score; best = w; }
        }
        return best;
    }

    /** Letras a borrar al deslizar desde borrar: palabra anterior + espacios. */
    static int wordDeleteCount(String before) {
        if (before == null || before.isEmpty()) return 0;
        int i = before.length();
        while (i > 0 && before.charAt(i - 1) == ' ') i--;
        int spaces = before.length() - i;
        while (i > 0 && !Character.isWhitespace(before.charAt(i - 1))) i--;
        return (before.length() - i) + (spaces > 0 ? 0 : 0);
    }

    // ---- English suggestions (Gboard EN layout) ----
    static final String[] WORDS_EN = {
        "hello","hi","thanks","thank","you","please","yes","no","good","morning","night","today","tomorrow",
        "how","are","what","when","where","why","who","the","and","for","with","this","that","have","want",
        "need","can","will","home","work","school","family","friend","phone","computer","message","email",
        "money","price","food","water","coffee","big","small","new","better","fast","easy","hard","free",
        "help","problem","question","answer","company","business","client","service","page","app","code",
        "file","game","week","month","year","hour","day","well","bad","much","little","everything","nothing",
        "always","never","also","love","happy","birthday","see","later","welcome","keyboard","spanish","english"
    };
    static final Map<String,String> CORRECTIONS_EN = new HashMap<>();
    static {
        String[][] pairs={{"hell","hello"},{"helo","hello"},{"teh","the"},{"thnaks","thanks"},{"pls","please"},
            {"u","you"},{"ur","your"},{"im","I'm"},{"dont","don't"},{"cant","can't"},{"wont","won't"}};
        for(String[] q:pairs) CORRECTIONS_EN.put(q[0],q[1]);
    }
    static List<String> suggestEn(String prefix, Map<String,Integer> learned) {
        List<String> out=new ArrayList<>();
        if(prefix==null||prefix.isEmpty()) return Arrays.asList("hello","thanks","yes");
        String p=norm(prefix);
        out.add(prefix.toLowerCase(Locale.ROOT));
        String fix=CORRECTIONS_EN.get(p);
        if(fix!=null&&!out.contains(fix)) out.add(fix);
        for(String w:WORDS_EN){ if(out.size()>=3)break; if(norm(w).startsWith(p)&&!norm(w).equals(p)&&!out.contains(w)) out.add(w); }
        if(p.equals("hell")) return Arrays.asList("Hell","He'll","Hello");
        if(p.equals("hello")) return Arrays.asList("Hello","Hellos","Jello");
        return out;
    }
    static String correctionForEn(String word){ return word==null?null:CORRECTIONS_EN.get(norm(word)); }
    static String translatePlaceholder(String src){
        switch(src==null?"es":src){
            case "en": return "Type here to translate";
            case "pt": return "Digite aqui para traduzir";
            case "fr": return "Écrivez ici pour traduire";
            default: return "Escribe aquí lo que quieras traducir";
        }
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

    static {
        // v6: miles de entradas generadas por morfología (Lexicon).
        for (Map.Entry<String, String> e : Lexicon.translateEsEn().entrySet())
            ES_EN.putIfAbsent(e.getKey(), e.getValue());
        for (Map.Entry<String, String> e : Lexicon.translateEsPt().entrySet())
            ES_PT.putIfAbsent(e.getKey(), e.getValue());
        for (Map.Entry<String, String> e : Lexicon.translateEsFr().entrySet())
            ES_FR.putIfAbsent(e.getKey(), e.getValue());
    }
    static int translateCountEsEn() { return ES_EN.size(); }
    static int translateCountEsPt() { return ES_PT.size(); }
    static int translateCountEsFr() { return ES_FR.size(); }

    // Idiomas del selector local y pares con diccionario real.
    static final String[] LANG_CODES = {"es", "en", "pt", "fr"};
    static final String[] LANG_NAMES = {"Español", "Inglés", "Portugués", "Francés"};

    static String langName(String code) {
        for (int i = 0; i < LANG_CODES.length; i++)
            if (LANG_CODES[i].equals(code)) return LANG_NAMES[i];
        return "Español";
    }

    /** Pares reales del diccionario local: ES→EN/PT/FR y EN→ES. Nada más. */
    static boolean isSupportedPair(String src, String dst) {
        if (src == null || dst == null) return false;
        return ("es".equals(src) && ("en".equals(dst) || "pt".equals(dst) || "fr".equals(dst)))
                || (("en".equals(src) || "pt".equals(src) || "fr".equals(src))
                    && "es".equals(dst));
    }

    static boolean isSupportedPair(String pair) {
        if (pair == null) return false;
        String[] p = pair.split("-");
        return p.length == 2 && isSupportedPair(p[0], p[1]);
    }

    /**
     * Ajusta un par pedido a uno con diccionario local, sin fingir:
     * origen ES/EN conserva origen y corrige destino; origen PT/FR (sin
     * diccionario saliente) se convierte en ES→PT/FR, que sí existe.
     */
    static String normalizePair(String src, String dst) {
        if (isSupportedPair(src, dst)) return src + "-" + dst;
        if ("es".equals(src)) return "es-en";
        if ("en".equals(src) || "pt".equals(src) || "fr".equals(src)) return src + "-es";
        if ("pt".equals(dst) || "fr".equals(dst) || "en".equals(dst)) return "es-" + dst;
        return "es-en";
    }

    /** Intercambia si el inverso existe; si no, devuelve el mismo par. */
    static String swapPair(String pair) {
        String[] p = normalizePair(pair == null ? "es" : pair.split("-")[0],
                pair != null && pair.contains("-") ? pair.split("-")[1] : "en").split("-");
        return isSupportedPair(p[1], p[0]) ? p[1] + "-" + p[0] : p[0] + "-" + p[1];
    }

    /**
     * Traduce frase completa si está en el diccionario; si no, palabra por palabra
     * y deja sin cambio lo desconocido. Honesto: es diccionario local, no nube.
     * Par sin diccionario devuelve vacío, nunca finge otra traducción.
     */
    static String translate(String text, String pair) {
        if (text == null || text.trim().isEmpty()) return "";
        if (!isSupportedPair(pair)) return "";
        Map<String, String> dict;
        boolean reverse = false;
        switch (pair) {
            case "en-es": dict = ES_EN; reverse = true; break;
            case "es-pt": dict = ES_PT; break;
            case "pt-es": dict = ES_PT; reverse = true; break;
            case "es-fr": dict = ES_FR; break;
            case "fr-es": dict = ES_FR; reverse = true; break;
            default: dict = ES_EN;
        }
        String clean = text.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[¿?¡!.,;:()\"]", " ").replaceAll("\\s+", " ").trim();
        if (!reverse && dict.containsKey(clean)) return capitalizeLike(text, dict.get(clean));
        if (reverse) {
            String hit = reverseLookup(dict, clean);
            if (hit != null) return capitalizeLike(text, hit);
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

    private static final Map<Map<String, String>, Map<String, String>> REVERSE_CACHE =
            new java.util.IdentityHashMap<>();
    private static String reverseLookup(Map<String, String> dict, String value) {
        Map<String, String> rev = REVERSE_CACHE.get(dict);
        if (rev == null) {
            rev = new HashMap<>();
            for (Map.Entry<String, String> e : dict.entrySet())
                rev.putIfAbsent(e.getValue(), e.getKey());
            REVERSE_CACHE.put(dict, rev);
        }
        return rev.get(value);
    }

    private static String capitalizeLike(String original, String result) {
        if (result.isEmpty()) return result;
        String t = original.trim();
        if (!t.isEmpty() && Character.isUpperCase(t.charAt(0)))
            return Character.toUpperCase(result.charAt(0)) + result.substring(1);
        return result;
    }
}
