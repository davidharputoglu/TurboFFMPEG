package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandBuilderV02Test {

    private static String p(String first, String second) {
        return Path.of(first, second).toString();
    }

    @Test
    void addAudioTrackCopiesVideoAndAudioAndSetsMetadata() {
        List<String> a = CommandBuilder.addAudioTrack(
                Path.of("v", "main.mp4"), Path.of("v", "source.mkv"), 1, "fra", "VF", 2, Path.of("out", "film.multi.mkv"));
        assertEquals("-i", a.get(0));
        assertEquals(p("v", "main.mp4"), a.get(1));
        assertEquals("-i", a.get(2));
        assertEquals(p("v", "source.mkv"), a.get(3));
        String joined = String.join(" ", a);
        assertTrue(joined.contains("-map 0:v?"));
        assertTrue(joined.contains("-map 0:a?"));
        assertTrue(joined.contains("-map 1:a:1"));
        assertTrue(joined.contains("-map 0:s?"));
        assertTrue(joined.contains("-c:v copy"));
        assertTrue(joined.contains("-c:a copy"));
        assertTrue(joined.contains("-c:s copy"));
        assertTrue(joined.contains("-metadata:s:a:2 language=fra"));
        assertTrue(joined.contains("-metadata:s:a:2 title=VF"));
        assertEquals(p("out", "film.multi.mkv"), a.get(a.size() - 1));
    }

    @Test
    void addAudioTrackWithoutMetadataAndMp4DropsSubtitles() {
        List<String> a = CommandBuilder.addAudioTrack(
                Path.of("v", "main.mp4"), Path.of("v", "source.mp4"), 0, " ", "", 1, Path.of("out", "film.mp4"));
        String joined = String.join(" ", a);
        assertFalse(joined.contains("-map 0:s?"));
        assertFalse(joined.contains("language="));
        assertFalse(joined.contains("title="));
        assertTrue(joined.contains("-map 1:a:0"));
    }

    @Test
    void removeSubtitleTrackMapsAllThenNegativeStream() {
        List<String> a = CommandBuilder.removeSubtitleTrack(Path.of("v", "in.mkv"), 2, Path.of("out", "out.mkv"));
        assertEquals(List.of("-i", p("v", "in.mkv"), "-map", "0", "-map", "-0:s:2", "-c", "copy", p("out", "out.mkv")), a);
    }

    @Test
    void parseTimeSecondsHandlesFormats() {
        assertEquals(0, CommandBuilder.parseTimeSeconds(""));
        assertEquals(0, CommandBuilder.parseTimeSeconds(null));
        assertEquals(90, CommandBuilder.parseTimeSeconds("90"), 0.001);
        assertEquals(45.5, CommandBuilder.parseTimeSeconds("45,5"), 0.001);
        assertEquals(90, CommandBuilder.parseTimeSeconds("1:30"), 0.001);
        assertEquals(3723, CommandBuilder.parseTimeSeconds("01:02:03"), 0.001);
        assertEquals(-1, CommandBuilder.parseTimeSeconds("abc"), 0.001);
        assertEquals(-1, CommandBuilder.parseTimeSeconds("1:75"), 0.001);
        assertEquals(-1, CommandBuilder.parseTimeSeconds("1:2:3:4"), 0.001);
    }
}
