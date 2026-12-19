package fr.turboffmpeg.engine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Décale les horodatages d'un sous-titre .srt ou .vtt (avance ou retard).
 */
public final class SubtitleTiming {

    private static final Pattern TIME = Pattern.compile("(\\d{1,2}):(\\d{2}):(\\d{2})([,.'])(\\d{1,3})");

    private SubtitleTiming() {
    }

    /**
     * Renvoie le contenu avec tous les horodatages décalés de offsetSeconds
     * (positif = plus tard, négatif = plus tôt, jamais avant 0).
     */
    public static String shift(String content, double offsetSeconds) {
        if (content == null || content.isEmpty() || Math.abs(offsetSeconds) < 0.0005) {
            return content;
        }
        long offsetMs = Math.round(offsetSeconds * 1000.0);
        Matcher m = TIME.matcher(content);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            long ms = toMillis(m.group(1), m.group(2), m.group(3), m.group(5));
            long shifted = Math.max(0, ms + offsetMs);
            String replacement = format(shifted, m.group(4));
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static long toMillis(String h, String min, String sec, String frac) {
        long hours = Long.parseLong(h);
        long minutes = Long.parseLong(min);
        long seconds = Long.parseLong(sec);
        long millis;
        if (frac.length() == 1) {
            millis = Long.parseLong(frac) * 100;
        } else if (frac.length() == 2) {
            millis = Long.parseLong(frac) * 10;
        } else {
            millis = Long.parseLong(frac.substring(0, 3));
        }
        return ((hours * 60 + minutes) * 60 + seconds) * 1000 + millis;
    }

    private static String format(long millis, String separator) {
        long total = Math.max(0, millis);
        long ms = total % 1000;
        long totalSeconds = total / 1000;
        long sec = totalSeconds % 60;
        long totalMinutes = totalSeconds / 60;
        long min = totalMinutes % 60;
        long hours = totalMinutes / 60;
        return String.format(Locale.ROOT, "%02d:%02d:%02d%s%03d", hours, min, sec, separator, ms);
    }

    /**
     * Renvoie le fichier tel quel si offsetSeconds vaut 0, sinon une copie temporaire décalée.
     * Renvoie null si le décalage ne peut pas être appliqué (format non texte).
     */
    public static Path shiftedFile(Path source, double offsetSeconds) throws IOException {
        if (source == null) {
            return null;
        }
        if (Math.abs(offsetSeconds) < 0.0005) {
            return source;
        }
        String name = source.getFileName() == null ? "" : source.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".srt") && !name.endsWith(".vtt")) {
            return null;
        }
        String content = Files.readString(source, StandardCharsets.UTF_8);
        String shifted = shift(content, offsetSeconds);
        String suffix = name.endsWith(".vtt") ? ".vtt" : ".srt";
        Path tmp = Files.createTempFile("turboffmpeg-subs-shift-", suffix);
        Files.writeString(tmp, shifted, StandardCharsets.UTF_8);
        tmp.toFile().deleteOnExit();
        return tmp;
    }
}
