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

    /** Conteneurs proposés en sortie. */
    public static final List<String> CONTAINERS = List.of(
            "mp4", "mkv", "webm", "mov", "avi", "m4v", "ts", "flv", "3gp", "wmv", "mpg", "gif",
            "ogg", "opus", "mp3", "wav", "flac", "m4a", "wma", "aiff");

    /** Codecs vidéo proposés. */
    public static final List<String> VIDEO_CODECS = List.of(
            "copy", "libx264", "libx265", "libvpx-vp9", "libaom-av1", "libtheora", "wmv2", "mpeg2video");

    /** Codecs audio proposés. */
    public static final List<String> AUDIO_CODECS = List.of(
            "copy", "aac", "libmp3lame", "libopus", "libvorbis", "wmav2", "mp2", "flac",
            "pcm_s16le", "pcm_s16be");

    /**
     * Résolutions proposées à la conversion : "auto" = taille d'origine, "upscale" = agrandir,
     * "custom" = largeur et hauteur saisies ("custom:300x540").
     */
    public static final List<String> RESOLUTIONS = List.of(
            "auto", "3840x2160", "1920x1080", "1280x720", "854x480", "640x360", "426x240", "256x144",
            "upscale", "custom");

    /**
     * Libellé court d'une résolution : "1920x1080" donne "1080p (Full HD) — 1920×1080",
     * "auto" donne autoLabel. Les noms SD, HD, Full HD et 4K UHD sont les noms standards.
     */
    public static String resolutionLabel(String resolution, String autoLabel) {
        if (resolution == null || resolution.isBlank() || "auto".equals(resolution.trim())) {
            return autoLabel;
        }
        String[] wh = resolution.trim().split("x");
        if (wh.length == 2 && wh[0].matches("\\d+") && wh[1].matches("\\d+")) {
            String size = wh[0] + "×" + wh[1];
            String name = switch (wh[1]) {
                case "2160" -> " (4K UHD)";
                case "1080" -> " (Full HD)";
                case "720" -> " (HD)";
                case "480" -> " (SD)";
                default -> "";
            };
            return wh[1] + "p" + name + " — " + size;
        }
        return resolution;
    }

    /** Formats d'extraction audio de la page Audio. */
    public static final List<String> EXTRACT_FORMATS = List.of(
            "mp3", "wav", "flac", "aac", "m4a", "opus", "ogg", "wma", "aiff");

    private static final List<String> ALL_VIDEO_CODECS = List.of(
            "copy", "libx264", "libx265", "libtheora", "wmv2", "mpeg2video");

    /** Codecs vidéo compatibles avec un conteneur. */
    public static List<String> videoCodecsFor(String container) {
        String c = container == null ? "" : container;
        if (isAudioContainer(c) || "gif".equals(c)) {
            return List.of();
        }
        return switch (c) {
            case "mkv" -> VIDEO_CODECS;
            case "webm" -> List.of("libvpx-vp9", "libaom-av1", "copy");
            case "avi" -> List.of("libx264", "libx265", "libtheora", "wmv2", "mpeg2video", "copy");
            case "ts" -> List.of("libx264", "libx265", "mpeg2video", "copy");
            case "flv" -> List.of("libx264", "copy");
            case "wmv" -> List.of("wmv2", "copy");
            case "mpg" -> List.of("mpeg2video", "copy");
            case "ogg" -> List.of("libtheora", "copy");
            case "mp4", "mov", "m4v", "3gp" -> List.of("libx264", "libx265", "copy");
            default -> ALL_VIDEO_CODECS;
        };
    }

    /** Codecs audio compatibles avec un conteneur. */
    public static List<String> audioCodecsFor(String container) {
        String c = container == null ? "" : container;
        return switch (c) {
            case "mp3" -> List.of("libmp3lame");
            case "wav" -> List.of("pcm_s16le");
            case "flac" -> List.of("flac");
            case "m4a", "aac" -> List.of("aac");
            case "opus" -> List.of("libopus");
            case "wma" -> List.of("wmav2");
            case "aiff" -> List.of("pcm_s16be");
            case "gif" -> List.of();
            case "webm" -> List.of("libopus", "libvorbis", "copy");
            case "ogg" -> List.of("libvorbis", "libopus", "flac", "copy");
            case "flv" -> List.of("aac", "libmp3lame", "copy");
            case "wmv" -> List.of("wmav2", "libmp3lame", "copy");
            case "mpg" -> List.of("mp2", "libmp3lame", "copy");
            case "ts" -> List.of("aac", "libmp3lame", "libopus", "mp2", "flac", "copy");
            case "mp4", "mov", "m4v", "3gp" -> List.of("aac", "libmp3lame", "libopus", "copy");
            default -> AUDIO_CODECS;
        };
    }

    public static String defaultVideoCodecFor(String container) {
        List<String> l = videoCodecsFor(container);
        return l.isEmpty() ? "copy" : l.get(0);
    }

    public static String defaultAudioCodecFor(String container) {
        List<String> l = audioCodecsFor(container);
        return l.isEmpty() ? "copy" : l.get(0);
    }

    /** Vérifie que le conteneur et les codecs sont connus et compatibles. */
    public static void validateCodecs(String container, String videoCodec, String audioCodec) {
        String c = container == null ? "" : container;
        if (!CONTAINERS.contains(c)) {
            throw new IllegalArgumentException("Format inconnu : " + container);
        }
        if (!isAudioContainer(c) && !"gif".equals(c) && videoCodec != null
                && !videoCodecsFor(c).contains(videoCodec)) {
            throw new IllegalArgumentException("Ce codec vidéo n'est pas compatible avec le conteneur " + c + ".");
        }
        if (!"gif".equals(c) && audioCodec != null) {
            if (isAudioContainer(c) && "copy".equals(audioCodec)) {
                throw new IllegalArgumentException("Choisissez un codec audio pour un fichier audio seul.");
            }
            if (!audioCodecsFor(c).contains(audioCodec)) {
                throw new IllegalArgumentException("Ce codec audio n'est pas compatible avec le conteneur " + c + ".");
            }
        }
    }

    // ---------- Conversion ----------

    /**
     * Filtres d'amélioration appliqués à la vidéo.
     */
    public record FilterSpec(int rotate, String crop, boolean sharpen, boolean denoise, boolean stabilize) {

        public static final FilterSpec NONE = new FilterSpec(0, "", false, false, false);

        public boolean active() {
            return rotate != 0
                    || (crop != null && !crop.isBlank())
                    || sharpen || denoise || stabilize;
        }
    }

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
            boolean copySubs,
            Double targetSizeMb,
            Double durationSeconds,
            String hardwareEncoder,
            FilterSpec filters,
            List<Integer> removedAudioStreams,
            List<Integer> removedSubtitleStreams) {

        /**
         * Constructeur sans suppression de pistes.
         */
        public ConvertSpec(Path input, Path output, String container, String videoCodec, String audioCodec,
                           int crf, String resolution, String fps, String audioBitrate, boolean copySubs,
                           Double targetSizeMb, Double durationSeconds, String hardwareEncoder, FilterSpec filters) {
            this(input, output, container, videoCodec, audioCodec, crf, resolution, fps, audioBitrate,
                    copySubs, targetSizeMb, durationSeconds, hardwareEncoder, filters, List.of(), List.of());
        }

        /**
         * Constructeur simple (sans taille cible, ni accélération matérielle, ni filtres).
         */
        public ConvertSpec(Path input, Path output, String container, String videoCodec, String audioCodec,
                           int crf, String resolution, String fps, String audioBitrate, boolean copySubs) {
            this(input, output, container, videoCodec, audioCodec, crf, resolution, fps, audioBitrate,
                    copySubs, null, null, null, FilterSpec.NONE);
        }
    }

    /**
     * Débit vidéo (kbps) pour tenir dans une taille cible, audio déduit.
     */
    public static int targetVideoBitrateKbps(double targetSizeMb, double durationSeconds, int audioKbps) {
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Durée du fichier inconnue : impossible de calculer la taille cible.");
        }
        double totalKbps = targetSizeMb * 8.0 * 1024.0 / durationSeconds;
        double videoKbps = (totalKbps - Math.max(0, audioKbps)) * 0.99;
        return (int) Math.max(100, Math.floor(videoKbps));
    }

    public static List<String> convert(ConvertSpec s) {
        List<String> a = new ArrayList<>();
        a.add("-i");
        a.add(s.input().toString());

        boolean audioOnly = isAudioContainer(s.container());
        boolean gif = "gif".equals(s.container());
        boolean targetSize = s.targetSizeMb() != null && s.targetSizeMb() > 0;
        validateCodecs(s.container(), s.videoCodec(), s.audioCodec());

        FilterSpec filters = s.filters() == null ? FilterSpec.NONE : s.filters();
        if (targetSize) {
            if (audioOnly || gif) {
                throw new IllegalArgumentException("La taille cible n'est pas disponible pour ce format.");
            }
            if (s.durationSeconds() == null || s.durationSeconds() <= 0) {
                throw new IllegalArgumentException("Durée du fichier inconnue : impossible de calculer la taille cible.");
            }
        }

        if (audioOnly) {
            a.add("-vn");
        } else if (gif) {
            a.add("-vf");
            a.add("fps=15,scale=480:-1:flags=lanczos");
            a.add("-loop");
            a.add("0");
        } else {
            boolean filtersActive = filters.active();
            boolean copyVideo = s.videoCodec() == null || "copy".equals(s.videoCodec());
            if (filtersActive && copyVideo) {
                throw new IllegalArgumentException(
                        "Les filtres demandent un réencodage vidéo (choisissez un codec autre que copy).");
            }
            if (filtersActive) {
                validateFilters(filters);
            }
            int videoKbps = targetSize
                    ? targetVideoBitrateKbps(s.targetSizeMb(), s.durationSeconds(),
                    audioKbpsForTarget(s.audioCodec(), s.audioBitrate()))
                    : 0;
            if (copyVideo && !targetSize) {
                a.add("-c:v");
                a.add("copy");
            } else {
                String codec = copyVideo ? "libx264" : s.videoCodec();
                String hw = hardwareFor(codec, s.hardwareEncoder());
                if (hw != null) {
                    appendHardwareVideo(a, hw, s.crf(), targetSize, videoKbps);
                } else {
                    a.add("-c:v");
                    a.add(codec);
                    if (targetSize) {
                        a.add("-b:v");
                        a.add(videoKbps + "k");
                    } else if ("libtheora".equals(codec)) {
                        int q = (int) Math.round((51 - s.crf()) * 10.0 / 51.0);
                        a.add("-q:v");
                        a.add(String.valueOf(Math.max(0, Math.min(10, q))));
                    } else if ("wmv2".equals(codec) || "mpeg2video".equals(codec)) {
                        int q = 2 + (int) Math.round(s.crf() * 29.0 / 51.0);
                        a.add("-q:v");
                        a.add(String.valueOf(Math.max(2, Math.min(31, q))));
                    } else {
                        a.add("-crf");
                        a.add(String.valueOf(s.crf()));
                    }
                    if (codec.startsWith("libx26")) {
                        a.add("-preset");
                        a.add("medium");
                    }
                }
            }
            List<String> vf = buildVideoFilters(filters, s.resolution());
            if (!vf.isEmpty()) {
                a.add("-vf");
                a.add(String.join(",", vf));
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
                    && !"flac".equals(s.audioCodec()) && !"pcm_s16le".equals(s.audioCodec())
                    && !"pcm_s16be".equals(s.audioCodec())) {
                a.add("-b:a");
                a.add(s.audioBitrate().trim());
            }
        }

        // Garde toutes les pistes audio et sous-titres, sauf celles retirees par l'utilisateur.
        List<Integer> removedAudio = s.removedAudioStreams() == null ? List.of() : s.removedAudioStreams();
        List<Integer> removedSubs = s.removedSubtitleStreams() == null ? List.of() : s.removedSubtitleStreams();
        if (audioOnly) {
            a.add("-map");
            a.add("0:a?");
            for (int i : removedAudio) {
                a.add("-map");
                a.add("-0:a:" + i);
            }
        } else if (!gif) {
            a.add("-map");
            a.add("0:v?");
            a.add("-map");
            a.add("0:a?");
            for (int i : removedAudio) {
                a.add("-map");
                a.add("-0:a:" + i);
            }
            if (s.copySubs()) {
                a.add("-map");
                a.add("0:s?");
                for (int i : removedSubs) {
                    a.add("-map");
                    a.add("-0:s:" + i);
                }
            }
        }

        a.add(s.output().toString());
        return a;
    }

    private static String hardwareFor(String codec, String hardwareEncoder) {
        if (hardwareEncoder == null || hardwareEncoder.isBlank()) {
            return null;
        }
        if (!"libx264".equals(codec) && !"libx265".equals(codec)) {
            return null;
        }
        String enc = hardwareEncoder.trim();
        if ("libx265".equals(codec) && enc.startsWith("h264_")) {
            return "hevc_" + enc.substring("h264_".length());
        }
        return enc;
    }

    private static void appendHardwareVideo(List<String> a, String enc, int crf, boolean targetSize, int videoKbps) {
        a.add("-c:v");
        a.add(enc);
        String e = enc.toLowerCase(Locale.ROOT);
        if (e.contains("_nvenc")) {
            a.add("-preset");
            a.add("medium");
            a.add("-rc:v");
            a.add("vbr");
            if (targetSize) {
                a.add("-b:v");
                a.add(videoKbps + "k");
            } else {
                a.add("-cq:v");
                a.add(String.valueOf(crf));
                a.add("-b:v");
                a.add("0");
            }
        } else if (e.contains("_qsv")) {
            a.add("-global_quality");
            a.add(String.valueOf(crf));
            if (targetSize) {
                a.add("-b:v");
                a.add(videoKbps + "k");
            }
        } else if (e.contains("_amf")) {
            a.add("-rc");
            a.add("cqp");
            a.add("-qp_i");
            a.add(String.valueOf(crf));
            a.add("-qp_p");
            a.add(String.valueOf(crf));
            if (targetSize) {
                a.add("-b:v");
                a.add(videoKbps + "k");
            }
        } else if (e.contains("_videotoolbox")) {
            int q = Math.max(1, Math.min(100, 100 - (int) Math.round(crf * 99.0 / 51.0)));
            a.add("-q:v");
            a.add(String.valueOf(q));
            if (targetSize) {
                a.add("-b:v");
                a.add(videoKbps + "k");
            }
        }
    }

    private static int audioKbpsForTarget(String audioCodec, String audioBitrate) {
        if (audioCodec == null || "copy".equals(audioCodec)) {
            return 0;
        }
        if ("flac".equals(audioCodec) || "pcm_s16le".equals(audioCodec) || "pcm_s16be".equals(audioCodec)) {
            return 0;
        }
        if (audioBitrate == null || audioBitrate.isBlank()) {
            return 192;
        }
        String b = audioBitrate.trim().toLowerCase(Locale.ROOT);
        if (b.endsWith("k")) {
            b = b.substring(0, b.length() - 1);
        }
        try {
            return Math.max(0, Integer.parseInt(b.trim()));
        } catch (NumberFormatException e) {
            return 192;
        }
    }

    private static void validateFilters(FilterSpec filters) {
        int rotate = filters.rotate();
        if (rotate != 0 && rotate != 90 && rotate != 180 && rotate != 270) {
            throw new IllegalArgumentException("Rotation invalide : " + rotate);
        }
        String crop = filters.crop();
        if (crop != null && !crop.isBlank() && !crop.trim().matches("\\d+:\\d+(:\\d+:\\d+)?")) {
            throw new IllegalArgumentException("Rognage invalide. Exemple : 1280:720:0:0");
        }
    }

    private static List<String> buildVideoFilters(FilterSpec filters, String resolution) {
        List<String> vf = new ArrayList<>();
        if (filters.active()) {
            switch (filters.rotate()) {
                case 90 -> vf.add("transpose=1");
                case 180 -> {
                    vf.add("hflip");
                    vf.add("vflip");
                }
                case 270 -> vf.add("transpose=2");
                default -> {
                    // Pas de rotation.
                }
            }
            String crop = filters.crop();
            if (crop != null && !crop.isBlank()) {
                String[] parts = crop.trim().split(":");
                String x = parts.length > 2 ? parts[2] : "0";
                String y = parts.length > 3 ? parts[3] : "0";
                vf.add("crop=" + parts[0] + ":" + parts[1] + ":" + x + ":" + y);
            }
            if (filters.sharpen()) {
                vf.add("unsharp=5:5:0.8:3:3:0.4");
            }
            if (filters.denoise()) {
                vf.add("hqdn3d=4:3:6:4.5");
            }
            if (filters.stabilize()) {
                vf.add("deshake");
            }
        }
        if (resolution != null && !"auto".equals(resolution.trim())) {
            String r = resolution.trim();
            if ("upscale".equals(r) || r.startsWith("upscale:")) {
                double factor = parseUpscaleFactor(r);
                String f = formatFactor(factor);
                vf.add("scale=iw*" + f + ":ih*" + f + ":flags=lanczos");
            } else if (r.startsWith("custom:")) {
                String[] wh = r.substring("custom:".length()).trim().toLowerCase(Locale.ROOT).split("x");
                if (wh.length != 2 || !wh[0].matches("\\d+") || !wh[1].matches("\\d+")) {
                    throw new IllegalArgumentException("Résolution personnalisée invalide : " + r);
                }
                vf.add("scale=" + wh[0] + ":" + wh[1] + ":flags=lanczos");
            } else {
                String[] wh = r.split("x");
                vf.add("scale=" + wh[0] + ":" + wh[1]
                        + ":force_original_aspect_ratio=decrease:force_divisible_by=2");
            }
        }
        return vf;
    }

    /** Facteur d'agrandissement : "upscale" donne 2, "upscale:3" donne 3. */
    private static double parseUpscaleFactor(String resolution) {
        if ("upscale".equals(resolution)) {
            return 2.0;
        }
        String text = resolution.substring("upscale:".length()).trim().replace(',', '.');
        double factor;
        try {
            factor = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Facteur d'agrandissement invalide : " + text);
        }
        if (!(factor > 0) || Double.isNaN(factor) || Double.isInfinite(factor)) {
            throw new IllegalArgumentException("Facteur d'agrandissement invalide : " + text);
        }
        return factor;
    }

    private static String formatFactor(double factor) {
        if (factor == Math.rint(factor) && Math.abs(factor) < 1_000_000) {
            return String.valueOf((long) factor);
        }
        return String.format(Locale.ROOT, "%s", factor);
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
            case "ogg" -> {
                a.add("-c:a");
                a.add("libvorbis");
                a.add("-b:a");
                a.add("192k");
            }
            case "wma" -> {
                a.add("-c:a");
                a.add("wmav2");
                a.add("-b:a");
                a.add("192k");
            }
            case "aiff" -> {
                a.add("-c:a");
                a.add("pcm_s16be");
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

    /**
     * Ajoute une piste audio d'une autre video dans la video principale, sans reencodage.
     * existingAudioCount : nombre de pistes audio deja presentes dans la video principale.
     */
    public static List<String> addAudioTrack(Path video, Path sourceVideo, int sourceAudioIndex,
                                             String language, String title, int existingAudioCount, Path output) {
        List<String> a = new ArrayList<>();
        a.add("-i");
        a.add(video.toString());
        a.add("-i");
        a.add(sourceVideo.toString());
        a.add("-map");
        a.add("0:v?");
        a.add("-map");
        a.add("0:a?");
        a.add("-map");
        a.add("1:a:" + Math.max(0, sourceAudioIndex));
        String name = output.getFileName() == null ? "" : output.getFileName().toString().toLowerCase(Locale.ROOT);
        boolean containerKeepsSubs = name.endsWith(".mkv") || name.endsWith(".webm") || name.endsWith(".mov");
        if (containerKeepsSubs) {
            a.add("-map");
            a.add("0:s?");
        }
        a.add("-c:v");
        a.add("copy");
        a.add("-c:a");
        a.add("copy");
        if (containerKeepsSubs) {
            a.add("-c:s");
            a.add("copy");
        }
        int idx = Math.max(0, existingAudioCount);
        if (language != null && !language.isBlank()) {
            a.add("-metadata:s:a:" + idx);
            a.add("language=" + language.trim());
        }
        if (title != null && !title.isBlank()) {
            a.add("-metadata:s:a:" + idx);
            a.add("title=" + title.trim());
        }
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

    /** Un fichier de sous-titres à ajouter, avec sa langue et son titre de piste. */
    public record SubtitleInput(Path file, String language, String title) {
    }

    /**
     * mode : "embed" (piste intégrée), "burn" (incrusté dans l'image), "extract", "remove".
     */
    public static List<String> addSubtitles(Path video, Path subtitles, Path output, String language,
                                            String title, boolean burn, boolean mp4Output) {
        return addSubtitles(video, List.of(new SubtitleInput(subtitles, language, title)), output, 0, burn, mp4Output);
    }

    /**
     * Ajoute un nombre illimité de fichiers de sous-titres au choix.
     * existingSubtitleCount : nombre de pistes de sous-titres déjà présentes dans la vidéo source
     * (pour numéroter correctement les titres de piste).
     */
    public static List<String> addSubtitles(Path video, List<SubtitleInput> subtitles, Path output,
                                            int existingSubtitleCount, boolean burn, boolean mp4Output) {
        if (subtitles == null || subtitles.isEmpty()) {
            throw new IllegalArgumentException("Aucun sous-titre à ajouter.");
        }
        List<String> a = new ArrayList<>();
        if (burn) {
            Path subtitlesFile = subtitles.get(0).file();
            a.add("-i");
            a.add(video.toString());
            a.add("-vf");
            a.add("subtitles=" + escapeFilterPath(subtitlesFile));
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
        for (SubtitleInput sub : subtitles) {
            a.add("-i");
            a.add(sub.file().toString());
        }
        a.add("-map");
        a.add("0:v?");
        a.add("-map");
        a.add("0:a?");
        a.add("-map");
        a.add("0:s?");
        for (int i = 0; i < subtitles.size(); i++) {
            a.add("-map");
            a.add((i + 1) + ":s:0");
        }
        a.add("-c:v");
        a.add("copy");
        a.add("-c:a");
        a.add("copy");
        a.add("-c:s");
        a.add(mp4Output ? "mov_text" : "srt");
        int base = Math.max(0, existingSubtitleCount);
        for (int i = 0; i < subtitles.size(); i++) {
            SubtitleInput sub = subtitles.get(i);
            int subtitleIndex = base + i;
            if (sub.language() != null && !sub.language().isBlank()) {
                a.add("-metadata:s:s:" + subtitleIndex);
                a.add("language=" + sub.language().trim());
            }
            if (sub.title() != null && !sub.title().isBlank()) {
                a.add("-metadata:s:s:" + subtitleIndex);
                a.add("title=" + sub.title().trim());
            }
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

    /** Retire une seule piste de sous-titres (index parmi les pistes de sous-titres), sans reencodage. */
    public static List<String> removeSubtitleTrack(Path video, int subtitleStreamIndex, Path output) {
        return List.of(
                "-i", video.toString(),
                "-map", "0",
                "-map", "-0:s:" + Math.max(0, subtitleStreamIndex),
                "-c", "copy",
                output.toString());
    }

    /** Convertit une heure ("1:30", "01:02:03", "45.5") en secondes. Renvoie -1 si invalide. */
    public static double parseTimeSeconds(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        String[] parts = text.trim().replace(',', '.').split(":");
        if (parts.length == 1) {
            String s = parts[0];
            if (!s.matches("\\d+(\\.\\d+)?")) {
                return -1;
            }
            return Double.parseDouble(s);
        }
        if (parts.length == 2) {
            if (!parts[0].matches("\\d+") || !parts[1].matches("\\d+(\\.\\d+)?")) {
                return -1;
            }
            double sec = Double.parseDouble(parts[1]);
            if (sec >= 60) {
                return -1;
            }
            return Integer.parseInt(parts[0]) * 60 + sec;
        }
        if (parts.length == 3) {
            if (!parts[0].matches("\\d+") || !parts[1].matches("\\d{1,2}") || !parts[2].matches("\\d+(\\.\\d+)?")) {
                return -1;
            }
            double sec = Double.parseDouble(parts[2]);
            int min = Integer.parseInt(parts[1]);
            if (sec >= 60 || min >= 60) {
                return -1;
            }
            return Integer.parseInt(parts[0]) * 3600 + min * 60 + sec;
        }
        return -1;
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
            case "mp3", "wav", "flac", "m4a", "aac", "opus", "wma", "aiff" -> true;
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
