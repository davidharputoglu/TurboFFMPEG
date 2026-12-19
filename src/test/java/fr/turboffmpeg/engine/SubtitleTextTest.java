package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubtitleTextTest {

    @Test
    void keepsUtf8TextAsIs() {
        byte[] utf8 = "1\n00:00:01,000 --> 00:00:02,000\nTout est en place, déjà vu\n"
                .getBytes(StandardCharsets.UTF_8);
        assertTrue(SubtitleText.isValidUtf8(utf8, 0, utf8.length));
        assertSame(utf8, SubtitleText.toUtf8(utf8, "fr"));
    }

    @Test
    void stripsUtf8Bom() {
        byte[] body = "1\nBonjour\n".getBytes(StandardCharsets.UTF_8);
        byte[] withBom = new byte[body.length + 3];
        withBom[0] = (byte) 0xEF;
        withBom[1] = (byte) 0xBB;
        withBom[2] = (byte) 0xBF;
        System.arraycopy(body, 0, withBom, 3, body.length);
        assertArrayEquals(body, SubtitleText.toUtf8(withBom, "fr"));
    }

    @Test
    void convertsWindows1252French() {
        byte[] cp1252 = "1\nDéjà vu, élève\n".getBytes(Charset.forName("windows-1252"));
        assertFalse(SubtitleText.isValidUtf8(cp1252, 0, cp1252.length));
        byte[] converted = SubtitleText.toUtf8(cp1252, "fr");
        assertEquals("1\nDéjà vu, élève\n", new String(converted, StandardCharsets.UTF_8));
    }

    @Test
    void convertsWindows1254Turkish() {
        byte[] cp1254 = "1\nTürkçe altyazı, şaşırdım\n".getBytes(Charset.forName("windows-1254"));
        assertFalse(SubtitleText.isValidUtf8(cp1254, 0, cp1254.length));
        byte[] converted = SubtitleText.toUtf8(cp1254, "tur");
        assertEquals("1\nTürkçe altyazı, şaşırdım\n", new String(converted, StandardCharsets.UTF_8));
    }
}
