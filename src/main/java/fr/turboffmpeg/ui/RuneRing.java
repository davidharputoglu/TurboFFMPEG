package fr.turboffmpeg.ui;

import fr.turboffmpeg.engine.RuneScript;
import javafx.animation.AnimationTimer;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Voile affiché pendant chaque tâche : les runes turciques de TAMGA tournent autour du logo.
 * Le dessin reprend l'anneau de TAMGA (src/runes.js et src/app.js) : mots par défaut,
 * répétés pour faire le tour, taille adaptée au nombre de runes, vague de lumière de 3 s,
 * un tour complet en 30 s.
 */
public final class RuneRing extends StackPane {

    private static final int RING_MAX = 72;
    private static final double BOX = 440;
    private static final double RADIUS = 178;
    private static final double TURN_SECONDS = 30.0;
    private static final double GLOW_SECONDS = 3.0;

    private final Pane ringPane = new Pane();
    private final List<Text> glyphs = new ArrayList<>();
    private final ImageView logo = new ImageView();
    private final AnimationTimer timer;
    private long startNanos = -1;
    private boolean active;
    private String family = Font.getDefault().getFamily();

    public RuneRing() {
        getStyleClass().add("rune-overlay");
        setMouseTransparent(true);
        setAlignment(Pos.CENTER);
        setVisible(false);

        Font loaded = loadFont();
        if (loaded != null) {
            family = loaded.getFamily();
        }
        buildGlyphs();

        ringPane.setPrefSize(BOX, BOX);
        ringPane.setMinSize(BOX, BOX);
        ringPane.setMaxSize(BOX, BOX);
        ringPane.setPickOnBounds(false);

        Image img = loadLogo();
        if (img != null) {
            logo.setImage(img);
            logo.setFitWidth(118);
            logo.setPreserveRatio(true);
            logo.setSmooth(true);
            logo.getStyleClass().add("rune-logo");
        }
        Group logoGroup = new Group(logo);

        getChildren().addAll(ringPane, logoGroup);

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                animate(now);
            }
        };
    }

    private static Font loadFont() {
        try (InputStream in = RuneRing.class.getResourceAsStream("/fonts/NotoSansOldTurkic.ttf")) {
            if (in != null) {
                Font f = Font.loadFont(in, 21);
                if (f != null) {
                    return f;
                }
            }
        } catch (Exception ignored) {
            // Police absente : repli sur la police par défaut.
        }
        return null;
    }

    private static Image loadLogo() {
        try (InputStream in = RuneRing.class.getResourceAsStream("/turboffmpeg.png")) {
            if (in != null) {
                return new Image(in, 236, 0, true, true);
            }
        } catch (Exception ignored) {
            // Logo absent : l'anneau reste seul.
        }
        return null;
    }

    /** Une unité de l'anneau : les mots par défaut, runes séparées par « : », sans dépasser RING_MAX. */
    private static List<String> ringGlyphs() {
        List<List<String>> words = new ArrayList<>();
        for (String word : RuneScript.DEFAULT_WORDS) {
            List<String> runes = new ArrayList<>();
            RuneScript.transliterate(word).replace(" ", ":").codePoints()
                    .forEach(c -> runes.add(new String(Character.toChars(c))));
            runes.add(":");
            words.add(runes);
        }
        List<String> unit = new ArrayList<>();
        for (List<String> part : words) {
            if (!unit.isEmpty() && unit.size() + part.size() > RING_MAX) {
                break;
            }
            unit.addAll(part);
        }
        if (unit.isEmpty()) {
            unit.add(":");
        }
        int reps = Math.max(1, (int) Math.round(30.0 / unit.size()));
        List<String> all = new ArrayList<>();
        for (int r = 0; r < reps; r++) {
            all.addAll(unit);
        }
        return all;
    }

    private void buildGlyphs() {
        List<String> list = ringGlyphs();
        int n = list.size();
        int baseSize = Math.max(10, Math.min(21, (int) Math.floor(21.0 * 32 / n)));
        double size = baseSize * 1.8;
        Font font = Font.font(family, size);
        double cx = BOX / 2.0;
        double cy = BOX / 2.0;
        double step = 360.0 / n;
        for (int i = 0; i < n; i++) {
            Text t = new Text(list.get(i));
            t.setFont(font);
            t.getStyleClass().add("rune-glyph");
            t.setOpacity(0.22);
            double angle = i * step;
            double rad = Math.toRadians(angle);
            double w = t.getLayoutBounds().getWidth();
            double h = t.getLayoutBounds().getHeight();
            t.setLayoutX(cx + RADIUS * Math.sin(rad) - w / 2.0);
            t.setLayoutY(cy - RADIUS * Math.cos(rad) - h / 2.0);
            t.setRotate(angle);
            glyphs.add(t);
            ringPane.getChildren().add(t);
        }
    }

    /** Affiche (true) ou masque (false) le voile des runes. */
    public void setActive(boolean active) {
        if (this.active == active) {
            return;
        }
        this.active = active;
        if (active) {
            startNanos = -1;
            setVisible(true);
            timer.start();
        } else {
            timer.stop();
            setVisible(false);
        }
    }

    public boolean isActive() {
        return active;
    }

    private void animate(long now) {
        if (startNanos < 0) {
            startNanos = now;
        }
        double t = (now - startNanos) / 1_000_000_000.0;
        ringPane.setRotate((t * 360.0 / TURN_SECONDS) % 360.0);
        int n = glyphs.size();
        for (int i = 0; i < n; i++) {
            double phase = (t / GLOW_SECONDS) - (i / (double) n);
            phase -= Math.floor(phase);
            double d = (phase - 0.1) / 0.045;
            double glow = Math.exp(-(d * d));
            glyphs.get(i).setOpacity(0.22 + 0.78 * glow);
        }
        logo.setOpacity(0.85 + 0.15 * Math.sin(t * 2.0 * Math.PI / 1.6));
    }
}
