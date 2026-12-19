package fr.turboffmpeg.ui;

import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;

import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import static fr.turboffmpeg.i18n.I18n.t;

/**
 * Ouvre le texte de la licence AGPL-3.0 et le code source depuis l'interface.
 */
public final class LegalLinks {

    public static final String LICENSE_URL = "https://www.gnu.org/licenses/agpl-3.0.html";
    public static final String SOURCE_URL = "https://github.com/davidharputoglu/TurboFFMPEG";
    private static final String LICENSE_RESOURCE = "/LICENSE";

    private LegalLinks() {
    }

    /**
     * Affiche le texte de la licence embarqué dans l'application.
     * Si le fichier est absent, ouvre le texte en ligne.
     */
    public static void openLicense() {
        try (InputStream in = LegalLinks.class.getResourceAsStream(LICENSE_RESOURCE)) {
            if (in != null) {
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                showLicenseDialog(text);
                return;
            }
        } catch (IOException ignored) {
            // On essaie le lien en ligne ci-dessous.
        }
        openUrl(LICENSE_URL);
    }

    /**
     * Ouvre la page du code source dans le navigateur.
     */
    public static void openSource() {
        openUrl(SOURCE_URL);
    }

    private static void showLicenseDialog(String text) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(t("about.title"));
        dialog.setHeaderText("GNU AGPL-3.0");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TextArea area = new TextArea(text);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefColumnCount(80);
        area.setPrefRowCount(24);
        dialog.getDialogPane().setContent(area);

        String css = LegalLinks.class.getResource("/app.css").toExternalForm();
        dialog.setOnShown(ev -> {
            Scene scene = dialog.getDialogPane().getScene();
            if (scene != null) {
                scene.getStylesheets().add(css);
            }
        });
        dialog.showAndWait();
    }

    private static void openUrl(String url) {
        try {
            // Sans java.awt.Desktop : sous Linux, AWT peut faire planter la JVM selon le système.
            String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
            String[][] commands;
            if (os.contains("win")) {
                commands = new String[][]{{"rundll32", "url.dll,FileProtocolHandler", url}};
            } else if (os.contains("mac")) {
                commands = new String[][]{{"open", url}};
            } else {
                commands = new String[][]{{"xdg-open", url}, {"gio", "open", url}};
            }
            for (String[] cmd : commands) {
                try {
                    ProcessBuilder pb = new ProcessBuilder(cmd);
                    pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
                    pb.redirectError(ProcessBuilder.Redirect.DISCARD);
                    pb.start();
                    return;
                } catch (Exception ignored) {
                    // Essayer l'outil suivant.
                }
            }
        } catch (Throwable ignored) {
            // Pas de navigateur disponible : l'adresse est affichée ci-dessous.
        }
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(t("about.title"));
        alert.setHeaderText(null);
        alert.setContentText(url);
        alert.showAndWait();
    }
}
