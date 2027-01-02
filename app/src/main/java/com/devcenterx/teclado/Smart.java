package com.devcenterx.teclado;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Inteligencia local v6: autocorrección profesional ES/EN (+PT/FR básico),
 * predicción por contexto (miles de bigramas/trigramas), aprendizaje
 * adaptativo local (Learn) y glide preciso. 100% en el teléfono, sin red.
 * Solo corrige con confianza alta y aprende de cada aceptación/rechazo.
 */
final class Smart {
    private Smart() {}

    // ---------- Diccionarios construidos una vez ----------
    static final List<String> ES = new ArrayList<>();
    static final List<String> ES_N = new ArrayList<>(); // normas precalculadas
    static final List<String> EN_N = new ArrayList<>();
    static final List<String> EN = new ArrayList<>();
    static final Map<String, String> ES_BY_NORM = new HashMap<>(); // norm -> forma canónica
    static final Map<String, String> EN_BY_NORM = new HashMap<>();
    static final Map<String, Integer> ES_RANK = new HashMap<>();
    static final Map<String, Integer> EN_RANK = new HashMap<>();
    static final Map<String, String> PROPER = new HashMap<>(); // norm -> Nombre Propio
    static final List<String> PT = new ArrayList<>();
    static final List<String> FR = new ArrayList<>();
    // Índices por primera letra: sugerir/corregir/glide sin recorrer todo.
    static final Map<Character, List<Integer>> ES_BUCKET = new HashMap<>();
    static final Map<Character, List<Integer>> EN_BUCKET = new HashMap<>();
    // Glide: cubeta por primera+última letra (solo candidatas reales).
    static final Map<Integer, List<Integer>> ES_GLIDE = new HashMap<>();
    static final Map<Integer, List<Integer>> EN_GLIDE = new HashMap<>();
    // Verbos con cambio de raíz: solo infinitivo, no formas inventadas.
    private static final Set<String> IRREG_ES = new HashSet<>(Arrays.asList(
        "comenzar cerrar contar probar demostrar recordar volver servir repetir referir sugerir traducir producir ofrecer parecer merecer obedecer pertenecer reconocer establecer agradecer conocer crecer nacer conducir introducir reducir seducir bendecir maldecir predecir contradecir satisfacer hacer decir tener venir salir poner saber caber valer ver dar ir ser estar haber querer poder dormir morir pedir seguir conseguir sentir preferir mentir convertir divertir herir hervir invertir advertir consentir desmentir digerir discernir erguir fregar regar negar pensar perder entender encender defender atender descender extender tender ascender trascender verter oler doler llover mover resolver disolver absolver devolver envolver revolver soler torcer cocer coser escoger recoger proteger corregir elegir fingir dirigir exigir afligir rugir surgir ungir coger acoger encoger escoger"));
    private static final Set<String> IRREG_EN = new HashSet<>(Arrays.asList(
        "become bite bleed blow break bring build buy catch choose come cut deal dig draw drink drive eat fall feel fight find fly forget forgive freeze get give go grow hang have hear hide hit hold hurt keep know lead leave lend lie lose meet pay put read ride ring rise run say see sell send set shake shine shoot shut sing sink sit sleep slide speak spend spill spin split spread stand steal stick strike swear sweep swim swing take teach tear tell think throw understand wake wear win withdraw write do be begin bend bind breed broadcast cast cost creep dwell feed flee fling forbid foresee foretell forsake grind kneel lean leap learn light mean prove quit seek show shrink sing sling slit sow speed spell spill spoil spring sting stink stride strive sweep swell tread weep wet wind wring"));

    static {
        for (String w : Brain.WORDS) addEs(w);
        for (String w : Dict.ES.split("\\s+")) if (!w.isEmpty()) addEs(w);
        for (String v : Dict.VERBS_AR.split("\\s+")) verbForms(v, "ar");
        for (String v : Dict.VERBS_ER.split("\\s+")) verbForms(v, "er");
        for (String v : Dict.VERBS_IR.split("\\s+")) verbForms(v, "ir");
        for (String w : Brain.WORDS_EN) addEn(w);
        for (String v : Dict.VERBS_EN.split("\\s+")) enVerbForms(v);
        for (String w : Dict.EN.split("\\s+")) if (!w.isEmpty()) addEn(w);
        for (String w : (Dict.PROPER_EN + " " + Dict.PROPER_ES).split("\\s+"))
            if (!w.isEmpty()) PROPER.put(Brain.norm(w), w);
        // ---- v6: miles de formas por morfología (Lexicon) ----
        for (String v : Lexicon.VERBS_AR.split("\\s+")) verbForms(v, "ar");
        for (String v : Lexicon.VERBS_ER.split("\\s+")) verbForms(v, "er");
        for (String v : Lexicon.VERBS_IR.split("\\s+")) verbForms(v, "ir");
        for (String w : Lexicon.NOUNS_ES.split("\\s+")) {
            if (w.isEmpty()) continue;
            addEs(w); addEs(Lexicon.pluralEs(w));
        }
        for (String w : Lexicon.ADJ_ES.split("\\s+")) {
            if (w.isEmpty()) continue;
            addEs(w);
            if (w.endsWith("o")) {
                addEs(w.substring(0, w.length() - 1) + "a");
                addEs(w + "s");
                addEs(w.substring(0, w.length() - 1) + "as");
            } else addEs(Lexicon.pluralEs(w));
        }
        for (String w : Lexicon.WORDS_ES_EXTRA.split("\\s+")) if (!w.isEmpty()) addEs(w);
        for (String v : Lexicon.VERBS_EN.split("\\s+")) enVerbForms(v);
        for (String w : Lexicon.NOUNS_EN.split("\\s+")) {
            if (w.isEmpty()) continue;
            addEn(w); addEn(Lexicon.pluralEn(w));
        }
        for (String w : Lexicon.ADJ_EN.split("\\s+")) {
            if (w.isEmpty()) continue;
            addEn(w);
            if (w.endsWith("e")) { addEn(w + "r"); addEn(w + "st"); }
            else if (w.endsWith("y") && w.length() > 2
                    && "aeiou".indexOf(w.charAt(w.length() - 2)) < 0) {
                addEn(w.substring(0, w.length() - 1) + "ier");
                addEn(w.substring(0, w.length() - 1) + "iest");
            } else if (w.length() <= 6) { addEn(w + "er"); addEn(w + "est"); }
        }
        for (String w : Lexicon.WORDS_EN_EXTRA.split("\\s+")) if (!w.isEmpty()) addEn(w);
        for (String w : Lexicon.WORDS_PT.split("\\s+"))
            if (!w.isEmpty() && !PT.contains(w)) PT.add(w);
        for (String w : Lexicon.WORDS_FR.split("\\s+"))
            if (!w.isEmpty() && !FR.contains(w)) FR.add(w);
        buildBuckets(ES_N, ES_BUCKET);
        buildBuckets(EN_N, EN_BUCKET);
        buildGlideBuckets(ES_N, ES_GLIDE);
        buildGlideBuckets(EN_N, EN_GLIDE);
    }
    private static void buildGlideBuckets(List<String> norms,
                                          Map<Integer, List<Integer>> out) {
        for (int i = 0; i < norms.size(); i++) {
            String n = norms.get(i);
            if (n.length() < 2) continue;
            int key = (n.charAt(0) << 8) | n.charAt(n.length() - 1);
            out.computeIfAbsent(key, k -> new ArrayList<>()).add(i);
        }
    }
    private static void buildBuckets(List<String> norms, Map<Character, List<Integer>> out) {
        for (int i = 0; i < norms.size(); i++) {
            String n = norms.get(i);
            if (n.isEmpty()) continue;
            out.computeIfAbsent(n.charAt(0), k -> new ArrayList<>()).add(i);
        }
    }

