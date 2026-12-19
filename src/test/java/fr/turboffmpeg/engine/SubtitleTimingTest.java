package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SubtitleTimingTest {

    @Test
    void shiftPositiveOnSrt() {
        String in = "1\n00:00:01,000 --> 00:00:03,500\nBonjour\n";
        String out = SubtitleTiming.shift(in, 1.5);
        assertEquals("1\n00:00:02,500 --> 00:00:05,000\nBonjour\n", out);
    }

    @Test
    void shiftNegativeClampsAtZero() {
        String in = "1\n00:00:00,500 --> 00:00:02,000\nSalut\n";
        String out = SubtitleTiming.shift(in, -2);
        assertEquals("1\n00:00:00,000 --> 00:00:00,000\nSalut\n", out);
    }

    @Test
    void shiftKeepsVttSeparatorAndText() {
        String in = "WEBVTT\n\n00:01:00.000 --> 00:01:02.000\nLigne 1\nLigne 2\n";
        String out = SubtitleTiming.shift(in, 10);
        assertTrue(out.contains("00:01:10.000 --> 00:01:12.000"));
        assertTrue(out.contains("Ligne 1\nLigne 2"));
    }

    @Test
    void shiftZeroReturnsSameContent() {
        String in = "1\n00:00:01,000 --> 00:00:02,000\nA\n";
        assertSame(in, SubtitleTiming.shift(in, 0));
    }

    @Test
    void shiftedFileWritesTempSrt(@TempDir Path dir) throws Exception {
        Path src = dir.resolve("film.srt");
        Files.writeString(src, "1\n00:00:01,000 --> 00:00:02,000\nTexte\n", StandardCharsets.UTF_8);
        assertSame(src, SubtitleTiming.shiftedFile(src, 0));
        Path shifted = SubtitleTiming.shiftedFile(src, 2.0);
        assertNotNull(shifted);
        assertNotSame(src, shifted);
        assertTrue(Files.readString(shifted, StandardCharsets.UTF_8).contains("00:00:03,000 --> 00:00:04,000"));
        Path ass = dir.resolve("film.ass");
        Files.writeString(ass, "[Script Info]", StandardCharsets.UTF_8);
        assertNull(SubtitleTiming.shiftedFile(ass, 1.0));
    }
}
