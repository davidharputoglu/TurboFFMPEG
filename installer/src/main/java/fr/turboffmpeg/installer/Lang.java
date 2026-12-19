package fr.turboffmpeg.installer;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.net.URL;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Textes de l'installateur.
 */
final class Lang {

    static final List<String> LANGUAGES = List.of(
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
    private static ResourceBundle bundle = ResourceBundle.getBundle("installer.messages", Locale.FRENCH);
    private static final Map<String, ImageIcon> FLAG_CACHE = new HashMap<>();

    private Lang() {
    }

    static void set(String code) {
        current = LANGUAGES.contains(code) ? code : "fr";
        bundle = ResourceBundle.getBundle("installer.messages", Locale.forLanguageTag(current));
    }

    static String current() {
        return current;
    }

    static String t(String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return key;
        }
    }

    static String f(String key, Object... args) {
        return MessageFormat.format(t(key), args);
    }

    static String languageName(String code) {
        return NATIVE_NAMES.getOrDefault(code, "English");
    }

    static boolean isRtl(String code) {
        return RTL_LANGUAGES.contains(code);
    }

    /**
     * Logo de l'application à la taille demandée, ou null si absent.
     */
    static ImageIcon appLogo(int size) {
        URL url = Lang.class.getResource("/payload/turboffmpeg.png");
        if (url == null) {
            url = Lang.class.getResource("/turboffmpeg.png");
        }
        if (url == null) {
            return null;
        }
        Image scaled = new ImageIcon(url).getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    /**
     * Drapeau de la langue (22x16 pixels), ou null si absent.
     */
    static ImageIcon flag(String code) {
        if (code == null) {
            return null;
        }
        ImageIcon cached = FLAG_CACHE.get(code);
        if (cached != null) {
            return cached;
        }
        URL url = Lang.class.getResource("/flags/" + code + ".png");
        if (url == null) {
            return null;
        }
        ImageIcon raw = new ImageIcon(url);
        Image scaled = raw.getImage().getScaledInstance(22, 16, Image.SCALE_SMOOTH);
        ImageIcon icon = new ImageIcon(scaled);
        FLAG_CACHE.put(code, icon);
        return icon;
    }
}