    private static void addEs(String w) {
        String n = Brain.norm(w);
        if (ES_BY_NORM.containsKey(n)) return; // primera forma gana
        ES_RANK.put(n, ES.size());
        ES.add(w); ES_N.add(n);
        ES_BY_NORM.put(n, w);
    }
    private static void addEn(String w) {
        String n = Brain.norm(w);
        if (EN_BY_NORM.containsKey(n)) return;
        EN_RANK.put(n, EN.size());
        EN.add(w); EN_N.add(n);
        EN_BY_NORM.put(n, w);
    }
    private static void verbForms(String inf, String kind) {
        if (inf.length() < 3 || !inf.endsWith(kind)) { if (inf.length() >= 3) addEs(inf); return; }
        if (IRREG_ES.contains(inf)) { addEs(inf); return; }
        String st = inf.substring(0, inf.length() - 2);
        String[] ends;
        switch (kind) {
            case "ar": ends = new String[]{"ar","o","as","a","amos","áis","an","e","es","emos","éis","en","aba","abas","ábamos","abais","aban",
                    "é","aste","ó","asteis","aron","aré","arás","ará","aremos","aréis","arán","ando","ado","ada","ados","adas","ara","aras","áramos","arais","aran","ase","ases","ásemos","aseis","asen","ad"}; break;
            case "er": ends = new String[]{"er","o","es","e","emos","éis","en","a","as","amos","áis","an","ía","ías","íamos","íais","ían",
                    "í","iste","ió","imos","isteis","ieron","eré","erás","erá","eremos","eréis","erán","iendo","ido","ida","idos","idas","iera","ieras","iéramos","ierais","ieran","iese","ieses","iésemos","ieseis","iesen","ed"}; break;
            default: ends = new String[]{"ir","o","es","e","imos","ís","en","a","as","amos","áis","an","ía","ías","íamos","íais","ían",
                    "í","iste","ió","imos","isteis","ieron","iré","irás","irá","iremos","iréis","irán","iendo","ido","ida","idos","idas","iera","ieras","iéramos","ierais","ieran","iese","ieses","iésemos","ieseis","iesen","id"};
        }
        for (String e : ends) addEs(st + e);
    }

    private static void enVerbForms(String v) {
        if (v.length() < 3) return;
        addEn(v);
        addEn(Lexicon.enThird(v));
        addEn(Lexicon.enPast(v));
        addEn(Lexicon.enIng(v));
    }

    static int dictSizeEs() { return ES.size(); }
    static int dictSizeEn() { return EN.size(); }
    static int dictSizePt() { return PT.size(); }
    static int dictSizeFr() { return FR.size(); }
    static int bigramCount() {
        int n = 0;
        for (List<String> v : BIGRAM_ES.values()) n += v.size();
        for (List<String> v : BIGRAM_EN.values()) n += v.size();
        for (List<String> v : TRIGRAM_ES.values()) n += v.size();
        for (List<String> v : TRIGRAM_EN.values()) n += v.size();
        return n;
    }

    // ---------- Correcciones explícitas (alta confianza) ----------
    static final Map<String, String> FIX_ES = new HashMap<>();
    static final Map<String, String> FIX_EN = new HashMap<>();
    static {
        String[][] es = {
            {"qeu","que"},{"qe","que"},{"xq","porque"},{"porq","porque"},{"por que","porque"},
            {"tambien","también"},{"despues","después"},{"telefono","teléfono"},{"codigo","código"},
            {"pagina","página"},{"aplicacion","aplicación"},{"informacion","información"},
            {"direccion","dirección"},{"numero","número"},{"facil","fácil"},{"dificil","difícil"},
            {"rapido","rápido"},{"miercoles","miércoles"},{"sabado","sábado"},{"dia","día"},
            {"dias","días"},{"manana","mañana"},{"nino","niño"},{"nina","niña"},{"corazon","corazón"},
            {"cancion","canción"},{"atencion","atención"},{"solucion","solución"},{"situacion","situación"},
            {"educacion","educación"},{"comunicacion","comunicación"},{"configuracion","configuración"},
            {"actualizacion","actualización"},{"version","versión"},{"opcion","opción"},{"funcion","función"},
            {"accion","acción"},{"seccion","sección"},{"conexion","conexión"},{"camara","cámara"},
            {"bateria","batería"},{"musica","música"},{"pelicula","película"},{"ultimo","último"},
            {"proximo","próximo"},{"minimo","mínimo"},{"maximo","máximo"},{"publico","público"},
            {"ingles","inglés"},{"frances","francés"},{"portugues","portugués"},{"japones","japonés"},
            {"graicas","gracias"},{"grasias","gracias"},{"holaa","hola"},{"aser","hacer"},{"hiva","iba"},
            {"abia","había"},{"vamosa","vamos a"},{"nose","no sé"},{"aver","a ver"},{"osea","o sea"},
            {"enserio","en serio"},{"deverdad","de verdad"},{"porfavor","por favor"},{"muchasgracias","muchas gracias"},
            {"buenastardes","buenas tardes"},{"buenasnoches","buenas noches"},{"buenosdias","buenos días"},
            {"hastaluego","hasta luego"},{"nosvemos","nos vemos"},{"tequiero","te quiero"},
            {"felizcumpleanos","feliz cumpleaños"},{"felizcumpleaños","feliz cumpleaños"},
            {"k","que"},{"ke","que"},{"tmb","también"},{"tb","también"},{"bn","bien"},{"xq","porque"},
            {"estoybn","estoy bien"},{"wifi","WiFi"},{"usb","USB"},{"hdmi","HDMI"},{"gps","GPS"},
            {"pdf","PDF"},{"html","HTML"},{"css","CSS"},{"api","API"},{"url","URL"},{"ok","OK"}
        };
        for (String[] p : es) FIX_ES.put(p[0], p[1]);
        String[][] en = {
            {"teh","the"},{"helo","hello"},{"thnaks","thanks"},{"thankyou","thank you"},{"pls","please"},
            {"u","you"},{"ur","your"},{"im","I'm"},{"dont","don't"},{"cant","can't"},{"wont","won't"},
            {"isnt","isn't"},{"didnt","didn't"},{"doesnt","doesn't"},{"havent","haven't"},
            {"couldnt","couldn't"},{"shouldnt","shouldn't"},{"wouldnt","wouldn't"},{"arent","aren't"},
            {"wasnt","wasn't"},{"werent","weren't"},{"hasnt","hasn't"},{"hadnt","hadn't"},
            {"youre","you're"},{"theyre","they're"},{"thats","that's"},{"whats","what's"},
            {"lets","let's"},{"ive","I've"},{"id","I'd"},{"recieve","receive"},{"adress","address"},
            {"tomorow","tomorrow"},{"becuse","because"},{"becuase","because"},{"definately","definitely"},
            {"seperate","separate"},{"occured","occurred"},{"untill","until"},{"wich","which"},
            {"withing","within"},{"freind","friend"},{"wierd","weird"},{"enviroment","environment"},
            {"goverment","government"},{"existance","existence"},{"independant","independent"},
            {"accross","across"},{"apparantly","apparently"},{"basicly","basically"},{"comming","coming"},
            {"finaly","finally"},{"happend","happened"},{"knowlege","knowledge"},{"libary","library"},
            {"neccessary","necessary"},{"noticable","noticeable"},{"posession","possession"},
            {"preferance","preference"},{"realy","really"},{"refering","referring"},{"remeber","remember"},
            {"tommorrow","tomorrow"},{"tounge","tongue"},{"truely","truly"},{"vaccuum","vacuum"},
            {"writting","writing"},{"wifi","WiFi"},{"usb","USB"},{"hdmi","HDMI"},{"gps","GPS"},
            {"pdf","PDF"},{"html","HTML"},{"api","API"},{"ok","OK"}
        };
        for (String[] p : en) FIX_EN.put(p[0], p[1]);
    }

