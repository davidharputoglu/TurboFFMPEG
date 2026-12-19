package fr.turboffmpeg.engine;

import fr.turboffmpeg.Version;
import fr.turboffmpeg.config.AppConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * Mise à jour automatique et silencieuse.
 *
 * <ul>
 *   <li>AppImage : le nouveau fichier remplace l'AppImage courante ($APPIMAGE).</li>
 *   <li>Installation .sh autonome ou version portable : le paquet .sh est téléchargé,
 *       puis appliqué au démarrage suivant par {@link #applyPendingUpdate()}.</li>
 *   <li>Autres installations (.deb, .rpm, Windows) : pas de remplacement silencieux
 *       possible sans droits administrateur ; l'application affiche le dialogue habituel.</li>
 * </ul>
 */
public final class AutoUpdater {

    public enum Mode { APPIMAGE, SH_INSTALL, SH_PORTABLE }

    public record Plan(Mode mode, String asset, Path target) {
    }

    public enum PrepareResult { INSTALLED_NOW, READY_NEXT_START }

    private static final String RELEASES =
            "https://github.com/davidharputoglu/TurboFFMPEG/releases/download";
    private static final String PENDING_FILE = "pending.properties";

    private AutoUpdater() {
    }

    /** Enlève le préfixe v éventuel d'un tag de version. */
    public static String normalizeVersion(String tag) {
        if (tag == null) {
            return "";
        }
        String v = tag.trim();
        if (v.startsWith("v") || v.startsWith("V")) {
            v = v.substring(1);
        }
        return v;
    }

    /** x86_64 ou aarch64 selon l'architecture Java. */
    public static String archToken(String osArch) {
        if (osArch == null) {
            return null;
        }
        switch (osArch.trim().toLowerCase(Locale.ROOT)) {
            case "amd64":
            case "x86_64":
                return "x86_64";
            case "aarch64":
            case "arm64":
                return "aarch64";
            default:
                return null;
        }
    }

    /** Vrai si l'architecture système est prise en charge par les paquets Linux. */
    public static boolean architectureSupported() {
        return archToken(System.getProperty("os.arch", "")) != null;
    }

    /** Plan de mise à jour pour cette machine, ou null si la mise à jour silencieuse est impossible. */
    public static Plan planFor(String version, AppConfig config) {
        boolean portable = config.isPortable();
        return planFor(version, config.appDir(), portable, System.getenv("APPIMAGE"),
                System.getProperty("os.name", ""), System.getProperty("os.arch", ""));
    }

    static Plan planFor(String version, Path appDir, boolean portable, String appImage,
                        String osName, String osArch) {
        String v = normalizeVersion(version);
        if (v.isBlank() || osName == null || !osName.toLowerCase(Locale.ROOT).contains("linux")) {
            return null;
        }
        String arch = archToken(osArch);
        if (arch == null) {
            return null;
        }
        if (appImage != null && !appImage.isBlank()) {
            try {
                Path file = Path.of(appImage.trim());
                if (Files.isRegularFile(file) && Files.isWritable(file)
                        && file.getParent() != null && Files.isWritable(file.getParent())) {
                    return new Plan(Mode.APPIMAGE, "TurboFFMPEG-" + v + "-linux-" + arch + ".AppImage", file);
                }
            } catch (RuntimeException ignored) {
                // Chemin AppImage invalide : on continue.
            }
            return null;
        }
        Path root = installRoot(appDir);
        if (root == null) {
            return null;
        }
        boolean isPortable = portable || (appDir != null && Files.isRegularFile(appDir.resolve("portable.txt")));
        return new Plan(isPortable ? Mode.SH_PORTABLE : Mode.SH_INSTALL,
                "turboffmpeg-" + v + "-linux-" + arch + ".sh", root);
    }

    /** Dossier racine d'une installation jpackage (contient bin/TurboFFMPEG et lib/app). */
    static Path installRoot(Path appDir) {
        if (appDir == null) {
            return null;
        }
        Path dir = appDir.toAbsolutePath().normalize();
        Path candidate = null;
        Path name = dir.getFileName();
        Path parent = dir.getParent();
        if (name != null && "app".equals(name.toString()) && parent != null
                && parent.getFileName() != null && "lib".equals(parent.getFileName().toString())
                && parent.getParent() != null) {
            candidate = parent.getParent();
        } else if (Files.isRegularFile(dir.resolve("bin/TurboFFMPEG"))
                && Files.isDirectory(dir.resolve("lib/app"))) {
            candidate = dir;
        }
        if (candidate == null) {
            return null;
        }
        if (Files.isRegularFile(candidate.resolve("bin/TurboFFMPEG"))
                && Files.isDirectory(candidate.resolve("lib/app"))
                && Files.isWritable(candidate)) {
            return candidate;
        }
        return null;
    }

    /**
     * Télécharge le fichier de mise à jour, vérifie sa somme SHA256, puis l'installe
     * (AppImage) ou le prépare pour le prochain démarrage (.sh).
     */
    public static PrepareResult prepare(Plan plan, String version, AppConfig config) throws IOException {
        return prepare(plan, version, config, null);
    }

    /**
     * Comme prepare(), avec un retour de progression : (octets telecharges, taille totale ou -1).
     */
    public static PrepareResult prepare(Plan plan, String version, AppConfig config,
                                        java.util.function.BiConsumer<Long, Long> onProgress) throws IOException {
        String v = normalizeVersion(version);
        Path updatesDir = config.dir().resolve("updates");
        Files.createDirectories(updatesDir);
        Path temp = updatesDir.resolve(plan.asset() + ".part");
        Path file = updatesDir.resolve(plan.asset());
        String url = RELEASES + "/v" + v + "/" + plan.asset();
        try {
            download(url, temp, onProgress);
            verify(updatesDir, v, plan.asset(), temp);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            deleteQuietly(temp);
            throw e;
        }
        if (plan.mode() == Mode.APPIMAGE) {
            replaceAppImage(file, plan.target());
            deleteQuietly(file);
            deleteQuietly(updatesDir.resolve(PENDING_FILE));
            return PrepareResult.INSTALLED_NOW;
        }
        Properties p = new Properties();
        p.setProperty("type", "sh");
        p.setProperty("script", plan.asset());
        p.setProperty("target", plan.target().toString());
        p.setProperty("mode", plan.mode() == Mode.SH_PORTABLE ? "portable" : "install");
        p.setProperty("version", v);
        Path pending = updatesDir.resolve(PENDING_FILE);
        try (OutputStream out = Files.newOutputStream(pending)) {
            p.store(out, "TurboFFMPEG - mise a jour en attente");
        }
        return PrepareResult.READY_NEXT_START;
    }

    /**
     * Applique la mise à jour préparée, avant le chargement de JavaFX.
     * Retourne true si une nouvelle instance de l'application a été lancée
     * (le processus courant doit alors s'arrêter).
     */
    public static boolean applyPendingUpdate() {
        AppConfig config;
        try {
            config = AppConfig.load();
        } catch (RuntimeException e) {
            return false;
        }
        Path updatesDir = config.dir().resolve("updates");
        Path pending = updatesDir.resolve(PENDING_FILE);
        if (!Files.isRegularFile(pending)) {
            return false;
        }
        Properties p = new Properties();
        try (var reader = Files.newBufferedReader(pending, StandardCharsets.UTF_8)) {
            p.load(reader);
        } catch (IOException e) {
            deleteQuietly(pending);
            return false;
        }
        String version = p.getProperty("version", "");
        Path script = updatesDir.resolve(p.getProperty("script", ""));
        String targetText = p.getProperty("target", "");
        boolean portable = "portable".equals(p.getProperty("mode"));
        Path target;
        try {
            target = Path.of(targetText);
        } catch (RuntimeException e) {
            deleteQuietly(pending);
            deleteQuietly(script);
            return false;
        }
        if (version.isBlank() || script.getFileName() == null
                || !UpdateChecker.isNewer(Version.CURRENT, version)
                || !Files.isRegularFile(script) || !Files.isDirectory(target)) {
            deleteQuietly(pending);
            deleteQuietly(script);
            return false;
        }
        try {
            List<String> cmd = portable
                    ? List.of("sh", script.toString(), "--portable", target.toString())
                    : List.of("sh", script.toString(), "--dir", target.toString(), "--no-shortcuts");
            Process proc = new ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (!proc.waitFor(180, TimeUnit.SECONDS)) {
                proc.destroyForcibly();
                throw new IOException("Delai depasse.");
            }
            deleteQuietly(pending);
            deleteQuietly(script);
            if (proc.exitValue() != 0) {
                return false;
            }
            Path launcher = target.resolve("bin").resolve("TurboFFMPEG");
            if (Files.isExecutable(launcher)) {
                new ProcessBuilder(launcher.toString()).inheritIO().start();
                return true;
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            deleteQuietly(pending);
            deleteQuietly(script);
        }
        return false;
    }

    static void replaceAppImage(Path downloaded, Path target) throws IOException {
        Path temp = target.resolveSibling(target.getFileName().toString() + ".update");
        Files.copy(downloaded, temp, StandardCopyOption.REPLACE_EXISTING);
        temp.toFile().setExecutable(true, false);
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static HttpClient client() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    private static void download(String url, Path dest, java.util.function.BiConsumer<Long, Long> onProgress) throws IOException {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMinutes(5))
                    .header("User-Agent", "TurboFFMPEG")
                    .GET()
                    .build();
            HttpResponse<InputStream> response = client().send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                throw new IOException("Reponse HTTP " + response.statusCode() + " pour " + url);
            }
            long total = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(dest)) {
                byte[] buffer = new byte[65536];
                long done = 0;
                long lastReport = 0;
                int read;
                while ((read = in.read(buffer)) >= 0) {
                    out.write(buffer, 0, read);
                    done += read;
                    if (onProgress != null && (done - lastReport >= 262144 || done == total)) {
                        lastReport = done;
                        onProgress.accept(done, total);
                    }
                }
                if (onProgress != null) {
                    onProgress.accept(done, total > 0 ? total : done);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Telechargement interrompu.", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Telechargement impossible : " + e.getMessage(), e);
        }
    }

    private static void verify(Path updatesDir, String version, String asset, Path file) throws IOException {
        String sums;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(RELEASES + "/v" + version + "/SHA256SUMS"))
                    .timeout(Duration.ofSeconds(20))
                    .header("User-Agent", "TurboFFMPEG")
                    .GET()
                    .build();
            HttpResponse<String> response = client().send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IOException("Somme SHA256 indisponible (HTTP " + response.statusCode() + ").");
            }
            sums = response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Verification interrompue.", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Verification impossible : " + e.getMessage(), e);
        }
        String expected = checksumFor(sums, asset);
        if (expected == null) {
            throw new IOException("Somme SHA256 absente pour " + asset + ".");
        }
        String actual = sha256(file);
        if (!expected.equalsIgnoreCase(actual)) {
            throw new IOException("Somme SHA256 incorrecte pour " + asset + ".");
        }
    }

    /** Extrait la somme SHA256 d'un fichier SHA256SUMS pour un nom de fichier donné. */
    static String checksumFor(String sums, String asset) {
        if (sums == null || asset == null) {
            return null;
        }
        for (String line : sums.split("\\R")) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length >= 2) {
                String name = parts[1].startsWith("*") ? parts[1].substring(1) : parts[1];
                if (name.equals(asset) || name.endsWith("/" + asset)) {
                    return parts[0];
                }
            }
        }
        return null;
    }

    static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(file)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) >= 0) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 indisponible.", e);
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Suppression au mieux.
        }
    }
}
