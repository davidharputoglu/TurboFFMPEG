package fr.turboffmpeg.ui;

import javafx.collections.ListChangeListener;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.net.URL;

/**
 * Icône et logo de l'application (même image PNG pour les fenêtres, les dialogues et la marque).
 */
public final class AppIcon {

    public static final String RESOURCE = "/turboffmpeg.png";
    private static Image image;

    private AppIcon() {
    }

    /**
     * Image de l'application, ou null si la ressource est absente.
     */
    public static Image image() {
        if (image == null) {
            URL url = AppIcon.class.getResource(RESOURCE);
            if (url != null) {
                image = new Image(url.toExternalForm());
            }
        }
        return image;
    }

    /**
     * Applique l'icône à la fenêtre principale, aux dialogues et à toute fenêtre ouverte ensuite.
     */
    public static void install() {
        for (Window window : Window.getWindows()) {
            apply(window);
        }
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                for (Window window : change.getAddedSubList()) {
                    apply(window);
                }
            }
        });
    }

    private static void apply(Window window) {
        if (window instanceof Stage stage) {
            Image img = image();
            if (img != null && !stage.getIcons().contains(img)) {
                stage.getIcons().add(img);
            }
        }
    }
}