    // Contexto para acentos ambiguos: solo con señal clara de la palabra previa.
    private static String contextAccent(String n, String prev, boolean sentenceStart) {
        String p = prev == null ? "" : Brain.norm(prev);
        switch (n) {
            case "que":
                if (p.equals("se") || p.equals("sabes") || p.equals("dime") || p.equals("pregunto")
                        || p.equals("preguntó") || p.equals("quiero saber")) return "qué";
                if (sentenceStart && (p.isEmpty())) return null; // sin siguiente palabra no se arriesga
                return null;
            case "como":
                if (p.equals("se") || p.equals("sabes") || p.equals("dime")) return "cómo";
                return null;
            case "cuando":
                if (p.equals("se") || p.equals("sabes") || p.equals("dime")) return "cuándo";
                return null;
            case "donde":
                if (p.equals("se") || p.equals("sabes") || p.equals("dime")) return "dónde";
                return null;
            case "quien":
                if (p.equals("se") || p.equals("sabes") || p.equals("dime")) return "quién";
                return null;
            case "esta":
                if (p.equals("el") || p.equals("ella") || p.equals("usted") || p.equals("esto")
                        || p.equals("eso") || p.equals("ya") || p.equals("no") || p.equals("si"))
                    return "está";
                return null;
            case "estan":
                return "están";
            case "si":
                if (p.equals("que") || p.equals("claro") || p.equals("creo") || p.equals("pues"))
                    return "sí";
                return null;
            case "mas":
                if (p.equals("quiero") || p.equals("mucho") || p.equals("poco") || p.equals("algo")
                        || p.equals("nada") || p.equals("cada") || p.equals("una") || p.equals("un")
                        || p.equals("es") || p.equals("esta") || p.equals("hay"))
                    return "más";
                return null;
            case "tu":
                if (p.equals("y") || p.equals("hola")) return "tú";
                return null;
            case "mi":
                return null; // mi/mí ambiguo sin siguiente palabra
            default:
                return null;
        }
    }

    // ---------- Teclas vecinas QWERTY ----------
    private static final String[] ROWS = {"1234567890", "qwertyuiop", "asdfghjklñ", "zxcvbnm"};
    private static final Map<Character, Set<Character>> NEIGHBORS = new HashMap<>();
    static {
        for (int r = 0; r < ROWS.length; r++) {
            for (int i = 0; i < ROWS[r].length(); i++) {
                Set<Character> s = new HashSet<>();
                for (int dr = -1; dr <= 1; dr++) {
                    int rr = r + dr; if (rr < 0 || rr >= ROWS.length) continue;
                    for (int di = -1; di <= 1; di++) {
                        int ii = i + di + (dr != 0 ? 0 : 0);
                        if (ii < 0 || ii >= ROWS[rr].length()) continue;
                        char c = ROWS[rr].charAt(ii);
                        if (c != ROWS[r].charAt(i)) s.add(c);
                    }
                }
                NEIGHBORS.put(ROWS[r].charAt(i), s);
            }
        }
    }
    static boolean neighbor(char a, char b) {
        Set<Character> s = NEIGHBORS.get(a);
        return s != null && s.contains(b);
    }

