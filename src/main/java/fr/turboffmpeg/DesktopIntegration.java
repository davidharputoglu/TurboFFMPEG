package fr.turboffmpeg;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Integration du bureau Linux pour l'AppImage.
 * Une AppImage ne s'installe pas dans le menu : au lancement, on cree un raccourci
 * dans ~/.local/share/applications avec le logo, pour que le menu affiche l'icone.
 */
public final class DesktopIntegration {

    private DesktopIntegration() {
    }

    /**
     * A faire au demarrage : ne fait rien si l'application n'est pas lancee depuis une AppImage.
     */
    public static void installAppImageShortcut() {
        String appImage = System.getenv("APPIMAGE");
        if (appImage == null || appImage.isBlank()) {
            return;
        }
        try {
            Path home = Path.of(System.getProperty("user.home", ""));
            if (home.toString().isBlank() || !Files.isDirectory(home)) {
                return;
            }
            Path iconDir = home.resolve(".local/share/icons/hicolor/256x256/apps");
            Files.createDirectories(iconDir);
            Path icon = iconDir.resolve("turboffmpeg.png");
            try (InputStream in = DesktopIntegration.class.getResourceAsStream("/turboffmpeg.png")) {
                if (in != null) {
                    Files.copy(in, icon, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Path appsDir = home.resolve(".local/share/applications");
            Files.createDirectories(appsDir);
            Files.writeString(appsDir.resolve("turboffmpeg.desktop"),
                    desktopEntry(Path.of(appImage), icon), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // Raccourci impossible : l'application demarre quand meme.
        }
    }

    /** Contenu du fichier .desktop pour le raccourci de menu. */
    static String desktopEntry(Path appImage, Path icon) {
        return "[Desktop Entry]\n"
                + "Type=Application\n"
                + "Name=TurboFFMPEG\n"
                + "Comment=Interface graphique pour FFmpeg\n"
                + "Exec=" + quoteExec(appImage.toAbsolutePath().toString()) + " %U\n"
                + "Icon=" + icon.toAbsolutePath() + "\n"
                + "Terminal=false\n"
                + "Categories=AudioVideo;Video;Audio;\n"
                + "StartupWMClass=TurboFFMPEG\n"
                + "StartupNotify=true\n";
    }

    /** Guillemets autour du chemin seulement s'il contient des espaces ou des caracteres speciaux. */
    static String quoteExec(String path) {
        if (path.matches("[A-Za-z0-9_./+@,:-]+")) {
            return path;
        }
        return "\"" + path.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
