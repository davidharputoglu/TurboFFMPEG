package fr.turboffmpeg;

import fr.turboffmpeg.config.AppConfig;
import fr.turboffmpeg.i18n.I18n;
import fr.turboffmpeg.theme.ThemeManager;
import fr.turboffmpeg.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Application graphique TurboFFMPEG.
 */
public class App extends Application {

    @Override
    public void start(Stage stage) {
        AppConfig config = AppConfig.load();
        I18n.setLanguage(config.language());
        ThemeManager themes = new ThemeManager(config);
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

    public static void main(String[] args) {
        launch(args);
    }
}
