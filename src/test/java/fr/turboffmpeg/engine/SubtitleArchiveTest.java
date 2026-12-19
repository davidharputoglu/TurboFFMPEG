package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubtitleArchiveTest {

    @Test
    void detectsArchives() {
        assertTrue(SubtitleArchive.isArchive("film.zip"));
        assertTrue(SubtitleArchive.isArchive("FILM.RAR"));
        assertTrue(SubtitleArchive.isArchive("film.7z"));
        assertFalse(SubtitleArchive.isArchive("film.srt"));
    }

    @Test
    void extractsOnlySubtitlesFromZip(@TempDir Path dir) throws IOException {
        Path zip = dir.resolve("13.Assassins.zip");
        byte[] srt = "1\r\n00:00:00,000 --> 00:00:01,000\r\nDéjà vu\r\n".getBytes(Charset.forName("windows-1252"));
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new ZipEntry("13.Assassins.2010/13.Assassins.FR.srt"));
            out.write(srt);
            out.closeEntry();
            out.putNextEntry(new ZipEntry("13.Assassins.2010/release.nfo"));
            out.write("infos".getBytes());
            out.closeEntry();
            out.putNextEntry(new ZipEntry("__MACOSX/._13.Assassins.FR.srt"));
            out.write("x".getBytes());
            out.closeEntry();
        }
        List<Path> found = SubtitleArchive.extractSubtitles(zip, "fr");
        assertEquals(1, found.size());
        assertEquals("13.Assassins.FR.srt", found.get(0).getFileName().toString());
        byte[] converted = SubtitleText.toUtf8(Files.readAllBytes(found.get(0)), "fr");
        assertTrue(new String(converted, java.nio.charset.StandardCharsets.UTF_8).contains("Déjà vu"));
    }

    @Test
    void failsWhenArchiveHasNoSubtitles(@TempDir Path dir) throws IOException {
        Path zip = dir.resolve("vide.zip");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new ZipEntry("readme.nfo"));
            out.write("infos".getBytes());
            out.closeEntry();
        }
        assertThrows(IOException.class, () -> SubtitleArchive.extractSubtitles(zip, "fr"));
    }

    @Test
    void noSubtitleFromNfoOrText() {
        assertFalse(SubtitleArchive.isArchive("release.nfo"));
        assertFalse(CommandBuilder.isTextSubtitle("release.nfo"));
        assertTrue(CommandBuilder.isTextSubtitle("FILM.SRT"));
    }
}
