package fr.turboffmpeg.installer;

import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Cœur de l'installateur, sans interface graphique.
 */
public final class InstallCore {

    // Version figée sur 0.1.11 jusqu'à nouvel ordre explicite de l'auteur.
    public static final String VERSION = "0.1.11";
    public static final String APP_JAR_NAME = "turboffmpeg.jar";

    public record Result(Path targetDir, Path launcher, boolean ffmpegInstalled) {
    }

    public interface StepLogger {
        void step(String message, int percent);
    }

    private InstallCore() {
    }

    /**
     * Installe l'application.
     *
     * @param options       choix de l'utilisateur
     * @param payloadJar    archive complète de l'application (turboffmpeg-app.jar)
     * @param ffmpegDir     dossier contenant ffmpeg et ffprobe fournis (peut être null)
     * @param userHome      dossier utilisateur (bureau, menu applications)
     */
    public static Result install(InstallOptions options, Path payloadJar, Path ffmpegDir,
                                 Path userHome, StepLogger logger) throws IOException {
        if (options.targetDir() == null) {
            throw new IOException("Choisissez un dossier cible.");
        }
        if (payloadJar == null || !Files.isRegularFile(payloadJar)) {
            throw new IOException("Le programme d'installation est incomplet : archive de l'application introuvable.");
        }
        Path target = options.targetDir().toAbsolutePath().normalize();
        boolean portable = options.mode() == InstallOptions.Mode.PORTABLE;
        boolean windows = isWindows();
        boolean mac = isMac();

        if (Files.exists(target) && !Files.isDirectory(target)) {
            throw new IOException("La cible n'est pas un dossier : " + target);
        }
        if (Files.isDirectory(target) && !isEmptyDir(target)) {
            throw new IOException("Le dossier cible existe déjà et n'est pas vide : " + target);
        }

        log(logger, "Préparation du dossier…", 5);
        Files.createDirectories(target);
        Path appDir = target.resolve("app");
        Files.createDirectories(appDir);

        log(logger, "Copie de l'application…", 25);
        Files.copy(payloadJar, appDir.resolve(APP_JAR_NAME), StandardCopyOption.REPLACE_EXISTING);
        copyLegalFiles(appDir);
        copyIcons(appDir);

        log(logger, "Écriture des réglages…", 40);
        writeDistribution(appDir, options, portable);

        Path ffmpegTarget = appDir.resolve("ffmpeg");
        if (portable) {
            writeText(appDir.resolve("portable.txt"), "TurboFFMPEG portable mode\n");
        } else {
            deleteIfExists(appDir.resolve("portable.txt"));
        }

        log(logger, "Création des lanceurs…", 55);
        Path launcher;
        if (portable) {
            Path sh = target.resolve("TurboFFMPEG.sh");
            Path bat = target.resolve("TurboFFMPEG.bat");
            writeLauncherSh(sh, target);
            writeLauncherBat(bat);
            launcher = windows ? bat : sh;
        } else if (windows) {
            Path bat = target.resolve("TurboFFMPEG.bat");
            writeLauncherBat(bat);
            launcher = bat;
        } else if (mac) {
            Path sh = target.resolve("TurboFFMPEG.sh");
            writeLauncherSh(sh, target);
            launcher = sh;
        } else {
            Path sh = target.resolve("TurboFFMPEG.sh");
            writeLauncherSh(sh, target);
            launcher = sh;
        }

        boolean ffmpegInstalled = false;
        if (options.installBundledFfmpeg() && ffmpegDir != null && Files.isDirectory(ffmpegDir)) {
            log(logger, "Copie de FFmpeg…", 70);
            ffmpegInstalled = copyFfmpeg(ffmpegDir, ffmpegTarget);
        }

        if (!portable && userHome != null) {
            log(logger, "Création des raccourcis…", 85);
            if (options.desktopShortcut()) {
                createDesktopShortcut(userHome, target, launcher, windows, mac);
            }
            if (options.applicationsMenu() && !windows && !mac) {
                createMenuEntry(userHome, target, launcher);
            }
        }

        log(logger, "Terminé.", 100);
        return new Result(target, launcher, ffmpegInstalled);
    }

