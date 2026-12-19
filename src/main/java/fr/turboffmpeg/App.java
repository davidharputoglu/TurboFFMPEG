package fr.turboffmpeg;

import fr.turboffmpeg.config.AppConfig;
import fr.turboffmpeg.i18n.I18n;
import fr.turboffmpeg.theme.Theme;
import fr.turboffmpeg.theme.ThemeManager;
import fr.turboffmpeg.ui.AppIcon;
import fr.turboffmpeg.ui.LegalLinks;
import fr.turboffmpeg.ui.MainView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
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
        AppIcon.install();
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

        // La fenetre doit toujours tenir dans l'ecran (barre des taches et decorations comprises),
        // sinon la barre du bas (Lancer, Pause, Annuler) sort de l'ecran sur les petits ecrans.
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        Rectangle2D fullScreen = Screen.getPrimary().getBounds();
        double availableHeight = screen.getHeight();
        if (availableHeight >= fullScreen.getHeight() - 1) {
            // Le systeme ne retire pas la barre des taches des limites visibles : on garde une marge.
            availableHeight -= 72;
        }
        double maxWidth = Math.max(760, Math.min(screen.getWidth(), fullScreen.getWidth()) - 24);
        double maxHeight = Math.max(460, availableHeight - 48);
        double width = Math.min(parseDimension(config.get("window.width", "1120"), 1120, 980), maxWidth);
        double height = Math.min(parseDimension(config.get("window.height", "780"), 780, 600), maxHeight);
        Scene scene = new Scene(view, width, height);
        String css = App.class.getResource("/app.css").toExternalForm();
        scene.getStylesheets().add(css);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN),
                view::openFileForCurrentPage);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.ENTER, KeyCombination.CONTROL_DOWN),
                view::runCurrentPage);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                view.cancelCurrentTask();
            }
        });

        stage.setTitle("TurboFFMPEG " + Version.CURRENT);
        stage.setMinWidth(Math.min(900, maxWidth));
        stage.setMinHeight(Math.min(600, maxHeight));
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> {
            if (!stage.isMaximized() && !stage.isIconified() && scene.getWidth() > 0 && scene.getHeight() > 0) {
                config.set("window.width", String.valueOf(Math.round(scene.getWidth())));
                config.set("window.height", String.valueOf(Math.round(scene.getHeight())));
                config.save();
            }
        });
        stage.show();
        // Le gestionnaire de fenetres peut agrandir la fenetre apres l'affichage :
        // on la ramene dans l'ecran pour que la barre du bas reste visible.
        Platform.runLater(() -> {
            if (stage.getHeight() > maxHeight + 1) {
                stage.setHeight(maxHeight);
            }
            if (stage.getWidth() > maxWidth + 1) {
                stage.setWidth(maxWidth);
            }
            double bottomLimit = screen.getMaxY() > 0 ? screen.getMaxY() : fullScreen.getMaxY();
            if (stage.getY() + stage.getHeight() > bottomLimit) {
                stage.setY(Math.max(0, bottomLimit - stage.getHeight()));
            }
        });
    }

    private static double parseDimension(String value, double fallback, double minimum) {
        try {
            double v = Double.parseDouble(value == null ? "" : value.trim());
            return Math.max(minimum, Math.min(v, 5000));
        } catch (NumberFormatException e) {
            return fallback;
        }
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

        ImageView logo = new ImageView(AppIcon.image());
        logo.setFitWidth(56);
        logo.setFitHeight(56);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        HBox brandRow = new HBox(12, logo, brandLabel);
        brandRow.setAlignment(Pos.CENTER_LEFT);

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

        VBox box = new VBox(8, brandRow, copyrightLabel, new Separator(),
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
