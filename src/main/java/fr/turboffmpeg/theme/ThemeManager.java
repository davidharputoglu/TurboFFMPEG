package fr.turboffmpeg.theme;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fr.turboffmpeg.config.AppConfig;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gère les thèmes fournis et les thèmes personnalisés de l'utilisateur.
 */
public final class ThemeManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final AppConfig config;
    private final Map<String, Theme> themes = new LinkedHashMap<>();

    public ThemeManager(AppConfig config) {
        this.config = config;
        for (Theme t : builtins()) {
            themes.put(t.id(), t);
        }
        loadCustom();
    }

    public static List<Theme> builtins() {
        return List.of(
                new Theme("principal", "Principal", true,
                        "#F4F6FB", "#FFFFFF", "#E9EEF7", "#D5DDEC",
                        "#111827", "#64748B", "#2563EB", "#FFFFFF", "#DC2626", "#16A34A"),
                new Theme("turquoise", "Turquoise", true,
                        "#F0FBFA", "#FFFFFF", "#DDF5F2", "#A7E3DC",
                        "#0B3B3A", "#4B7C7A", "#0D9488", "#FFFFFF", "#E11D48", "#059669"),
                new Theme("aigue-marine", "Aigue-marine", true,
                        "#F3FBF8", "#FFFFFF", "#DCF6EE", "#9EE5D2",
                        "#0D3B34", "#4F7F76", "#2BB89A", "#06281F", "#D6455D", "#1D9A6C"),
                new Theme("sombre", "Sombre", true,
                        "#0F172A", "#1E293B", "#273449", "#334155",
                        "#F1F5F9", "#94A3B8", "#38BDF8", "#082F49", "#F87171", "#34D399"),
                new Theme("noir", "Noir", true,
                        "#000000", "#0C0C0C", "#161616", "#262626",
                        "#F5F5F5", "#A3A3A3", "#22D3EE", "#042F36", "#EF4444", "#22C55E"),
                new Theme("ocean", "Océan", true,
                        "#F2F7FC", "#FFFFFF", "#E1EEF9", "#BFD9F0",
                        "#0F2A43", "#52708C", "#0369A1", "#FFFFFF", "#DC2626", "#0D9488"),
                new Theme("foret", "Forêt", true,
                        "#F5FAF3", "#FFFFFF", "#E4F2DE", "#C2E0B8",
                        "#1A3318", "#5C7557", "#3F8F29", "#FFFFFF", "#D94848", "#2E7D32"));
    }

    private void loadCustom() {
        Path dir = config.themesDir();
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (var stream = Files.list(dir)) {
            for (Path p : stream.filter(f -> f.getFileName().toString().endsWith(".json")).toList()) {
                try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                    Theme t = GSON.fromJson(r, Theme.class);
                    if (t != null && t.id() != null && t.id().matches("[a-z0-9-_]+") && !themes.containsKey(t.id())) {
                        themes.put(t.id(), new Theme(t.id(), t.name(), false, t.bg(), t.surface(),
                                t.surfaceAlt(), t.border(), t.text(), t.textMuted(), t.accent(),
                                t.accentText(), t.danger(), t.success()));
                    }
                } catch (Exception ignored) {
                    // Fichier de thème invalide : ignoré.
                }
            }
        } catch (IOException ignored) {
            // Dossier illisible : on garde les thèmes fournis.
        }
    }

    public List<Theme> all() {
        return new ArrayList<>(themes.values());
    }

    public Theme byId(String id) {
        Theme t = themes.get(id);
        return t != null ? t : themes.get("principal");
    }

    public Theme saveCustom(Theme theme) {
        String id = theme.id();
        if (id == null || id.isBlank()) {
            id = "perso-" + System.currentTimeMillis();
        }
        id = id.toLowerCase().replaceAll("[^a-z0-9-_]", "-");
        if (themes.containsKey(id) && themes.get(id).builtin()) {
            id = id + "-perso";
        }
        Theme saved = new Theme(id, theme.name(), false, theme.bg(), theme.surface(), theme.surfaceAlt(),
                theme.border(), theme.text(), theme.textMuted(), theme.accent(), theme.accentText(),
                theme.danger(), theme.success());
        try {
            Files.createDirectories(config.themesDir());
            Path file = config.themesDir().resolve(id + ".json");
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(saved, w);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer le thème : " + e.getMessage(), e);
        }
        themes.put(id, saved);
        return saved;
    }

    public void deleteCustom(String id) {
        Theme t = themes.get(id);
        if (t == null || t.builtin()) {
            return;
        }
        themes.remove(id);
        try {
            Files.deleteIfExists(config.themesDir().resolve(id + ".json"));
        } catch (IOException ignored) {
            // Suppression au mieux.
        }
    }
}
