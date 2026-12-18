package fr.turboffmpeg.engine;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Construit les arguments ffmpeg pour chaque fonction.
 * Chaque argument est une entrée séparée de la liste : aucun découpage de chaîne.
 */
public final class CommandBuilder {

    private CommandBuilder() {
    }

    // ---------- Conversion ----------

    public record ConvertSpec(
            Path input,
            Path output,
            String container,
            String videoCodec,
            String audioCodec,
            int crf,
            String resolution,
            String fps,
            String audioBitrate,
            boolean copySubs) {
    }

    public static List<String> convert(ConvertSpec s) {
        List<String> a = new ArrayList<>();
        a.add("-i");
        a.add(s.input().toString());

        boolean audioOnly = isAudioContainer(s.container());
        boolean gif = "gif".equals(s.container());

        if (audioOnly) {
            a.add("-vn");
        } else if (gif) {
            a.add("-vf");
            a.add("fps=15,scale=480:-1:flags=lanczos");
            a.add("-loop");
            a.add("0");
        } else {
            if (s.videoCodec() == null || "copy".equals(s.videoCodec())) {
                a.add("-c:v");
                a.add("copy");
            } else {
                a.add("-c:v");
                a.add(s.videoCodec());
                a.add("-crf");
                a.add(String.valueOf(s.crf));
                if (s.videoCodec().startsWith("libx26")) {
                    a.add("-preset");
                    a.add("medium");
                }
            }
            if (s.resolution() != null && !"auto".equals(s.resolution())) {
                String[] wh = s.resolution().split("x");
                a.add("-vf");
                a.add("scale=" + wh[0] + ":" + wh[1]
                        + ":force_original_aspect_ratio=decrease:force_divisible_by=2");
            }
            if (s.fps() != null && !s.fps().isBlank() && !"auto".equals(s.fps())) {
                a.add("-r");
                a.add(s.fps().trim());
            }
            if (s.copySubs() && !"mp4".equals(s.container())) {
                a.add("-c:s");
                a.add("copy");
            } else if (s.copySubs() && "mp4".equals(s.container())) {
                a.add("-c:s");
                a.add("mov_text");
            }
        }

        if ("gif".equals(s.container())) {
            a.add("-an");
        } else if (s.audioCodec() == null || "copy".equals(s.audioCodec())) {
            if (!audioOnly) {
                a.add("-c:a");
                a.add("copy");
            } else {
                throw new IllegalArgumentException("Choisissez un codec audio pour un fichier audio seul.");
            }
        } else {
            a.add("-c:a");
            a.add(s.audioCodec());
            if (s.audioBitrate() != null && !s.audioBitrate().isBlank()
                    && !"flac".equals(s.audioCodec()) && !"pcm_s16le".equals(s.audioCodec())) {
                a.add("-b:a");
                a.add(s.audioBitrate().trim());
            }
        }

        // Un codec copié n'est pas compatible avec tous les conteneurs : on prévient par une erreur claire.
        if ("mp4".equals(s.container()) || "mov".equals(s.container())) {
            if ("libvpx-vp9".equals(s.videoCodec()) || "libaom-av1".equals(s.videoCodec())) {
                throw new IllegalArgumentException("Ce codec vidéo nécessite le conteneur mkv ou webm.");
            }
        }
        a.add(s.output().toString());
        return a;
    }

    // ---------- Découpe ----------

    public record TrimSpec(Path input, Path output, String start, String duration, boolean copyStreams) {
    }

    public static List<String> trim(TrimSpec s) {
        List<String> a = new ArrayList<>();
        if (s.start() != null && !s.start().isBlank()) {
            validateTime(s.start(), "début");
            a.add("-ss");
            a.add(s.start().trim());
        }
        a.add("-i");
        a.add(s.input().toString());
        if (s.duration() != null && !s.duration().isBlank()) {
            validateTime(s.duration(), "durée");
            a.add("-t");
            a.add(s.duration().trim());
        }
        if (s.copyStreams()) {
            a.add("-c");
            a.add("copy");
            a.add("-avoid_negative_ts");
            a.add("make_zero");
        } else {
            a.add("-c:v");
            a.add("libx264");
            a.add("-crf");
            a.add("20");
            a.add("-preset");
            a.add("medium");
            a.add("-c:a");
            a.add("aac");
            a.add("-b:a");
            a.add("192k");
        }
        a.add(s.output().toString());
        return a;
    }

    // ---------- Audio ----------

    public static List<String> extractAudio(Path input, Path output, String format) {
        List<String> a = new ArrayList<>();
        a.add("-i");
        a.add(input.toString());
        a.add("-vn");
        a.add("-sn");
        switch (format) {
            case "mp3" -> {
                a.add("-c:a");
                a.add("libmp3lame");
                a.add("-b:a");
                a.add("192k");
            }
            case "wav" -> {
                a.add("-c:a");
                a.add("pcm_s16le");
            }
            case "flac" -> {
                a.add("-c:a");
                a.add("flac");
            }
            case "opus" -> {
                a.add("-c:a");
                a.add("libopus");
                a.add("-b:a");
                a.add("128k");
            }
            case "aac", "m4a" -> {
                a.add("-c:a");
                a.add("aac");
                a.add("-b:a");
                a.add("192k");
            }
            default -> throw new IllegalArgumentException("Format audio inconnu : " + format);
        }
        a.add(output.toString());
        return a;
    }

