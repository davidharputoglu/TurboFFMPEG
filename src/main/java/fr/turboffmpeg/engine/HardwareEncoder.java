package fr.turboffmpeg.engine;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Détecte un encodeur vidéo matériel disponible (NVIDIA, Intel, AMD, Apple).
 */
public final class HardwareEncoder {

    public record Encoder(String codec, String label) {
    }

    private static final List<Encoder> CANDIDATES = List.of(
            new Encoder("h264_nvenc", "NVIDIA NVENC"),
            new Encoder("h264_qsv", "Intel Quick Sync"),
            new Encoder("h264_amf", "AMD AMF"),
            new Encoder("h264_videotoolbox", "Apple VideoToolbox"));

    private HardwareEncoder() {
    }

    /**
     * Premier encodeur matériel qui réussit un petit encodage réel, ou null.
     */
    public static Encoder detect(Path ffmpeg) {
        if (ffmpeg == null) {
            return null;
        }
        for (Encoder e : CANDIDATES) {
            if (supports(ffmpeg, e.codec())) {
                return e;
            }
        }
        return null;
    }

    /**
     * Vrai si ffmpeg réussit un petit encodage de test avec ce codec.
     */
    public static boolean supports(Path ffmpeg, String codec) {
        if (ffmpeg == null || codec == null || codec.isBlank()) {
            return false;
        }
        try {
            Process p = new ProcessBuilder(
                    ffmpeg.toString(),
                    "-hide_banner", "-loglevel", "error",
                    "-f", "lavfi", "-i", "testsrc=size=256x144:rate=25:duration=0.2",
                    "-c:v", codec, "-f", "null", "-")
                    .redirectErrorStream(true)
                    .start();
            p.getInputStream().readAllBytes();
            boolean finished = p.waitFor(8, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                p.waitFor(2, TimeUnit.SECONDS);
                return false;
            }
            return p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
