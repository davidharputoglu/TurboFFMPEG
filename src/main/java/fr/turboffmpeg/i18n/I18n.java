package fr.turboffmpeg.i18n;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Textes de l'application en plusieurs langues.
 */
public final class I18n {

    public static final List<String> LANGUAGES = List.of(
            "fr", "en", "pt", "es", "it", "ar",
            "tr", "az", "kk", "uz", "tk", "ky", "tt", "ba", "ug", "crh", "kaa", "cv", "sah");

    private static final Map<String, String> NATIVE_NAMES = Map.ofEntries(
            Map.entry("fr", "Français"),
            Map.entry("en", "English"),
            Map.entry("pt", "Português"),
            Map.entry("es", "Español"),
            Map.entry("it", "Italiano"),
            Map.entry("ar", "العربية"),
            Map.entry("tr", "Türkçe"),
            Map.entry("az", "Azərbaycan dili"),
            Map.entry("kk", "Қазақша"),
            Map.entry("uz", "Oʻzbekcha"),
            Map.entry("tk", "Türkmençe"),
            Map.entry("ky", "Кыргызча"),
            Map.entry("tt", "Татарча"),
            Map.entry("ba", "Башҡортса"),
            Map.entry("ug", "ئۇيغۇرچە"),
            Map.entry("crh", "Qırımtatarca"),
            Map.entry("kaa", "Qaraqalpaqsha"),
            Map.entry("cv", "Чӑвашла"),
            Map.entry("sah", "Саха тыла"));

    private static final List<String> RTL_LANGUAGES = List.of("ar", "ug");

    private static String current = "fr";
    private static ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", Locale.FRENCH);

    private I18n() {
    }

    public static void setLanguage(String code) {
        String lang = normalize(code);
        current = lang;
        bundle = ResourceBundle.getBundle("i18n.messages", Locale.forLanguageTag(lang));
    }

    public static String current() {
        return current;
    }

    private static String normalize(String code) {
        if (code == null) {
            return "fr";
        }
        String c = code.trim().toLowerCase(Locale.ROOT);
        int dash = c.indexOf('-');
        if (dash > 0) {
            c = c.substring(0, dash);
        }
        int underscore = c.indexOf('_');
        if (underscore > 0) {
            c = c.substring(0, underscore);
        }
        return LANGUAGES.contains(c) ? c : "fr";
    }

    public static String languageName(String code) {
        return NATIVE_NAMES.getOrDefault(normalize(code), "English");
    }

    /**
     * Vrai pour les langues qui s'écrivent de droite à gauche.
     */
    public static boolean isRtl(String code) {
        return RTL_LANGUAGES.contains(normalize(code));
    }

    public static String t(String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return key;
        }
    }

    public static String f(String key, Object... args) {
        return MessageFormat.format(t(key), args);
    }
}
