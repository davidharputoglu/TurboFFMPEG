package fr.turboffmpeg.i18n;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class I18nTest {

    @Test
    void everyLanguageHasAllKeysAndSameMarkersAsFrench() {
        ResourceBundle fr = ResourceBundle.getBundle("i18n.messages", Locale.FRENCH);
        Set<String> frKeys = new TreeSet<>(fr.keySet());
        assertFalse(frKeys.isEmpty());
        assertEquals(19, I18n.LANGUAGES.size());

        for (String code : I18n.LANGUAGES) {
            ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", Locale.forLanguageTag(code));
            Set<String> keys = new TreeSet<>(bundle.keySet());
            assertEquals(frKeys, keys, "clés différentes pour la langue " + code);
            assertFalse(I18n.languageName(code).isBlank(), "nom de langue manquant pour " + code);
            assertTrue(I18nTest.class.getResource("/flags/" + code + ".png") != null,
                    "drapeau manquant pour " + code);
            for (String key : keys) {
                String value = bundle.getString(key);
                assertFalse(value.isBlank(), "valeur vide pour " + code + "/" + key);
                assertFalse(value.equals(key), "clé non traduite pour " + code + "/" + key);
                assertFalse(value.contains("'"),
                        "apostrophe ASCII interdite (MessageFormat) pour " + code + "/" + key);
                for (String marker : new String[]{"{0}", "{1}", "{2}"}) {
                    assertEquals(fr.getString(key).contains(marker), value.contains(marker),
                            "marqueur " + marker + " différent pour " + code + "/" + key);
                }
            }
        }
    }

    @Test
    void everyFormattedMessageWorks() {
        for (String code : I18n.LANGUAGES) {
            I18n.setLanguage(code);
            for (String key : new TreeSet<>(ResourceBundle.getBundle("i18n.messages",
                    Locale.forLanguageTag(code)).keySet())) {
                String formatted = I18n.f(key, "A", "B", "C");
                assertFalse(formatted.isBlank());
                assertFalse(formatted.contains("{0}") || formatted.contains("{1}") || formatted.contains("{2}"),
                        "marqueur non remplacé pour " + code + "/" + key + " : " + formatted);
            }
        }
        I18n.setLanguage("fr");
    }

    @Test
    void switchLanguageChangesTextsAndDirection() {
        I18n.setLanguage("en");
        assertEquals("Convert", I18n.t("nav.convert"));
        assertEquals("Done: film.mp4", I18n.f("status.done", "film.mp4"));

        I18n.setLanguage("fr");
        assertEquals("Convertir", I18n.t("nav.convert"));
        assertEquals("Terminé : film.mp4", I18n.f("status.done", "film.mp4"));

        I18n.setLanguage("tr");
        assertEquals("Türkçe", I18n.languageName("tr"));
        assertEquals("Dönüştür", I18n.t("nav.convert"));
        assertFalse(I18n.isRtl("tr"));

        I18n.setLanguage("ar");
        assertTrue(I18n.isRtl("ar"));
        I18n.setLanguage("ug");
        assertTrue(I18n.isRtl("ug"));
        assertFalse(I18n.isRtl("fr"));

        I18n.setLanguage("pt-BR");
        assertEquals("pt", I18n.current());

        I18n.setLanguage("inconnu");
        assertEquals("fr", I18n.current());
    }
}
