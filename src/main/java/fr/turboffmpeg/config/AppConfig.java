package fr.turboffmpeg.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Réglages de l'application.
 * Mode normal : ~/.turboffmpeg/config.properties.
 * Mode portable : dossier "data" à côté de l'application (fichier portable.txt présent).
 */
public final class AppConfig {

    private final Path dir;
    private final Path appDir;
    private final boolean portable;
    private final Properties props = new Properties();

    private AppConfig(Path dir, Path appDir, boolean portable) {
        this.dir = dir;
        this.appDir = appDir;
        this.portable = portable;
    }

    public static AppConfig load() {
        Path appDir = resolveAppDir();
        boolean portable = isPortableMode(appDir);
        Path dir = portable ? appDir.resolve("data") : Path.of(System.getProperty("user.home"), ".turboffmpeg");
        AppConfig cfg = new AppConfig(dir, appDir, portable);
        Path file = cfg.file();
        if (Files.isRegularFile(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                cfg.props.load(r);
            } catch (IOException ignored) {
                // Réglages illisibles : on repart des valeurs par défaut.
            }
        }
        return cfg;
    }

    private static Path resolveAppDir() {
        java.util.List<Path> candidates = new java.util.ArrayList<>();
        try {
            var codeSource = AppConfig.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                Path p = Path.of(codeSource.getLocation().toURI()).toAbsolutePath();
                candidates.add(Files.isDirectory(p) ? p : p.getParent());
            }
        } catch (RuntimeException | URISyntaxException ignored) {
            // On continue avec les autres candidats.
        }
        try {
            String appPath = System.getProperty("jpackage.app-path");
            if (appPath != null && !appPath.isBlank()) {
                Path exe = Path.of(appPath).toAbsolutePath();
                Path binDir = exe.getParent();
                if (binDir != null) {
                    candidates.add(binDir);
                    Path root = binDir.getParent();
                    if (root != null) {
                        candidates.add(root.resolve("lib").resolve("app"));
                        candidates.add(root);
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Dossier jpackage indisponible.
        }
        // 1. Dossier qui contient déjà un marqueur de distribution ou de mode portable.
        for (Path c : candidates) {
            if (c != null && (Files.isRegularFile(c.resolve("portable.txt"))
                    || Files.isRegularFile(c.resolve("distribution.properties")))) {
                return c;
            }
        }
        // 2. Dossier du jar ou de l'application empaquetée.
        for (Path c : candidates) {
            if (c != null) {
                return c;
            }
        }
        return Path.of(System.getProperty("user.home"), ".turboffmpeg");
    }

    private static boolean isPortableMode(Path appDir) {
        if ("true".equalsIgnoreCase(System.getProperty("turboffmpeg.portable"))) {
            return true;
        }
        String env = System.getenv("TURBOFFMPEG_PORTABLE");
        if ("1".equals(env) || "true".equalsIgnoreCase(env)) {
            return true;
        }
        return appDir != null && Files.isRegularFile(appDir.resolve("portable.txt"));
    }

    public Path dir() {
        return dir;
    }

    public Path appDir() {
        return appDir;
    }

    public boolean isPortable() {
        return portable;
    }

    public Path themesDir() {
        return dir.resolve("themes");
    }

    private Path file() {
        return dir.resolve("config.properties");
    }

    public String get(String key, String def) {
        return props.getProperty(key, def);
    }

    public void set(String key, String value) {
        if (value == null) {
            props.remove(key);
        } else {
            props.setProperty(key, value);
        }
    }

    /**
     * Enregistre les réglages. Écrit d'abord un fichier temporaire puis le renomme,
     * pour ne jamais laisser un fichier de réglages à moitié écrit.
     * @return true si l'enregistrement a réussi.
     */
    public boolean save() {
        try {
            Files.createDirectories(dir);
            Path target = file();
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                props.store(w, "TurboFFMPEG");
            }
            try {
                Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailed) {
                Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private Path openSubtitlesKeyFile() {
        return dir.resolve("opensubtitles.key");
    }

    /** Clé API OpenSubtitles : config.properties, puis fichier de secours opensubtitles.key. */
    public String openSubtitlesKey() {
        String key = get("opensubtitles.apiKey", "");
        if (key != null && !key.isBlank()) {
            return key.trim();
        }
        Path backup = openSubtitlesKeyFile();
        if (Files.isRegularFile(backup)) {
            try {
                return Files.readString(backup, StandardCharsets.UTF_8).trim();
            } catch (IOException ignored) {
                // Fichier de secours illisible.
            }
        }
        return "";
    }

    /**
     * Enregistre la clé API OpenSubtitles dans les réglages et dans un fichier de secours,
     * pour qu'elle soit conservée même si le fichier de réglages est réécrit ou perdu.
     */
    public void setOpenSubtitlesKey(String key) {
        String k = key == null ? "" : key.trim();
        set("opensubtitles.apiKey", k);
        Path backup = openSubtitlesKeyFile();
        try {
            if (k.isEmpty()) {
                Files.deleteIfExists(backup);
            } else {
                Files.createDirectories(dir);
                Files.writeString(backup, k, StandardCharsets.UTF_8);
            }
        } catch (IOException ignored) {
            // Le fichier de secours est un plus : la valeur reste dans config.properties.
        }
    }

    /**
     * Langue choisie : réglage utilisateur, puis fichier d'installation, puis français.
     */
    public String language() {
        String lang = get("language", null);
        if (lang != null && !lang.isBlank()) {
            return lang.trim();
        }
        String dist = distributionLanguage();
        return dist != null && !dist.isBlank() ? dist.trim() : "fr";
    }

    /**
     * Lit language=xx dans distribution.properties (écrit par l'installateur).
     */
    public String distributionLanguage() {
        if (appDir == null) {
            return null;
        }
        Path dist = appDir.resolve("distribution.properties");
        if (!Files.isRegularFile(dist)) {
            return null;
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(dist, StandardCharsets.UTF_8)) {
            p.load(r);
            return p.getProperty("language");
        } catch (IOException e) {
            return null;
        }
    }
}