    public static List<String> normalizeAudio(Path input, Path output, double targetLufs) {
        List<String> a = new ArrayList<>();
        a.add("-i");
        a.add(input.toString());
        a.add("-c:v");
        a.add("copy");
        a.add("-af");
        a.add(String.format(Locale.ROOT, "loudnorm=I=%.1f:TP=-1.5:LRA=11", targetLufs));
        a.add("-c:a");
        a.add("aac");
        a.add("-b:a");
        a.add("192k");
        a.add(output.toString());
        return a;
    }

    public static List<String> replaceAudio(Path video, Path newAudio, Path output) {
        return List.of(
                "-i", video.toString(),
                "-i", newAudio.toString(),
                "-map", "0:v:0",
                "-map", "1:a:0",
                "-c:v", "copy",
                "-c:a", "aac",
                "-b:a", "192k",
                "-shortest",
                output.toString());
    }

    // ---------- Sous-titres ----------

    /**
     * mode : "embed" (piste intégrée), "burn" (incrusté dans l'image), "extract", "remove".
     */
    public static List<String> addSubtitles(Path video, Path subtitles, Path output, String language,
                                            String title, boolean burn, boolean mp4Output) {
        List<String> a = new ArrayList<>();
        if (burn) {
            a.add("-i");
            a.add(video.toString());
            a.add("-vf");
            a.add("subtitles=" + escapeFilterPath(subtitles));
            a.add("-c:v");
            a.add("libx264");
            a.add("-crf");
            a.add("20");
            a.add("-preset");
            a.add("medium");
            a.add("-c:a");
            a.add("copy");
            a.add(output.toString());
            return a;
        }
        a.add("-i");
        a.add(video.toString());
        a.add("-i");
        a.add(subtitles.toString());
        a.add("-map");
        a.add("0:v?");
        a.add("-map");
        a.add("0:a?");
        a.add("-map");
        a.add("0:s?");
        a.add("-map");
        a.add("1:s:0");
        a.add("-c:v");
        a.add("copy");
        a.add("-c:a");
        a.add("copy");
        a.add("-c:s");
        a.add(mp4Output ? "mov_text" : "srt");
        int subtitleIndex = 0;
        if (language != null && !language.isBlank()) {
            a.add("-metadata:s:s:" + subtitleIndex);
            a.add("language=" + language.trim());
        }
        if (title != null && !title.isBlank()) {
            a.add("-metadata:s:s:" + subtitleIndex);
            a.add("title=" + title.trim());
        }
        a.add(output.toString());
        return a;
    }

    public static List<String> extractSubtitles(Path video, int subtitleStreamIndex, Path output) {
        return List.of(
                "-i", video.toString(),
                "-map", "0:s:" + Math.max(0, subtitleStreamIndex),
                "-c:s", "srt",
                output.toString());
    }

    public static List<String> removeSubtitles(Path video, Path output) {
        return List.of(
                "-i", video.toString(),
                "-map", "0",
                "-c", "copy",
                "-sn",
                output.toString());
    }

    // ---------- Utilitaires ----------

    public static boolean isAudioContainer(String container) {
        return switch (container == null ? "" : container) {
            case "mp3", "wav", "flac", "m4a", "aac", "ogg", "opus" -> true;
            default -> false;
        };
    }

    public static boolean isTextSubtitle(String fileName) {
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".srt") || lower.endsWith(".ass") || lower.endsWith(".ssa")
                || lower.endsWith(".vtt") || lower.endsWith(".sub");
    }

    /**
     * Échappe un chemin pour un filtre ffmpeg (par exemple subtitles=...).
     * Les deux niveaux d'échappement (filtre puis option) sont appliqués.
     */
    public static String escapeFilterPath(Path path) {
        String p = path.toAbsolutePath().toString().replace('\\', '/');
        StringBuilder sb = new StringBuilder();
        for (char c : p.toCharArray()) {
            switch (c) {
                case ':' -> sb.append("\\:");
                case '\'' -> sb.append("\\'");
                case ',' -> sb.append("\\,");
                case ';' -> sb.append("\\;");
                case '[' -> sb.append("\\[");
                case ']' -> sb.append("\\]");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    private static void validateTime(String value, String label) {
        if (!value.trim().matches("\\d+(\\.\\d+)?(:\\d{1,2}){0,2}")) {
            throw new IllegalArgumentException("Temps invalide pour " + label + " : " + value
                    + " (exemples : 90, 1:30, 01:02:03)");
        }
    }
}
