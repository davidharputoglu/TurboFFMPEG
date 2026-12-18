package fr.turboffmpeg.installer;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstallerLangTest {

    @Test
    void everyLanguageHasAllInstallerKeys() {
        ResourceBundle fr = ResourceBundle.getBundle("installer.messages", Locale.FRENCH);
        Set<String> frKeys = new TreeSet<>(fr.keySet());
        assertEquals(19, Lang.LANGUAGES.size());
        assertEquals(19, (int) Lang.LANGUAGES.stream().distinct().count());
        for (String code : Lang.LANGUAGES) {
            ResourceBundle bundle = ResourceBundle.getBundle("installer.messages", Locale.forLanguageTag(code));
            assertEquals(frKeys, new TreeSet<>(bundle.keySet()), "clés différentes pour " + code);
            assertFalse(Lang.languageName(code).isBlank());
            assertTrue(Lang.flag(code) != null, "drapeau manquant pour " + code);
            for (String key : new TreeSet<>(bundle.keySet())) {
                String value = bundle.getString(key);
                assertFalse(value.isBlank(), "valeur vide pour " + code + "/" + key);
                assertFalse(value.equals(key), "clé non traduite pour " + code + "/" + key);
                assertFalse(value.contains("'"), "apostrophe ASCII pour " + code + "/" + key);
                for (String marker : new String[]{"{0}", "{1}"}) {
                    assertEquals(fr.getString(key).contains(marker), value.contains(marker),
                            "marqueur " + marker + " différent pour " + code + "/" + key);
                }
            }
        }
    }

    @Test
    void languageSwitchingWorksAndMarksRtl() {
        Lang.set("tr");
        assertEquals("tr", Lang.current());
        assertFalse(Lang.t("inst.title").equals("inst.title"));
        assertFalse(Lang.isRtl("tr"));

        Lang.set("ar");
        assertTrue(Lang.isRtl("ar"));
        Lang.set("ug");
        assertTrue(Lang.isRtl("ug"));

        Lang.set("inconnu");
        assertEquals("fr", Lang.current());
    }
}
