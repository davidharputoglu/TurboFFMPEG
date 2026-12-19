package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class RuneScriptTest {

    private static String cp(String runes) {
        return runes.codePoints().mapToObj(c -> Integer.toHexString(c)).collect(Collectors.joining(" "));
    }

    @Test
    void defaultWordsMatchTamga() {
        assertEquals("10c45 10c07 10c3c 10c1c", cp(RuneScript.transliterate("TÜRK")));
        assertEquals("10c00 10c1e 10c1e 10c00 10c34", cp(RuneScript.transliterate("ALLAH")));
        assertEquals("10c45 10c07 10c3c 10c1a 10c03 10c18 10c00", cp(RuneScript.transliterate("TÜRKİYE")));
        assertEquals("10c22 10c06 10c34 10c00 10c22 10c00 10c13 20 10c3d 10c00 10c09",
                cp(RuneScript.transliterate("MOHAMED S.A.V.")));
        assertEquals("10c03 10c3d 10c1e 10c00 10c22", cp(RuneScript.transliterate("İSLAM")));
    }

    @Test
    void handlesLowercaseAccentsAndSpecialLetters() {
        assertEquals("10c45 10c07 10c3c 10c1a 10c32 10c00 20 10c0f 10c07 10c41 10c03 10c07 10c32",
                cp(RuneScript.transliterate("Türkçe ğüşiöç")));
        assertEquals("10c1a 10c3e 10c00 10c3c 10c1a 10c3e 10c00 10c3e 20 10c34 10c3d",
                cp(RuneScript.transliterate("Xerxes x")));
        assertEquals("", RuneScript.transliterate(""));
        assertEquals("", RuneScript.transliterate(null));
    }

    @Test
    void keepsExistingRunesAndDefaultsList() {
        String runes = "\uD803\uDC00\uD803\uDC03";
        assertTrue(RuneScript.hasRunes(runes));
        assertEquals(runes, RuneScript.transliterate(runes));
        assertFalse(RuneScript.hasRunes("TÜRK"));
        assertEquals(List.of("TÜRK", "ALLAH", "TÜRKİYE", "MOHAMED S.A.V.", "İSLAM"), RuneScript.DEFAULT_WORDS);
    }
}
