package fr.turboffmpeg.engine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Lit les informations d'un fichier avec ffprobe.
 */
public final class ProbeService {

    private ProbeService() {
    }

    public static MediaInfo probe(Path ffprobe, Path media) throws IOException, InterruptedException {
        if (ffprobe == null) {
            throw new IOException("ffprobe est introuvable. Installez FFmpeg ou indiquez le chemin dans les réglages.");
        }
        ProcessBuilder pb = new ProcessBuilder(
                ffprobe.toString(),
                "-v", "error",
                "-print_format", "json",
                "-show_format",
                "-show_streams",
                media.toString());
        pb.redirectErrorStream(false);
        Process process = pb.start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String err = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
        boolean finished = process.waitFor(30, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IOException("ffprobe ne répond pas.");
        }
        if (process.exitValue() != 0) {
            throw new IOException("ffprobe a échoué : " + err.trim());
        }
        return parse(out);
    }

    public static MediaInfo parse(String json) throws IOException {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            double duration = 0;
            String formatName = "";
            long sizeBytes = 0;
            long bitrate = 0;
            if (root.has("format")) {
                JsonObject format = root.getAsJsonObject("format");
                formatName = getString(format, "format_name");
                duration = getDouble(format, "duration");
                sizeBytes = (long) getDouble(format, "size");
                bitrate = (long) getDouble(format, "bit_rate");
            }
            List<MediaInfo.Stream> streams = new ArrayList<>();
            JsonArray arr = root.has("streams") ? root.getAsJsonArray("streams") : new JsonArray();
            for (JsonElement el : arr) {
                JsonObject s = el.getAsJsonObject();
                JsonObject tags = s.has("tags") && s.get("tags").isJsonObject()
                        ? s.getAsJsonObject("tags") : new JsonObject();
                double streamDur = getDouble(s, "duration");
                if (duration <= 0 && streamDur > 0) {
                    duration = streamDur;
                }
                streams.add(new MediaInfo.Stream(
                        (int) getDouble(s, "index"),
                        getString(s, "codec_type"),
                        getString(s, "codec_name"),
                        (int) getDouble(s, "width"),
                        (int) getDouble(s, "height"),
                        getString(s, "r_frame_rate"),
                        (int) getDouble(s, "channels"),
                        getString(tags, "language"),
                        getString(tags, "title")));
            }
            return new MediaInfo(duration, formatName, sizeBytes, bitrate, List.copyOf(streams));
        } catch (RuntimeException e) {
            throw new IOException("Réponse ffprobe illisible : " + e.getMessage(), e);
        }
    }

    /**
     * Extrait une image de prévisualisation (largeur donnée, hauteur proportionnelle).
     * Renvoie le fichier créé, ou null en cas d'échec.
     */
    public static Path thumbnail(Path ffmpeg, Path media, Path destination, int width) {
        return thumbnailAt(ffmpeg, media, destination, width, 0);
    }

    /** Extrait une image de prévisualisation à une position donnée (en secondes). */
    public static Path thumbnailAt(Path ffmpeg, Path media, Path destination, int width, double seconds) {
        if (ffmpeg == null || media == null || destination == null) {
            return null;
        }
        try {
            if (destination.getParent() != null) {
                java.nio.file.Files.createDirectories(destination.getParent());
            }
            Process p = new ProcessBuilder(
                    ffmpeg.toString(),
                    "-hide_banner", "-loglevel", "error", "-y",
                    "-ss", String.format(java.util.Locale.ROOT, "%.3f", Math.max(0, seconds)),
                    "-i", media.toString(),
                    "-frames:v", "1",
                    "-vf", "scale=" + width + ":-2",
                    destination.toString())
                    .redirectErrorStream(true)
                    .start();
            p.getInputStream().readAllBytes();
            boolean finished = p.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                p.waitFor(2, TimeUnit.SECONDS);
                return null;
            }
            if (p.exitValue() == 0 && java.nio.file.Files.isRegularFile(destination)
                    && java.nio.file.Files.size(destination) > 0) {
                return destination;
            }
        } catch (Exception ignored) {
            // Aperçu indisponible : le reste de l'interface fonctionne.
        }
        return null;
    }

    private static String getString(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    private static double getDouble(JsonObject o, String key) {
        if (!o.has(key) || o.get(key).isJsonNull()) {
            return 0;
        }
        try {
            return Double.parseDouble(o.get(key).getAsString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
