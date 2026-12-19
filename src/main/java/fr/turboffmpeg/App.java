package fr.turboffmpeg;

import fr.turboffmpeg.config.AppConfig;
import fr.turboffmpeg.i18n.I18n;
import fr.turboffmpeg.theme.Theme;
import fr.turboffmpeg.theme.ThemeManager;
import fr.turboffmpeg.ui.LegalLinks;
import fr.turboffmpeg.ui.MainView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.Optional;

import static fr.turboffmpeg.i18n.I18n.t;

/**
 * Application graphique TurboFFMPEG.
 */
public class App extends Application {

    private static final String LEGAL_ACCEPTED_KEY = "legal.accepted";

    @Override
    public void start(Stage stage) {
        AppConfig config = AppConfig.load();
        I18n.setLanguage(config.language());
        ThemeManager themes = new ThemeManager(config);

        if (!"true".equalsIgnoreCase(config.get(LEGAL_ACCEPTED_KEY, "false"))) {
            boolean accepted = showFirstRunNotice(config, themes);
            if (!accepted) {
                Platform.exit();
                return;
            }
            config.set(LEGAL_ACCEPTED_KEY, "true");
            config.save();
        }

        MainView view = new MainView(config, themes);

        Scene scene = new Scene(view, 1120, 780);
        String css = App.class.getResource("/app.css").toExternalForm();
        scene.getStylesheets().add(css);

        stage.setTitle("TurboFFMPEG " + Version.CURRENT);
        stage.setMinWidth(980);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
    }

    private boolean showFirstRunNotice(AppConfig config, ThemeManager themes) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("TurboFFMPEG " + Version.CURRENT);
        dialog.setHeaderText(t("firstrun.header"));
        ButtonType continueType = new ButtonType(t("firstrun.continue"), ButtonBar.ButtonData.OK_DONE);
        ButtonType quitType = new ButtonType(t("firstrun.quit"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(quitType, continueType);

        Theme theme = themes.byId(config.get("theme", "principal"));
        String css = App.class.getResource("/app.css").toExternalForm();
        dialog.setOnShown(ev -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().getStylesheets().add(css);
            }
            dialog.getDialogPane().setStyle(theme.rootStyle());
            dialog.getDialogPane().setNodeOrientation(I18n.isRtl(I18n.current())
                    ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
        });

        Label brandLabel = new Label("TurboFFMPEG");
        brandLabel.getStyleClass().add("brand");

        Label copyrightLabel = new Label(t("about.copyright"));
        copyrightLabel.getStyleClass().add("hint");

        Label warningLabel = new Label(t("about.warning"));
        warningLabel.setWrapText(true);
        warningLabel.setMaxWidth(360);

        Hyperlink licenseLink = new Hyperlink("GNU AGPL-3.0");
        licenseLink.getStyleClass().add("license-link");
        licenseLink.setOnAction(e -> LegalLinks.openLicense());

        Label ffmpegLabel = new Label(t("about.ffmpeg"));
        ffmpegLabel.getStyleClass().add("hint");
        ffmpegLabel.setWrapText(true);
        ffmpegLabel.setMaxWidth(360);

        CheckBox readBox = new CheckBox(t("firstrun.read"));
        readBox.setWrapText(true);

        VBox box = new VBox(8, brandLabel, copyrightLabel, new Separator(),
                warningLabel, licenseLink, ffmpegLabel, new Separator(), readBox);
        box.setPadding(new Insets(18, 26, 12, 26));
        dialog.getDialogPane().setContent(box);

        Node continueButton = dialog.getDialogPane().lookupButton(continueType);
        continueButton.setDisable(true);
        readBox.selectedProperty().addListener((obs, oldValue, newValue) ->
                continueButton.setDisable(!Boolean.TRUE.equals(newValue)));

        Optional<ButtonType> result = dialog.showAndWait();
        return result.isPresent() && result.get() == continueType;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
