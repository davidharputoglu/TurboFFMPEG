package fr.turboffmpeg.ui;

import org.junit.jupiter.api.Test;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundPlayerTest {

    @Test
    void everyCueIsAShortValidWav() throws Exception {
        for (SoundPlayer.Cue cue : SoundPlayer.Cue.values()) {
            URL url = SoundPlayerTest.class.getResource(cue.resourcePath());
            assertNotNull(url, "son manquant : " + cue.resourcePath());
            try (AudioInputStream in = AudioSystem.getAudioInputStream(url)) {
                assertNotNull(in.getFormat());
                assertEquals(1, in.getFormat().getChannels());
                double seconds = in.getFrameLength() / in.getFormat().getFrameRate();
                assertTrue(seconds > 0.1 && seconds < 1.0, "durée du son " + cue + " : " + seconds);
            }
        }
    }

    @Test
    void muteStopsPlaybackWithoutError() {
        SoundPlayer.setEnabled(false);
        SoundPlayer.play(SoundPlayer.Cue.DONE);
        SoundPlayer.setEnabled(true);
        assertTrue(SoundPlayer.isEnabled());
        SoundPlayer.play(SoundPlayer.Cue.START);
    }
}