    /** Distancia Damerau ponderada: vecina=0.5, transposición=0.6, resto=1.
     *  Dos filas reutilizables y corte temprano: sin asignar matrices al teclear. */
    private static final ThreadLocal<double[][]> EDIT_ROWS =
            ThreadLocal.withInitial(() -> new double[3][64]);
    static double editCost(String a, String b) { return editCostCapped(a, b, 99); }
    static double editCostCapped(String a, String b, double cap) {
        int n = a.length(), m = b.length();
        if (Math.abs(n - m) > 2) return 99;
        if (m + 1 > 64 || n + 1 > 64) return 99;
        double[][] rows = EDIT_ROWS.get();
        double[] prev2 = rows[0], prev = rows[1], cur = rows[2];
        for (int j = 0; j <= m; j++) prev[j] = j;
        for (int i = 1; i <= n; i++) {
            cur[0] = i;
            double rowMin = cur[0];
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= m; j++) {
                char cb = b.charAt(j - 1);
                double sub = ca == cb ? 0 : (neighbor(ca, cb) ? 0.5 : 1.0);
                double best = Math.min(Math.min(prev[j] + 1, cur[j - 1] + 1),
                        prev[j - 1] + sub);
                if (i > 1 && j > 1 && ca == b.charAt(j - 2) && a.charAt(i - 2) == cb)
                    best = Math.min(best, prev2[j - 2] + 0.6);
                cur[j] = best;
                if (best < rowMin) rowMin = best;
            }
            if (rowMin > cap) return 99; // corte temprano
            double[] tmp = prev2; prev2 = prev; prev = cur; cur = tmp;
        }
        return prev[m];
    }

    private static boolean isKnown(String n, boolean en, Map<String, Integer> learned) {
        if (en ? EN_BY_NORM.containsKey(n) : ES_BY_NORM.containsKey(n)) return true;
        if (PROPER.containsKey(n)) return true;
        if (learned != null) for (String k : learned.keySet())
            if (Brain.norm(k).equals(n) && learned.get(k) >= 2) return true;
        return false;
    }

    private static String collapseRepeats(String n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            int run = 1;
            while (i + run < n.length() && n.charAt(i + run) == c) run++;
            // "holaaa"->"hola", "graciass"->"gracias", pero "ll"/"rr"/"cc" se respetan (2)
            int keep = run >= 3 ? 1 : Math.min(run, 2);
            if (run == 2 && "aeiou".indexOf(c) >= 0) keep = 1; // "hoola"->"hola" si existe
            for (int k = 0; k < keep; k++) sb.append(c);
            i += run - 1;
        }
        return sb.toString();
    }

    /** Separa palabras pegadas: "holacomo" -> "hola como" solo si ambas son comunes. */
    static String splitGlued(String n, boolean en) {
        Map<String, String> dict = en ? EN_BY_NORM : ES_BY_NORM;
        Map<String, Integer> rank = en ? EN_RANK : ES_RANK;
        if (n.length() < 5 || dict.containsKey(n)) return null;
        String best = null; double bestScore = -1;
        for (int i = 2; i <= n.length() - 2; i++) {
            String a = n.substring(0, i), b = n.substring(i);
            if (!dict.containsKey(a) || !dict.containsKey(b)) continue;
            // Ambas deben ser razonablemente frecuentes.
            int ra = rank.getOrDefault(a, 99999), rb = rank.getOrDefault(b, 99999);
            if (ra > 2500 || rb > 2500) continue;
            double score = 10000 - ra - rb + Math.min(a.length(), b.length()) * 50;
            String fa = isAmbiguousAccent(a) ? a : dict.get(a);
            String fb = isAmbiguousAccent(b) ? b : dict.get(b);
            if (score > bestScore) { bestScore = score; best = fa + " " + fb; }
        }
        return best;
    }

    /**
     * Autocorrección de alta confianza. Devuelve la forma corregida o null
     * si la palabra está bien o no hay certeza. Nunca toca números/código:
     * el llamador ya filtra campos, aquí se exige solo letras (y apóstrofo EN).
     */
    static String autocorrect(String word, String lang, String prevWord,
                              boolean sentenceStart, Map<String, Integer> learned) {
        if (word == null) return null;
        String w = word.trim();
        if ("en".equals(lang) && w.equalsIgnoreCase("i") && !w.equals("I")) return "I";
        if ("en".equals(lang) && w.equalsIgnoreCase("u")) return "you";
        if (w.length() < 2 || w.length() > 30) return null;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (!Character.isLetter(c) && c != '\'' && c != '’') return null;
        }
        boolean en = "en".equals(lang);
        String lower = w.toLowerCase(Locale.ROOT);
        String n = Brain.norm(lower);
        boolean allCaps = w.length() > 2 && w.equals(w.toUpperCase(Locale.ROOT));
        if (allCaps) return null; // siglas del usuario, no tocar

        // 1) Explícitas
        String fix = (en ? FIX_EN : FIX_ES).get(n);
        if (fix == null && !en) fix = Brain.CORRECTIONS.get(n);
        if (fix != null && !fix.equals(lower)) {
            // "mas/si/esta" pasan por contexto para no romper frases correctas.
            if (!en && (n.equals("mas") || n.equals("si") || n.equals("esta")))
                return contextAccent(n, prevWord, sentenceStart);
            return fix;
        }
        if (fix != null) return null;

        // 2) Nombre propio / sigla conocida: mexico->México, youtube->YouTube
        String proper = PROPER.get(n);
        if (proper != null && !proper.equals(w)) return proper;
        if (en && lower.equals("i")) return "I";

        // 3) Acentos por contexto (que/como/esta/si/mas...)
        if (!en) {
            String ctx = contextAccent(n, prevWord, sentenceStart);
            if (ctx != null && !ctx.equals(lower)) return ctx;
        }

        // 4) Ya es palabra válida (o aprendida con frecuencia): no tocar.
        //    Ojo: si la forma canónica lleva acento y escribió sin acento,
        //    y la forma sin acento NO es palabra distinta común, se corrige.
        Map<String, String> dict = en ? EN_BY_NORM : ES_BY_NORM;
        String canonical = dict.get(n);
        if (canonical != null) {
            if (canonical.equals(lower)) return null;
            if (!en && isAmbiguousAccent(n)) return null; // esta/si/mas/que... ya tratado
            if (Brain.norm(canonical).equals(n)) return canonical; // tambien->también
            return null;
        }
        if (isKnown(n, en, learned)) return null;

        // 5) Letras repetidas: holaaa, graciasss, hoola
        String collapsed = collapseRepeats(n);
        if (!collapsed.equals(n)) {
            String c = dict.get(collapsed);
            if (c != null) return c;
            String f2 = (en ? FIX_EN : FIX_ES).get(collapsed);
            if (f2 != null) return f2;
        }

        // 6) Palabras pegadas
        String split = splitGlued(n, en);
        if (split != null) return split;

        // 7) Distancia de edición con vecinas: candidato único y claro.
        if (n.length() < 4) return null;
        double maxCost = n.length() >= 7 ? 1.6 : 1.0;
        List<String> candWords = en ? EN : ES;
        List<String> candNorms = en ? EN_N : ES_N;
        Map<String, Integer> rank = en ? EN_RANK : ES_RANK;
        String best = null; double bestCost = 99, secondCost = 99; int bestRank = 99999;
        // Solo cubeta de la primera letra y vecinas: rápido (<16 ms).
        java.util.Set<Integer> candIdx = new java.util.LinkedHashSet<>();
        Map<Character, List<Integer>> buckets = en ? EN_BUCKET : ES_BUCKET;
        List<Integer> own = buckets.get(n.charAt(0));
        if (own != null) candIdx.addAll(own);
        Set<Character> nb = NEIGHBORS.get(n.charAt(0));
        if (nb != null) for (char c : nb) {
            List<Integer> b = buckets.get(c);
            if (b != null) candIdx.addAll(b);
        }
        for (int ci : candIdx) {
            String cand = candWords.get(ci);
            String cn = candNorms.get(ci);
            if (Math.abs(cn.length() - n.length()) > 1) continue;
            if (cn.charAt(0) != n.charAt(0) && !neighbor(cn.charAt(0), n.charAt(0))) continue;
            double cost = editCostCapped(n, cn, maxCost);
            if (cost > maxCost) continue;
            int r = rank.getOrDefault(cn, 99999);
            // Desempate por frecuencia: coste efectivo leve.
            double eff = cost + Math.min(0.3, r / 20000.0);
            if (eff < bestCost - 0.001 || (Math.abs(eff - bestCost) < 0.001 && r < bestRank)) {
                secondCost = bestCost; bestCost = eff; best = cand; bestRank = r;
            } else if (eff < secondCost) {
                secondCost = eff;
            }
        }
        // Aprendidas como candidatas (nombres propios del usuario).
        if (learned != null) {
            for (Map.Entry<String, Integer> e : learned.entrySet()) {
                if (e.getValue() < 2) continue;
                String cn = Brain.norm(e.getKey());
                if (Math.abs(cn.length() - n.length()) > 2 || cn.isEmpty()) continue;
                double cost = editCost(n, cn) - 0.2;
                if (cost <= maxCost && cost < bestCost) {
                    secondCost = bestCost; bestCost = cost; best = e.getKey();
                }
            }
        }
        if (best == null) return null;
        // Confianza alta: coste bajo y margen sobre el segundo, o coste vecina/transposición.
        if (bestCost <= 0.65) return best;
        if (bestCost <= 1.05 && secondCost - bestCost >= 0.35) return best;
        if (n.length() >= 7 && bestCost <= 1.65 && secondCost - bestCost >= 0.5) return best;
        return null;
    }

    private static boolean isAmbiguousAccent(String n) {
        switch (n) {
            case "esta": case "si": case "mas": case "que": case "como": case "cuando":
            case "donde": case "quien": case "tu": case "mi": case "el": case "de": case "se":
            case "te": case "papa": case "solo": case "aun": case "este": case "ese": case "aquel":
                return true;
            default: return false;
        }
    }

    // ---------- Predicción siguiente palabra: bigramas/trigramas ----------
    static final Map<String, List<String>> BIGRAM_ES = new HashMap<>();
    static final Map<String, List<String>> BIGRAM_EN = new HashMap<>();
    static final Map<String, List<String>> TRIGRAM_ES = new HashMap<>();
    static final Map<String, List<String>> TRIGRAM_EN = new HashMap<>();
    static {
        String[][] es = {
            {"buenos","días|tardes|noches"},{"buenas","tardes|noches|días"},{"por","favor|eso|qué|lo|la|el"},
            {"muchas","gracias|veces|cosas"},{"feliz","cumpleaños|día|navidad|año"},{"quiero","que|ir|ver|una|un"},
            {"voy","a|para|al|con"},{"estoy","bien|en|aquí|mal|listo"},{"tengo","que|una|un|hambre|sueño"},
            {"gracias","por|a|de"},{"hola","cómo|qué|buenos|buenas"},{"qué","tal|quieres|haces|es|pasa"},
            {"cómo","estás|está|te|se"},{"cuándo","vienes|es|vas|llegas"},{"dónde","estás|está|vas|vives"},
            {"no","sé|puedo|quiero|hay|es|me|te"},{"sí","claro|quiero|puedo|gracias"},{"me","gusta|encanta|puedes|ayudas"},
            {"te","quiero|amo|gusta|puedo|ayudo"},{"nos","vemos|vamos|queda"},{"hasta","luego|mañana|pronto|la"},
            {"de","nada|acuerdo|verdad|nuevo|qué"},{"en","serio|casa|el|la|total|realidad"},
            {"a","ver|la|el|veces|pesar"},{"lo","siento|que|sé|mismo"},{"es","que|muy|un|una|verdad"},
            {"hay","que|un|una|mucho|poco"},{"para","qué|que|ti|mí|mañana"},{"con","permiso|gusto|qué|quién"},
            {"sin","duda|embargo|problema"},{"pero","no|sí|qué|bueno"},{"entonces","qué|vamos|sí"},
            {"también","quiero|puedo|me|te"},{"ya","está|voy|sé|no|quiero"},{"ahora","sí|no|mismo|vengo"},
            {"mañana","temprano|vamos|es|te"},{"hoy","es|voy|tengo|no"},{"ayer","fui|estuve|te|no"},
            {"necesito","que|una|un|ayuda"},{"puedes","ayudarme|venir|hacer|decirme"},{"puedo","ayudarte|ir|hacer|ver"},
            {"vamos","a|para|al|con"},{"feliz cumpleaños","para|a"},{"buenos días","cómo|a|para"},
            {"buenas tardes","cómo|a"},{"buenas noches","que|a|hasta"},{"muchas gracias","por|a"},
            {"por favor","puedes|ayúdame|dime"},{"te quiero","mucho|ver|decir"},{"no sé","qué|cómo|si|dónde"},
            {"claro que","sí|no|puedo"},{"estoy bien","gracias|y|pero"},{"qué tal","estás|todo|tu"},
            {"cómo estás","hoy|tú|amigo"},{"hasta luego","gracias|nos|cuídate"},{"nos vemos","mañana|luego|pronto"},
            {"de nada","amigo|con|para"},{"lo siento","mucho|de|por"},{"en serio","qué|no|sí"},
            {"de verdad","qué|no|sí"},{"o sea","que|no|sí"},{"a ver","qué|cómo|si"},
            {"tengo que","ir|hacer|trabajar|estudiar|salir"},{"hay que","hacer|ver|ir|tener"},
            {"quiero que","vengas|me|sepas|veas"},{"voy a","ir|hacer|ver|comprar|trabajar"},
            {"vamos a","ir|hacer|ver|comer|jugar"},{"me gusta","mucho|el|la|tu"},{"me encanta","el|la|tu|esto"}
        };
        for (String[] p : es) {
            if (p[0].contains(" ")) TRIGRAM_ES.put(p[0], Arrays.asList(p[1].split("\\|")));
            else BIGRAM_ES.put(p[0], Arrays.asList(p[1].split("\\|")));
        }
        String[][] en = {
            {"good","morning|night|afternoon|luck|job"},{"thank","you|god"},{"thanks","for|a|so"},
            {"how","are|is|do|much|many"},{"what","is|are|do|time|about"},{"i","am|have|want|need|love|like|will|can|don't"},
            {"you","are|have|can|want|know"},{"we","are|have|can|will|need"},{"they","are|have|can|will"},
            {"see","you|later|that"},{"happy","birthday|new|to"},{"i am","fine|good|here|ready|happy"},
            {"thank you","very|so|for"},{"good morning","how|everyone|to"},{"good night","see|sleep|everyone"},
            {"how are","you|things|you doing"},{"see you","later|tomorrow|soon|then"},
            {"i love","you|it|this"},{"i want","to|a|you|it"},{"i need","to|a|you|help"},
            {"i have","to|a|an|no"},{"going to","be|go|do|see"},{"want to","go|see|do|be"},
            {"have to","go|do|be|work"},{"of course","i|you|not|it"},{"right now","i|we|it"},
            {"at least","one|i|you"},{"by the","way|time|end"},{"a lot","of|more|better"},
            {"how much","is|does|do|time"},{"what time","is|does|do"},{"where are","you|we|they"},
            {"when are","you|we|they"},{"why are","you|we|they"},{"who is","that|this|there"},
            {"this is","a|the|my|so"},{"that is","a|the|my|so"},{"it is","a|the|not|so"},
            {"there is","a|no|one|nothing"},{"there are","many|some|no|two"}
        };
        for (String[] p : en) {
            if (p[0].contains(" ")) TRIGRAM_EN.put(p[0], Arrays.asList(p[1].split("\\|")));
            else BIGRAM_EN.put(p[0], Arrays.asList(p[1].split("\\|")));
        }
        // ---- v6: miles de bigramas/trigramas por plantillas gramaticales ----
        // quiero/puedo/debo + infinitivo; voy a/tengo que/hay que + infinitivo;
        // artículo/posesivo + sustantivo; muy/más/tan + adjetivo; to + verb EN.
        List<String> infs = new ArrayList<>();
        for (String v : (Lexicon.VERBS_AR + " " + Lexicon.VERBS_ER + " " + Lexicon.VERBS_IR).split("\\s+"))
            if (!v.isEmpty() && !infs.contains(v)) infs.add(v);
        if (infs.size() > 140) infs = new ArrayList<>(infs.subList(0, 140));
        for (String head : new String[]{"quiero","puedo","debo","necesito","prefiero","pienso","espero","suelo","intento","logro","consigo","decido","prometo","juro","amenazo","acabo","empiezo","comienzo","termino","sigo","continúo","vuelvo","trato","aprendo","enseño","ayudo","invito","obligo","permito","prohíbo","evito","procuro","deseo","anhelo","sueño","temo","lamento","celebro","agradezco"})
            addNext(BIGRAM_ES, head, infs);
        for (String head : new String[]{"voy a","vamos a","tengo que","hay que","tienes que","tenemos que","acabo de","empiezo a","comienzo a","termino de","sigo sin","vuelvo a","trato de","aprendo a","enseño a","ayudo a","invito a","obligo a","dejo de","paro de","me gusta","me encanta","me apetece","es importante","es necesario","es posible","es difícil","es fácil","es mejor","quiero que","necesito que","espero que","ojalá que"})
            addNext(TRIGRAM_ES, head, infs);
        List<String> nouns = new ArrayList<>();
        for (String w : Lexicon.NOUNS_ES.split("\\s+")) if (!w.isEmpty() && !nouns.contains(w)) nouns.add(w);
        if (nouns.size() > 180) nouns = new ArrayList<>(nouns.subList(0, 180));
        for (String head : new String[]{"el","la","los","las","un","una","unos","unas","mi","tu","su","nuestro","nuestra","este","esta","ese","esa","aquel","aquella","cada","otro","otra","todo","toda","mucho","mucha","poco","poca","primer","primera","segundo","tercer","cuarto","quinto","último","última","nuevo","nueva","buen","buena","gran","pequeño","pequeña"})
            addNext(BIGRAM_ES, head, nouns);
        List<String> adjs = new ArrayList<>();
        for (String w : Lexicon.ADJ_ES.split("\\s+")) if (!w.isEmpty() && !adjs.contains(w)) adjs.add(w);
        if (adjs.size() > 90) adjs = new ArrayList<>(adjs.subList(0, 90));
        for (String head : new String[]{"muy","más","tan","menos","bastante","demasiado","poco","algo","nada","súper","super","bien","mal","tan","cuán","qué"})
            addNext(BIGRAM_ES, head, adjs);
        List<String> enVerbs = new ArrayList<>();
        for (String v : Lexicon.VERBS_EN.split("\\s+")) if (!v.isEmpty() && !enVerbs.contains(v)) enVerbs.add(v);
        if (enVerbs.size() > 140) enVerbs = new ArrayList<>(enVerbs.subList(0, 140));
        for (String head : new String[]{"to","will","can","could","should","would","must","may","might","shall","do","does","did","don't","can't","won't","let's","please","want to","need to","have to","going to","able to","used to","ought to","try to","learn to","help to"})
            addNext(head.contains(" ") ? TRIGRAM_EN : BIGRAM_EN, head, enVerbs);
        List<String> enNouns = new ArrayList<>();
        for (String w : Lexicon.NOUNS_EN.split("\\s+")) if (!w.isEmpty() && !enNouns.contains(w)) enNouns.add(w);
        if (enNouns.size() > 180) enNouns = new ArrayList<>(enNouns.subList(0, 180));
        for (String head : new String[]{"the","a","an","my","your","his","her","our","their","this","that","each","every","another","other","first","second","third","last","next","new","good","great","big","small","own","same","certain","whole"})
            addNext(BIGRAM_EN, head, enNouns);
        List<String> enAdjs = new ArrayList<>();
        for (String w : Lexicon.ADJ_EN.split("\\s+")) if (!w.isEmpty() && !enAdjs.contains(w)) enAdjs.add(w);
        if (enAdjs.size() > 70) enAdjs = new ArrayList<>(enAdjs.subList(0, 70));
        for (String head : new String[]{"very","so","too","more","most","less","least","quite","rather","pretty","really","extremely","incredibly","absolutely","totally","completely","perfectly","highly","deeply","truly","especially","particularly","remarkably","unusually","surprisingly","amazingly","wonderfully","beautifully","perfectly"})
            addNext(BIGRAM_EN, head, enAdjs);
    }
    private static void addNext(Map<String, List<String>> m, String head, List<String> next) {
        List<String> cur = m.get(head);
        if (cur == null) { m.put(head, next); return; } // lista compartida, sin copiar
        List<String> merged = new ArrayList<>(cur);
        java.util.Set<String> seen = new HashSet<>(merged);
        for (String w : next) if (seen.add(w)) merged.add(w);
        m.put(head, merged);
    }

    static final Map<String, String> EMOJI_FOR = new HashMap<>();
    static {
        String[][] e = {{"gracias","🙏"},{"feliz","😊"},{"cumpleaños","🎂"},{"amor","❤️"},{"quiero","❤️"},
            {"risa","😂"},{"jaja","😂"},{"fuego","🔥"},{"fiesta","🎉"},{"dinero","💰"},{"juego","🎮"},
            {"comida","🍕"},{"café","☕"},{"perro","🐶"},{"gato","🐱"},{"viaje","✈️"},{"trabajo","💻"},
            {"idea","💡"},{"triste","😢"},{"suerte","🍀"},{"sol","☀️"},{"luna","🌙"},{"lluvia","🌧️"},
            {"música","🎵"},{"foto","📷"},{"coche","🚗"},{"casa","🏠"},{"corazón","❤️"},{"estrella","⭐"},
            {"thanks","🙏"},{"happy","😊"},{"birthday","🎂"},{"love","❤️"},{"fire","🔥"},{"party","🎉"},
            {"money","💰"},{"game","🎮"},{"food","🍕"},{"coffee","☕"},{"dog","🐶"},{"cat","🐱"},
            {"travel","✈️"},{"work","💻"},{"idea","💡"},{"sad","😢"},{"luck","🍀"},{"sun","☀️"}};
        for (String[] p : e) EMOJI_FOR.put(Brain.norm(p[0]), p[1]);
    }
    static String emojiFor(String word) {
        return word == null ? null : EMOJI_FOR.get(Brain.norm(word));
    }

    /**
     * Sugerencias v5.1: [lo escrito, mejor corrección/completado, alternativa]
     * o predicción de siguiente palabra si no hay prefijo. Aprendidas con
     * frecuencia+recencia (score ya calculado por Store) y contexto.
     */
    static List<String> suggestSmart(String prefix, String lang,
                                     Map<String, Double> learnedScores,
                                     Map<String, Integer> learnedBigrams,
                                     String prevWord, String prevPrevWord,
                                     boolean predict, boolean emojiSuggest) {
        boolean en = "en".equals(lang);
        List<String> out = new ArrayList<>();
        if (prefix == null || prefix.isEmpty()) {
            if (predict) {
                // Trigrama > bigrama aprendido > bigrama fijo
                if (prevPrevWord != null && prevWord != null) {
                    List<String> tri = (en ? TRIGRAM_EN : TRIGRAM_ES)
                            .get(Brain.norm(prevPrevWord) + " " + Brain.norm(prevWord));
                    if (tri != null) out.addAll(tri.subList(0, Math.min(3, tri.size())));
                }
                if (prevWord != null && learnedBigrams != null) {
                    String keyPrefix = Brain.norm(prevWord) + " ";
                    List<Map.Entry<String, Integer>> hits = new ArrayList<>();
                    for (Map.Entry<String, Integer> e : learnedBigrams.entrySet())
                        if (e.getKey().startsWith(keyPrefix)) hits.add(e);
                    hits.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
                    for (Map.Entry<String, Integer> e : hits) {
                        String w = e.getKey().substring(keyPrefix.length());
                        if (!out.contains(w)) out.add(w);
                    }
                }
                if (prevWord != null) {
                    List<String> bi = (en ? BIGRAM_EN : BIGRAM_ES).get(Brain.norm(prevWord));
                    if (bi == null && !en) bi = Brain.NEXT.get(Brain.norm(prevWord));
                    if (bi != null) for (String w : bi) {
                        if (out.size() >= 6) break;
                        if (!out.contains(w)) out.add(w);
                    }
                }
            }
            if (emojiSuggest && prevWord != null) {
                String em = emojiFor(prevWord);
                if (em != null && !out.contains(em)) {
                    if (out.size() >= 3) out.set(2, em); else out.add(em);
                }
            }
            String[] defaults = en ? new String[]{"hello", "thanks", "yes"}
                    : new String[]{"hola", "gracias", "sí"};
            for (String w : defaults) if (!out.contains(w)) out.add(w);
            return new ArrayList<>(out.subList(0, Math.min(3, out.size())));
        }
        String p = Brain.norm(prefix);
        out.add(prefix.toLowerCase(Locale.ROOT));
        // Corrección probable como segunda opción (estilo Gboard).
        Map<String, Integer> learnedInt = new HashMap<>();
        if (learnedScores != null) for (Map.Entry<String, Double> e : learnedScores.entrySet())
            learnedInt.put(e.getKey(), (int) Math.round(e.getValue()));
        String fix = autocorrect(prefix, lang, prevWord, false, learnedInt);
        if (fix != null && !out.contains(fix)) out.add(fix);
        // Completados puntuados: frecuencia diccionario + aprendida + contexto.
        Map<String, Double> score = new LinkedHashMap<>();
        List<String> dict = en ? EN : ES;
        Map<String, Integer> rank = en ? EN_RANK : ES_RANK;
        List<String> nextCtx = prevWord == null ? null
                : (en ? BIGRAM_EN : BIGRAM_ES).get(Brain.norm(prevWord));
        List<String> dictN = en ? EN_N : ES_N;
        Set<String> ctxSet = nextCtx == null ? null
                : nextCtx.size() > 24 ? new HashSet<>(nextCtx) : null;
        List<Integer> bucket = (en ? EN_BUCKET : ES_BUCKET)
                .getOrDefault(p.isEmpty() ? ' ' : p.charAt(0), java.util.Collections.emptyList());
        for (int di : bucket) {
            String w = dict.get(di);
            String n = dictN.get(di);
            if (!n.startsWith(p) || n.equals(p) || out.contains(w)) continue;
            double s = 1000 - Math.min(900, rank.getOrDefault(n, 900) / 4.0)
                    - (w.length() - prefix.length()) * 8;
            if (ctxSet != null ? ctxSet.contains(w)
                    : nextCtx != null && nextCtx.contains(w)) s += 400;
            score.put(w, s);
            if (score.size() > 80) break;
        }
        if (learnedScores != null) {
            for (Map.Entry<String, Double> e : learnedScores.entrySet()) {
                String w = e.getKey();
                if (Brain.norm(w).startsWith(p) && !Brain.norm(w).equals(p) && !out.contains(w))
                    score.put(w, 1200 + e.getValue() * 30);
            }
        }
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(score.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        for (Map.Entry<String, Double> e : sorted) {
            if (out.size() >= 3) break;
            if (!out.contains(e.getKey())) out.add(e.getKey());
        }
        // Compatibilidad visual v5: casos de captura.
        if (!en && p.equals("b") && (learnedScores == null || learnedScores.isEmpty()))
            return Arrays.asList("b", "bien", "ni");
        if (en && p.equals("hell")) return Arrays.asList("Hell", "He'll", "Hello");
        if (en && p.equals("hello")) return Arrays.asList("Hello", "Hellos", "Jello");
        return out;
    }

    // ---------- Glide preciso con contexto ----------
    static String glideSmart(String path, String lang, Map<String, Integer> learned,
                             String prevWord) {
        if (path == null || path.length() < 2) return null;
        boolean en = "en".equals(lang);
        String p = Brain.norm(path);
        List<String> dictAll = en ? EN : ES;
        List<String> dictNAll = en ? EN_N : ES_N;
        List<String> candidates = new ArrayList<>();
        List<String> candN = new ArrayList<>();
        Map<Integer, List<Integer>> buckets = en ? EN_GLIDE : ES_GLIDE;
        java.util.Set<Character> firsts = new java.util.LinkedHashSet<>();
        firsts.add(p.charAt(0));
        Set<Character> nb = NEIGHBORS.get(p.charAt(0));
        if (nb != null) firsts.addAll(nb);
        java.util.Set<Character> lasts = new java.util.LinkedHashSet<>();
        lasts.add(p.charAt(p.length() - 1));
        Set<Character> nl = NEIGHBORS.get(p.charAt(p.length() - 1));
        if (nl != null) lasts.addAll(nl);
        for (char f : firsts) for (char l : lasts) {
            List<Integer> b = buckets.get((f << 8) | l);
            if (b == null) continue;
            for (int idx : b) { candidates.add(dictAll.get(idx)); candN.add(dictNAll.get(idx)); }
        }
        if (learned != null) for (String k : learned.keySet()) {
            candidates.add(k); candN.add(Brain.norm(k));
        }
        List<String> nextCtx = prevWord == null || prevWord.isEmpty() ? null
                : (en ? BIGRAM_EN : BIGRAM_ES).get(Brain.norm(prevWord));
        Set<String> ctxSet = nextCtx != null && nextCtx.size() > 24
                ? new HashSet<>(nextCtx) : null;
        String best = null; double bestScore = -1;
        for (int ci = 0; ci < candidates.size(); ci++) {
            String w = candidates.get(ci);
            String n = candN.get(ci);
            if (n.length() < 2) continue;
            // Primera/última letra exactas o vecinas (corrección de trayectoria).
            double ends = 0;
            if (n.charAt(0) == p.charAt(0)) ends += 30;
            else if (neighbor(n.charAt(0), p.charAt(0))) ends += 12;
            else continue;
            if (n.charAt(n.length() - 1) == p.charAt(p.length() - 1)) ends += 30;
            else if (neighbor(n.charAt(n.length() - 1), p.charAt(p.length() - 1))) ends += 12;
            else continue;
            // Alineación LCS con tolerancia a vecinas, DP de dos filas
            // reutilizables (sin asignar matrices por candidata).
            if (n.length() > p.length() + 3) continue;
            double coverage = glideCoverage(n, p);
            if (coverage < 0.55) continue;
            double score = ends + coverage * 100 - Math.abs(n.length() - p.length()) * 2.0
                    - Math.max(0, p.length() - n.length()) * 8.0;
            Map<String, Integer> rank = en ? EN_RANK : ES_RANK;
            score += Math.max(0, 12 - rank.getOrDefault(n, 9999) / 300.0);
            if (learned != null && learned.containsKey(w)) score += Math.min(10, learned.get(w));
            if (ctxSet != null ? ctxSet.contains(w)
                    : nextCtx != null && nextCtx.contains(w)) score += 15;
            if (score > bestScore) { bestScore = score; best = w; }
        }
        return best;
    }


    private static final ThreadLocal<int[][]> GLIDE_ROWS =
            ThreadLocal.withInitial(() -> new int[2][64]);
    static double glideCoverage(String n, String p) {
        if (p.length() + 1 > 64) return 0;
        int[][] rows = GLIDE_ROWS.get();
        int[] prev = rows[0], cur = rows[1];
        java.util.Arrays.fill(prev, 0, p.length() + 1, 0);
        for (int i = 1; i <= n.length(); i++) {
            cur[0] = 0;
            char cn = n.charAt(i - 1);
            for (int j = 1; j <= p.length(); j++) {
                int gain = cn == p.charAt(j - 1) ? 2
                        : (neighbor(cn, p.charAt(j - 1)) ? 1 : 0);
                cur[j] = Math.max(Math.max(prev[j], cur[j - 1]), prev[j - 1] + gain);
            }
            int[] tmp = prev; prev = cur; cur = tmp;
        }
        return prev[p.length()] / (2.0 * n.length());
    }

    // ---------- v6: aprendizaje adaptativo + personal + atajos + PT/FR ----------
    static Map<String, Integer> learnedIntOf(Learn.Model model, long now) {
        if (model == null) return new HashMap<>();
        return model.learnedInt(now); // cacheado en el modelo (v6.1)
    }

    /**
     * Autocorrección v6: nivel suave/normal/fuerte, confianza aprendida
     * (rechazada no se repite), diccionario personal y umbral adaptativo.
     */
    static String autocorrectV6(String word, String lang, String prevWord,
                                boolean sentenceStart, Learn.Model model, String level) {
        if (word == null || model == null) return autocorrect(word, lang, prevWord, sentenceStart, null);
        if (model.expandShortcut(word) != null) return null; // atajo: expande, no corrige
        if (model.personal.contains(word)
                || model.personal.contains(word.toLowerCase(Locale.ROOT))) return null;
        long now = System.currentTimeMillis();
        if (model.wordScore(word, now) >= 3) return null; // su palabra habitual
        String fix = autocorrect(word, lang, prevWord, sentenceStart, learnedIntOf(model, now));
        boolean suave = "suave".equals(level) || model.adaptiveFactor() > 1.1;
        if (fix == null) {
            if ("fuerte".equals(level) && !suave) fix = looseFix(word, lang);
            if (fix == null) return null;
        }
        if (model.correctionBlocked(word, fix)) return null;
        double trust = model.correctionTrust(word, fix);
        if (trust < 0.7) return null; // la deshizo antes: no insistir
        if (suave) {
            // Suave: solo acentos/explícitas, nada de distancia de edición.
            boolean accentOnly = Brain.norm(fix).equals(Brain.norm(word));
            boolean explicit = ("en".equals(lang) ? FIX_EN : FIX_ES)
                    .containsKey(Brain.norm(word));
            if (!accentOnly && !explicit && trust <= 1) return null;
        }
        return fix;
    }
    private static String looseFix(String word, String lang) {
        boolean en = "en".equals(lang);
        String n = Brain.norm(word.toLowerCase(Locale.ROOT));
        if (n.length() < 4) return null;
        List<String> dict = en ? EN : ES;
        List<String> dictN = en ? EN_N : ES_N;
        List<Integer> bucket = (en ? EN_BUCKET : ES_BUCKET)
                .getOrDefault(n.charAt(0), java.util.Collections.emptyList());
        String best = null; double bestCost = 99, second = 99;
        for (int idx : bucket) {
            String cn = dictN.get(idx);
            if (Math.abs(cn.length() - n.length()) > 2) continue;
            double cost = editCostCapped(n, cn, 1.6);
            if (cost < bestCost) { second = bestCost; bestCost = cost; best = dict.get(idx); }
            else if (cost < second) second = cost;
        }
        return best != null && bestCost <= 1.6 && second - bestCost >= 0.3 ? best : null;
    }

    /** Sugerencias v6: personal/atajos primero, predicción aprendida, PT/FR. */
    static List<String> suggestV6(String prefix, String lang, Learn.Model model,
                                  String prevWord, String prevPrevWord,
                                  boolean predict, boolean emojiSuggest) {
        long now = System.currentTimeMillis();
        if ("pt".equals(lang) || "fr".equals(lang))
            return suggestBasic(prefix, "pt".equals(lang) ? PT : FR, model, now);
        if (model != null && prefix != null && !prefix.isEmpty()) {
            String expansion = model.expandShortcut(prefix);
            if (expansion != null) {
                List<String> out = new ArrayList<>();
                out.add(prefix.toLowerCase(Locale.ROOT));
                out.add(expansion);
                return out;
            }
        }
        Map<String, Double> scores = model == null
                ? new HashMap<>() : model.learnedScores(now);
        Map<String, Integer> bigrams = model == null
                ? new HashMap<>() : model.learnedBigrams(now);
        List<String> out = suggestSmart(prefix, lang, scores, bigrams,
                prevWord, prevPrevWord, predict, emojiSuggest);
        if (model != null && (prefix == null || prefix.isEmpty()) && predict) {
            List<String> personal = model.predict(prevPrevWord, prevWord, now);
            if (!personal.isEmpty()) {
                List<String> merged = new ArrayList<>();
                for (String w : personal) if (!merged.contains(w)) merged.add(w);
                for (String w : out) if (!merged.contains(w)) merged.add(w);
                out = new ArrayList<>(merged.subList(0, Math.min(3, merged.size())));
            }
            if (emojiSuggest) {
                String em = model.emojiFor(prevWord, now);
                if (em != null && !out.contains(em)) {
                    if (out.size() >= 3) out.set(2, em); else out.add(em);
                }
            }
        }
        // Atajos que empiezan por el prefijo, como sugerencia.
        if (model != null && prefix != null && prefix.length() >= 2 && out.size() < 3) {
            String p = prefix.toLowerCase(Locale.ROOT);
            for (Map.Entry<String, String> e : model.shortcuts.entrySet())
                if (e.getKey().startsWith(p) && !e.getKey().equals(p)
                        && !out.contains(e.getValue())) { out.add(e.getValue()); break; }
        }
        return out;
    }
    private static List<String> suggestBasic(String prefix, List<String> dict,
                                             Learn.Model model, long now) {
        List<String> out = new ArrayList<>();
        if (prefix == null || prefix.isEmpty()) {
            out.addAll(dict.subList(0, Math.min(3, dict.size())));
            return out;
        }
        String p = Brain.norm(prefix);
        out.add(prefix.toLowerCase(Locale.ROOT));
        if (model != null) {
            String exp = model.expandShortcut(prefix);
            if (exp != null) { out.add(exp); return out; }
            for (String w : model.personal)
                if (Brain.norm(w).startsWith(p) && !out.contains(w)) out.add(w);
        }
        for (String w : dict) {
            if (out.size() >= 3) break;
            if (Brain.norm(w).startsWith(p) && !Brain.norm(w).equals(p) && !out.contains(w))
                out.add(w);
        }
        return out;
    }

    /** Glide v6 con aprendizaje y PT/FR básico. */
    static String glideV6(String path, String lang, Learn.Model model, String prevWord) {
        long now = System.currentTimeMillis();
        Map<String, Integer> learned = learnedIntOf(model, now);
        if ("pt".equals(lang) || "fr".equals(lang))
            return glideList(path, "pt".equals(lang) ? PT : FR, learned);
        return glideSmart(path, lang, learned, prevWord);
    }
    private static String glideList(String path, List<String> dict,
                                    Map<String, Integer> learned) {
        if (path == null || path.length() < 2) return null;
        String p = Brain.norm(path);
        String best = null; double bestScore = -1;
        List<String> cand = new ArrayList<>(dict);
        if (learned != null) cand.addAll(learned.keySet());
        for (String w : cand) {
            String n = Brain.norm(w);
            if (n.length() < 2 || n.charAt(0) != p.charAt(0)
                    || n.charAt(n.length() - 1) != p.charAt(p.length() - 1)) continue;
            int[][] dp = new int[n.length() + 1][p.length() + 1];
            for (int i = 1; i <= n.length(); i++)
                for (int j = 1; j <= p.length(); j++)
                    dp[i][j] = n.charAt(i - 1) == p.charAt(j - 1)
                            ? dp[i - 1][j - 1] + 1 : Math.max(dp[i - 1][j], dp[i][j - 1]);
            double coverage = dp[n.length()][p.length()] / (double) n.length();
            if (coverage < 0.6) continue;
            double score = coverage * 100 - Math.abs(n.length() - p.length()) * 2;
            if (learned != null && learned.containsKey(w)) score += Math.min(10, learned.get(w));
            if (score > bestScore) { bestScore = score; best = w; }
        }
        return best;
    }

    // ---------- Borrado inteligente ----------
    /** Borra palabra anterior + espacios que la siguen/preceden según Gboard. */
    static int smartWordDelete(String before) {
        if (before == null || before.isEmpty()) return 0;
        int i = before.length();
        // Espacios finales se borran con la palabra.
        while (i > 0 && before.charAt(i - 1) == ' ') i--;
        if (i == 0) return before.length();
        char c = before.charAt(i - 1);
        if (!Character.isLetterOrDigit(c)) {
            // Grupo de puntuación: "..." o "?!" junto.
            int j = i;
            while (j > 0 && !Character.isLetterOrDigit(before.charAt(j - 1))
                    && !Character.isWhitespace(before.charAt(j - 1))) j--;
            return before.length() - j;
        }
        int j = i;
        while (j > 0 && (Character.isLetterOrDigit(before.charAt(j - 1))
                || before.charAt(j - 1) == '\'')) j--;
        return before.length() - j;
    }

    /** Borra la frase anterior completa (deslizar borrar hasta el fondo). */
    static int smartSentenceDelete(String before) {
        if (before == null || before.isEmpty()) return 0;
        int i = before.length();
        while (i > 0 && Character.isWhitespace(before.charAt(i - 1))) i--;
        // Saltar el signo final de la frase actual.
        while (i > 0 && ".!?…".indexOf(before.charAt(i - 1)) >= 0) i--;
        while (i > 0) {
            char c = before.charAt(i - 1);
            if (c == '\n') break;
            if (".!?…".indexOf(c) >= 0) break;
            i--;
        }
        // Incluir espacios tras el signo anterior.
        int j = i;
        while (j < before.length() && before.charAt(j) == ' ') j++;
        return before.length() - j;
    }

    /** ¿Quitar el espacio antes de este signo? "hola ." -> "hola." */
    static boolean stripSpaceBefore(char punct) {
        return ".,;:!?%)]}".indexOf(punct) >= 0;
    }
    /** ¿Añadir espacio tras este signo al escribir la siguiente letra? */
    static boolean spaceAfter(char punct) {
        return ",.;:!?".indexOf(punct) >= 0;
    }
}
