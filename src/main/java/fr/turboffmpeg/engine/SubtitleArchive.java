package fr.turboffmpeg.engine;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Extrait les fichiers de sous-titres contenus dans une archive (.zip, .rar, .7z).
 * Les archives .zip sont lues directement par Java. Les autres formats utilisent
 * un outil present sur le systeme (unrar, 7z, bsdtar/tar) quand il existe.
 */
public final class SubtitleArchive {

    private SubtitleArchive() {
    }

    public static boolean isArchive(String fileName) {
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".7z");
    }

    /**
     * Extrait les sous-titres de l'archive dans un dossier temporaire et renvoie la liste
     * des fichiers de sous-titres trouves.
     */
    public static List<Path> extractSubtitles(Path archive, String language) throws IOException {
        if (archive == null || !Files.isRegularFile(archive)) {
            throw new IOException("Archive introuvable.");
        }
        Path outDir = Files.createTempDirectory("turboffmpeg-subs-");
        outDir.toFile().deleteOnExit();
        String lower = archive.getFileName() == null ? "" : archive.getFileName().toString().toLowerCase(Locale.ROOT);
        boolean zip = lower.endsWith(".zip") || hasZipSignature(archive);
        if (zip) {
            try {
                extractZip(archive, outDir);
            } catch (IOException e) {
                // Archive zip illisible : on essaie les outils systeme.
                if (!extractWithTools(archive, outDir)) {
                    throw e;
                }
            }
        } else if (!extractWithTools(archive, outDir)) {
            throw new IOException("Archive non prise en charge. Decompressez le fichier ou installez unzip, unrar ou 7z.");
        }
        List<Path> found = new ArrayList<>();
        try (var stream = Files.walk(outDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName() != null && CommandBuilder.isTextSubtitle(p.getFileName().toString()))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .forEach(found::add);
        }
        if (found.isEmpty()) {
            throw new IOException("Aucun fichier de sous-titres (.srt, .ass, .vtt) dans l'archive.");
        }
        return found;
    }

    private static boolean hasZipSignature(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] head = in.readNBytes(4);
            return head.length >= 4 && head[0] == 'P' && head[1] == 'K' && head[2] == 3 && head[3] == 4;
        } catch (IOException e) {
            return false;
        }
    }

    private static void extractZip(Path archive, Path outDir) throws IOException {
        int count = 0;
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                if (name == null) {
                    continue;
                }
                String base = name.replace('\\', '/');
                int slash = base.lastIndexOf('/');
                String fileName = slash >= 0 ? base.substring(slash + 1) : base;
                if (fileName.isBlank() || base.contains("__MACOSX/")) {
                    continue;
                }
                // Seuls les sous-titres sont extraits : le .nfo et les autres fichiers sont ignores.
                if (!CommandBuilder.isTextSubtitle(fileName)) {
                    continue;
                }
                Path target = uniqueTarget(outDir, fileName);
                Files.copy(zip, target);
                count++;
            }
        }
        if (count == 0) {
            throw new IOException("Aucun fichier de sous-titres (.srt, .ass, .vtt) dans l'archive.");
        }
    }

    private static Path uniqueTarget(Path dir, String fileName) {
        String safe = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
        Path target = dir.resolve(safe);
        int n = 1;
        while (Files.exists(target)) {
            int dot = safe.lastIndexOf('.');
            String base = dot > 0 ? safe.substring(0, dot) : safe;
            String ext = dot > 0 ? safe.substring(dot) : "";
            target = dir.resolve(base + "-" + n + ext);
            n++;
        }
        return target;
    }

    private static boolean extractWithTools(Path archive, Path outDir) {
        List<List<String>> commands = List.of(
                List.of("unrar", "x", "-o+", "-inul", archive.toString(), outDir.toString() + "/"),
                List.of("7z", "x", "-y", "-o" + outDir.toString(), archive.toString()),
                List.of("7za", "x", "-y", "-o" + outDir.toString(), archive.toString()),
                List.of("bsdtar", "-xf", archive.toString(), "-C", outDir.toString()),
                List.of("tar", "-xf", archive.toString(), "-C", outDir.toString()),
                List.of("unzip", "-o", "-qq", archive.toString(), "-d", outDir.toString())
        );
        for (List<String> cmd : commands) {
            if (!toolExists(cmd.get(0))) {
                continue;
            }
            try {
                Process proc = new ProcessBuilder(cmd)
                        .redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .start();
                if (proc.waitFor() == 0) {
                    return true;
                }
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return false;
    }

    private static boolean toolExists(String tool) {
        String path = System.getenv("PATH");
        if (path == null) {
            return false;
        }
        for (String dir : path.split(java.io.File.pathSeparator)) {
            if (dir.isBlank()) {
                continue;
            }
            try {
                Path candidate = Path.of(dir, tool);
                if (Files.isExecutable(candidate)) {
                    return true;
                }
                if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
                    if (Files.isRegularFile(Path.of(dir, tool + ".exe"))) {
                        return true;
                    }
                }
            } catch (RuntimeException ignored) {
                // Chemin invalide.
            }
        }
        return false;
    }
}