    public static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    public static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }

    private static void copyLegalFiles(Path appDir) throws IOException {
        for (String name : List.of("LICENSE", "NOTICE")) {
            try (InputStream in = InstallCore.class.getResourceAsStream("/payload/" + name)) {
                if (in != null) {
                    Files.copy(in, appDir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static void copyIcons(Path appDir) throws IOException {
        for (String name : List.of("turboffmpeg.png", "turboffmpeg.ico")) {
            try (InputStream in = InstallCore.class.getResourceAsStream("/payload/" + name)) {
                if (in != null) {
                    Files.copy(in, appDir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static boolean isEmptyDir(Path dir) throws IOException {
        try (Stream<Path> s = Files.list(dir)) {
            return s.findAny().isEmpty();
        }
    }

    private static void writeDistribution(Path appDir, InstallOptions options, boolean portable) throws IOException {
        Properties p = new Properties();
        p.setProperty("language", options.language() == null ? "fr" : options.language());
        p.setProperty("mode", portable ? "portable" : "custom");
        p.setProperty("version", VERSION);
        try (Writer w = Files.newBufferedWriter(appDir.resolve("distribution.properties"), StandardCharsets.UTF_8)) {
            p.store(w, "TurboFFMPEG installation settings");
        }
    }

    private static void writeLauncherSh(Path file, Path target) throws IOException {
        String script = "#!/bin/sh\n"
                + "DIR=\"$(cd \"$(dirname \"$0\")\" && pwd)\"\n"
                + "if [ -n \"$JAVA_HOME\" ] && [ -x \"$JAVA_HOME/bin/java\" ]; then\n"
                + "  JAVA=\"$JAVA_HOME/bin/java\"\n"
                + "else\n"
                + "  JAVA=\"java\"\n"
                + "fi\n"
                + "exec \"$JAVA\" -jar \"$DIR/app/" + APP_JAR_NAME + "\" \"$@\"\n";
        writeText(file, script);
        try {
            Files.setPosixFilePermissions(file, Set.of(
                    PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE,
                    PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_EXECUTE,
                    PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_EXECUTE));
        } catch (UnsupportedOperationException ignored) {
            // Système de fichiers sans permissions POSIX (Windows).
        }
    }

    private static void writeLauncherBat(Path file) throws IOException {
        String script = "@echo off\r\n"
                + "setlocal\r\n"
                + "set \"DIR=%~dp0\"\r\n"
                + "if defined JAVA_HOME (\r\n"
                + "  set \"JAVAW=%JAVA_HOME%\\bin\\javaw.exe\"\r\n"
                + ") else (\r\n"
                + "  set \"JAVAW=javaw\"\r\n"
                + ")\r\n"
                + "start \"\" \"%JAVAW%\" -jar \"%DIR%app\\" + APP_JAR_NAME + "\" %*\r\n";
        writeText(file, script);
    }

    private static boolean copyFfmpeg(Path source, Path target) throws IOException {
        List<String> names = List.of("ffmpeg", "ffmpeg.exe", "ffprobe", "ffprobe.exe");
        boolean copied = false;
        Files.createDirectories(target);
        for (String name : names) {
            Path src = source.resolve(name);
            if (Files.isRegularFile(src)) {
                Path dst = target.resolve(name);
                Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
                if (!name.endsWith(".exe")) {
                    try {
                        Files.setPosixFilePermissions(dst, Set.of(
                                PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                                PosixFilePermission.OWNER_EXECUTE,
                                PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_EXECUTE,
                                PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_EXECUTE));
                    } catch (UnsupportedOperationException ignored) {
                        // Windows
                    }
                }
                copied = true;
            }
        }
        if (!copied) {
            Files.deleteIfExists(target);
        }
        return copied;
    }

    private static void createDesktopShortcut(Path userHome, Path target, Path launcher,
                                              boolean windows, boolean mac) throws IOException {
        Path desktop = userHome.resolve("Desktop");
        if (windows) {
            Files.createDirectories(desktop);
            Path lnk = desktop.resolve("TurboFFMPEG.lnk");
            String ps = "$s=(New-Object -ComObject WScript.Shell).CreateShortcut('" + psQuote(lnk.toString()) + "');"
                    + "$s.TargetPath='" + psQuote(launcher.toString()) + "';"
                    + "$s.WorkingDirectory='" + psQuote(target.toString()) + "';"
                    + "$s.IconLocation='" + psQuote(target.resolve("app").resolve("turboffmpeg.ico").toString()) + ",0';"
                    + "$s.Save()";
            try {
                Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-Command", ps)
                        .redirectErrorStream(true).start();
                p.getInputStream().readAllBytes();
                p.waitFor();
            } catch (IOException | InterruptedException e) {
                throw new IOException("Impossible de créer le raccourci du bureau : " + e.getMessage(), e);
            }
            return;
        }
        Files.createDirectories(desktop);
        if (mac) {
            Path command = desktop.resolve("TurboFFMPEG.command");
            writeText(command, "#!/bin/sh\n\"" + launcher.toString() + "\"\n");
            makeExecutable(command);
        } else {
            String content = "[Desktop Entry]\n"
                    + "Type=Application\n"
                    + "Name=TurboFFMPEG\n"
                    + "Comment=Interface graphique pour FFmpeg\n"
                    + "Exec=\"" + launcher + "\"\n"
                    + "Path=" + target + "\n"
                    + "Icon=" + target.resolve("app").resolve("turboffmpeg.png") + "\n"
                    + "Terminal=false\n"
                    + "Categories=AudioVideo;\n";
            Path entry = desktop.resolve("TurboFFMPEG.desktop");
            writeText(entry, content);
            makeExecutable(entry);
        }
    }

    private static void createMenuEntry(Path userHome, Path target, Path launcher) throws IOException {
        Path apps = userHome.resolve(".local").resolve("share").resolve("applications");
        Files.createDirectories(apps);
        String content = "[Desktop Entry]\n"
                + "Type=Application\n"
                + "Name=TurboFFMPEG\n"
                + "Comment=Interface graphique pour FFmpeg\n"
                + "Exec=\"" + launcher + "\"\n"
                + "Path=" + target + "\n"
                + "Icon=" + target.resolve("app").resolve("turboffmpeg.png") + "\n"
                + "Terminal=false\n"
                + "Categories=AudioVideo;\n";
        writeText(apps.resolve("turboffmpeg.desktop"), content);
    }

    private static void makeExecutable(Path file) {
        try {
            Files.setPosixFilePermissions(file, Set.of(
                    PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE,
                    PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_EXECUTE,
                    PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_EXECUTE));
        } catch (UnsupportedOperationException | IOException ignored) {
            // Windows ou système sans permissions POSIX.
        }
    }

    private static String psQuote(String s) {
        return s.replace("'", "''");
    }

    private static void writeText(Path file, String content) throws IOException {
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static void deleteIfExists(Path file) throws IOException {
        Files.deleteIfExists(file);
    }

    private static void log(StepLogger logger, String message, int percent) {
        if (logger != null) {
            logger.step(message, percent);
        }
    }

    /**
     * Extrait une ressource embarquée dans l'installateur vers un fichier temporaire.
     */
    public static Path copyResourceTo(InputStream in, Path destination) throws IOException {
        if (in == null) {
            return null;
        }
        Files.createDirectories(destination.getParent());
        try (InputStream stream = in) {
            Files.copy(stream, destination, StandardCopyOption.REPLACE_EXISTING);
        }
        return destination;
    }
}
