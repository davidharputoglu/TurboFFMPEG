package fr.turboffmpeg.ui;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sons courts de l'interface : démarrage, fin, erreur, pause, reprise et annulation.
 * Les sons sont discrets et liés aux actions de conversion.
 * Si aucune sortie audio n'est disponible, l'application continue sans erreur.
 */
public final class SoundPlayer {

    public enum Cue {
        START("start.wav"),
        DONE("done.wav"),
        ERROR("error.wav"),
        PAUSE("pause.wav"),
        RESUME("resume.wav"),
        CANCEL("cancel.wav");

        private final String file;

        Cue(String file) {
            this.file = file;
        }

        public String resourcePath() {
            return "/sounds/" + file;
        }
    }

    private static volatile boolean enabled = true;
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ui-sounds");
        t.setDaemon(true);
        return t;
    });
    private static final long[] LAST_PLAY = new long[Cue.values().length];

    private SoundPlayer() {
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void play(Cue cue) {
        if (!enabled || cue == null) {
            return;
        }
        long now = System.currentTimeMillis();
        synchronized (LAST_PLAY) {
            int i = cue.ordinal();
            if (now - LAST_PLAY[i] < 120) {
                return;
            }
            LAST_PLAY[i] = now;
        }
        POOL.submit(() -> playNow(cue));
    }

    private static void playNow(Cue cue) {
        URL url = SoundPlayer.class.getResource(cue.resourcePath());
        if (url == null) {
            return;
        }
        try (AudioInputStream in = AudioSystem.getAudioInputStream(url)) {
            Clip clip = AudioSystem.getClip();
            clip.addLineListener(e -> {
                if (e.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.open(in);
            clip.start();
        } catch (Exception | LinkageError ignored) {
            // Pas de sortie audio (serveur, session distante) : on reste silencieux.
        }
    }
}
