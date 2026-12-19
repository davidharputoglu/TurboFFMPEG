package fr.turboffmpeg.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Écriture en runes turciques (alphabet des inscriptions de l'Orkhon, U+10C00–U+10C48).
 * Portage Java des règles de TAMGA (src/runes.js), elles-mêmes identiques au jeu Akbuzat.
 */
public final class RuneScript {

    public static final List<String> DEFAULT_WORDS = List.of("TÜRK", "ALLAH", "TÜRKİYE", "MOHAMED S.A.V.", "İSLAM");

    private static final String VOWELS_BACK = "aıou";
    private static final String VOWELS_FRONT = "eiöü";
    private static final int RUNE_A = 0x10C00, RUNE_I = 0x10C03, RUNE_O = 0x10C06, RUNE_OE = 0x10C07;

    private static final Map<Character, int[]> PAIRS = new HashMap<>();
    private static final Map<Character, Integer> SINGLES = new HashMap<>();
    private static final Map<String, Integer> CLUSTERS = new HashMap<>();
    private static final Map<Character, Character> CASE = new HashMap<>();
    private static final Map<Character, Character> ACCENTS = new HashMap<>();

    static {
        for (char c : new char[]{'b', 'v', 'f', 'w'}) {
            PAIRS.put(c, new int[]{0x10C09, 0x10C0B});
        }
        PAIRS.put('g', new int[]{0x10C0D, 0x10C0F});
        PAIRS.put('ğ', new int[]{0x10C0D, 0x10C0F});
        PAIRS.put('d', new int[]{0x10C11, 0x10C13});
        PAIRS.put('y', new int[]{0x10C16, 0x10C18});
        PAIRS.put('l', new int[]{0x10C1E, 0x10C20});
        PAIRS.put('n', new int[]{0x10C23, 0x10C24});
        PAIRS.put('r', new int[]{0x10C3A, 0x10C3C});
        PAIRS.put('s', new int[]{0x10C3D, 0x10C3E});
        PAIRS.put('ş', new int[]{0x10C3F, 0x10C41});
        PAIRS.put('t', new int[]{0x10C43, 0x10C45});

        SINGLES.put('m', 0x10C22);
        SINGLES.put('p', 0x10C2F);
        SINGLES.put('ç', 0x10C32);
        SINGLES.put('c', 0x10C32);
        SINGLES.put('j', 0x10C32);
        SINGLES.put('z', 0x10C14);

        CLUSTERS.put("nt", 0x10C26);
        CLUSTERS.put("lt", 0x10C21);
        CLUSTERS.put("nç", 0x10C28);
        CLUSTERS.put("ng", 0x10C2D);
        CLUSTERS.put("ny", 0x10C2A);

        CASE.put('İ', 'i');
        CASE.put('I', 'i');
        CASE.put('Ö', 'ö');
        CASE.put('Ü', 'ü');
        CASE.put('Ç', 'ç');
        CASE.put('Ş', 'ş');
        CASE.put('Ğ', 'ğ');
        CASE.put('Â', 'a');
        CASE.put('â', 'a');
        CASE.put('Î', 'i');
        CASE.put('î', 'i');
        CASE.put('Û', 'u');
        CASE.put('û', 'u');

        String[][] accents = {
                {"e", "éèêëəäæ"}, {"a", "àáãå"}, {"i", "íìï"}, {"o", "óòôõ"},
                {"ö", "œø"}, {"u", "úù"}, {"y", "ÿý"}, {"n", "ñ"}
        };
        for (String[] row : accents) {
            for (char c : row[1].toCharArray()) {
                ACCENTS.put(c, row[0].charAt(0));
            }
        }
    }

    private RuneScript() {
    }

    public static boolean hasRunes(String text) {
        if (text == null) {
            return false;
        }
        return text.codePoints().anyMatch(c -> c >= 0x10C00 && c <= 0x10C4F);
    }

    private static boolean isVowel(char ch) {
        return VOWELS_BACK.indexOf(ch) >= 0 || VOWELS_FRONT.indexOf(ch) >= 0;
    }

    private static boolean isK(char ch) {
        return ch == 'k' || ch == 'q' || ch == 'h' || ch == 'x';
    }

    private static boolean isLetter(char ch) {
        return isVowel(ch) || PAIRS.containsKey(ch) || SINGLES.containsKey(ch) || isK(ch);
    }

    private static String normalize(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            char c = CASE.getOrDefault(ch, Character.toLowerCase(ch));
            c = ACCENTS.getOrDefault(c, c);
            out.append(c);
        }
        return out.toString();
    }

    private static char vowelNear(char[] w, int j) {
        for (int i = j + 1; i < w.length; i++) {
            if (isVowel(w[i])) {
                return w[i];
            }
        }
        for (int i = j - 1; i >= 0; i--) {
            if (isVowel(w[i])) {
                return w[i];
            }
        }
        return 'a';
    }

    private static int kForm(char v) {
        if (v == 'a') {
            return 0x10C34;
        }
        if (v == 'ı') {
            return 0x10C36;
        }
        if (v == 'o' || v == 'u') {
            return 0x10C38;
        }
        if (v == 'ö' || v == 'ü') {
            return 0x10C1C;
        }
        return 0x10C1A;
    }

    private static String wordRunes(char[] w) {
        StringBuilder out = new StringBuilder();
        int j = 0;
        while (j < w.length) {
            char ch = w[j];
            String pair = j + 1 < w.length ? "" + ch + w[j + 1] : "";
            if (!pair.isEmpty() && CLUSTERS.containsKey(pair)) {
                out.appendCodePoint(CLUSTERS.get(pair));
                j += 2;
                continue;
            }
            if (isVowel(ch)) {
                if (ch == 'a' || ch == 'e') {
                    out.appendCodePoint(RUNE_A);
                } else if (ch == 'ı' || ch == 'i') {
                    out.appendCodePoint(RUNE_I);
                } else if (ch == 'o' || ch == 'u') {
                    out.appendCodePoint(RUNE_O);
                } else {
                    out.appendCodePoint(RUNE_OE);
                }
            } else if (PAIRS.containsKey(ch)) {
                boolean front = VOWELS_FRONT.indexOf(vowelNear(w, j)) >= 0;
                out.appendCodePoint(PAIRS.get(ch)[front ? 1 : 0]);
            } else if (SINGLES.containsKey(ch)) {
                out.appendCodePoint(SINGLES.get(ch));
            } else if (isK(ch)) {
                char v = vowelNear(w, j);
                out.appendCodePoint(kForm(v));
                if (ch == 'x') {
                    out.appendCodePoint(PAIRS.get('s')[VOWELS_FRONT.indexOf(v) >= 0 ? 1 : 0]);
                }
            }
            j++;
        }
        return out.toString();
    }

    /** Écrit un texte latin en runes, mots séparés par une espace. */
    public static String transliterate(String text) {
        if (text == null) {
            return "";
        }
        if (hasRunes(text)) {
            return text;
        }
        String t = normalize(text).replace(".", "").replace("'", "").replace("’", "");
        List<String> words = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (isLetter(ch)) {
                current.append(ch);
            } else if (current.length() > 0) {
                words.add(wordRunes(current.toString().toCharArray()));
                current.setLength(0);
            }
        }
        if (current.length() > 0) {
            words.add(wordRunes(current.toString().toCharArray()));
        }
        return String.join(" ", words);
    }
}
