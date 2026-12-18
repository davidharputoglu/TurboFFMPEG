package fr.turboffmpeg.i18n;

import javafx.scene.image.Image;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Drapeaux des langues, chargés depuis /flags/<code>.png.
 */
public final class Flags {

    private static final Map<String, Image> CACHE = new HashMap<>();

    private Flags() {
    }

    public static Image get(String code) {
        if (code == null) {
            return null;
        }
        return CACHE.computeIfAbsent(code, c -> {
            try (InputStream in = Flags.class.getResourceAsStream("/flags/" + c + ".png")) {
                if (in == null) {
                    return null;
                }
                Image img = new Image(in);
                return img.isError() ? null : img;
            } catch (Exception e) {
                return null;
            }
        });
    }
}
