package fr.turboffmpeg.engine;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

/**
 * Convertit les sous-titres textuels en UTF-8.
 * Beaucoup de fichiers .srt telecharges sont encodes en Windows-1252 (francais)
 * ou Windows-1254 (turc) : sans conversion, les accents s'affichent mal.
 */
public final class SubtitleText {

    private SubtitleText() {
    }

    /** Vrai si les octets donnes sont de l'UTF-8 valide. */
    static boolean isValidUtf8(byte[] data, int offset, int length) {
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(data, offset, length));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    private static boolean isTurkish(String language) {
        String l = language == null ? "" : language.trim().toLowerCase(Locale.ROOT);
        return l.equals("tr") || l.equals("tur") || l.equals("az") || l.equals("aze");
    }

    /**
     * Renvoie le contenu en UTF-8. Si le texte est deja en UTF-8, il est renvoye tel quel
     * (sans le BOM). Sinon il est decode en Windows-1254 pour le turc, Windows-1252 sinon.
     */
    public static byte[] toUtf8(byte[] data, String language) {
        if (data == null || data.length == 0) {
            return data;
        }
        int bom = 0;
        if (data.length >= 3 && (data[0] & 0xFF) == 0xEF && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) {
            bom = 3;
        }
        if (isValidUtf8(data, bom, data.length - bom)) {
            return bom == 0 ? data : Arrays.copyOfRange(data, bom, data.length);
        }
        Charset source = isTurkish(language) ? Charset.forName("windows-1254") : Charset.forName("windows-1252");
        return new String(data, source).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Renvoie le fichier tel quel s'il est deja en UTF-8, sinon une copie temporaire en UTF-8.
     */
    public static Path ensureUtf8(Path file, String language) throws IOException {
        byte[] data = Files.readAllBytes(file);
        byte[] utf8 = toUtf8(data, language);
        if (utf8 == data) {
            return file;
        }
        String name = file.getFileName() == null ? "subs.srt" : file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String suffix = dot > 0 ? name.substring(dot) : ".srt";
        Path tmp = Files.createTempFile("turboffmpeg-subs-", suffix);
        Files.write(tmp, utf8);
        tmp.toFile().deleteOnExit();
        return tmp;
    }
}
