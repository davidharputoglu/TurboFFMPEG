package fr.turboffmpeg.engine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Trouve les exécutables ffmpeg et ffprobe sur la machine.
 */
public final class FfmpegLocator {

    public record Binaries(Path ffmpeg, Path ffprobe) {
    }

    private FfmpegLocator() {
    }

    /**
     * Recherche dans cet ordre : chemin configuré, variable d'environnement,
     * dossier de l'application, liste PATH.
     */
    public static Binaries locate(String configuredFfmpeg) {
        Path ffmpeg = findFfmpeg(configuredFfmpeg);
        if (ffmpeg == null) {
            return null;
        }
        Path ffprobe = findFfprobe(ffmpeg);
        return new Binaries(ffmpeg, ffprobe);
    }

    private static Path findFfmpeg(String configured) {
        List<Path> candidates = new ArrayList<>();
        if (configured != null && !configured.isBlank()) {
            candidates.add(Path.of(configured.trim()));
        }
        String env = System.getenv("TURBOFFMPEG_FFMPEG");
        if (env != null && !env.isBlank()) {
            candidates.add(Path.of(env.trim()));
        }
        Path appDir = appDirectory();
        if (appDir != null) {
            candidates.add(appDir.resolve(executableName("ffmpeg")));
            candidates.add(appDir.resolve("ffmpeg").resolve(executableName("ffmpeg")));
        }
        for (Path c : candidates) {
            if (isExecutable(c)) {
                return c.toAbsolutePath().normalize();
            }
        }
        return searchPath("ffmpeg");
    }

    private static Path findFfprobe(Path ffmpeg) {
        Path sibling = ffmpeg.resolveSibling(executableName("ffprobe"));
        if (isExecutable(sibling)) {
            return sibling.toAbsolutePath().normalize();
        }
        return searchPath("ffprobe");
    }

    private static Path searchPath(String name) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) {
            return null;
        }
        String exe = executableName(name);
        for (String dir : pathEnv.split(java.io.File.pathSeparator)) {
            if (dir.isBlank()) {
                continue;
            }
            Path candidate = Path.of(dir, exe);
            if (isExecutable(candidate)) {
                return candidate.toAbsolutePath().normalize();
            }
        }
        return null;
    }

    private static Path appDirectory() {
        try {
            String appPath = System.getProperty("jpackage.app-path");
            if (appPath != null && !appPath.isBlank()) {
                Path p = Path.of(appPath).toAbsolutePath().getParent();
                if (p != null) {
                    return p;
                }
            }
            var codeSource = FfmpegLocator.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                Path p = Path.of(codeSource.getLocation().toURI()).toAbsolutePath();
                return Files.isDirectory(p) ? p : p.getParent();
            }
        } catch (Exception ignored) {
            // Pas bloquant : on continue la recherche.
        }
        return null;
    }

    private static String executableName(String base) {
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        return windows ? base + ".exe" : base;
    }

    private static boolean isExecutable(Path p) {
        return p != null && Files.isRegularFile(p) && Files.isExecutable(p);
    }

    /**
     * Liste les fichiers médias d'un dossier (tri par nom).
     */
    public static List<Path> listMediaFiles(Path dir) throws IOException {
        try (var stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase()))
                    .toList();
        }
    }
}
