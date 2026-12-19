package fr.turboffmpeg.engine;

import java.util.List;
import java.util.Optional;

/**
 * Informations d'un fichier multimédia lues par ffprobe.
 */
public record MediaInfo(double durationSeconds, String formatName, long sizeBytes, long bitrate, List<Stream> streams) {

    public MediaInfo(double durationSeconds, String formatName, List<Stream> streams) {
        this(durationSeconds, formatName, 0, 0, streams);
    }

    public record Stream(
            int index,
            String type,
            String codec,
            int width,
            int height,
            String frameRate,
            int channels,
            String language,
            String title) {

        public boolean isVideo() {
            return "video".equals(type);
        }

        public boolean isAudio() {
            return "audio".equals(type);
        }

        public boolean isSubtitle() {
            return "subtitle".equals(type);
        }
    }

    public List<Stream> videos() {
        return streams.stream().filter(Stream::isVideo).toList();
    }

    public List<Stream> audios() {
        return streams.stream().filter(Stream::isAudio).toList();
    }

    public List<Stream> subtitles() {
        return streams.stream().filter(Stream::isSubtitle).toList();
    }

    public Optional<Stream> firstVideo() {
        return videos().stream().findFirst();
    }

    public String durationText() {
        long total = Math.round(durationSeconds);
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
    }
}
