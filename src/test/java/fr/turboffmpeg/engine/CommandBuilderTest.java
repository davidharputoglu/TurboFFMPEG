package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandBuilderTest {

    private static final Path IN = Path.of("/media/source film.mp4");
    private static final Path OUT = Path.of("/media/sortie.mp4");

    @Test
    void convertVideoH264KeepsEachArgSeparate() {
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "1280x720", "30", "192k", false));
        assertEquals("-i", args.get(0));
        assertEquals(IN.toString(), args.get(1));
        assertTrue(args.contains("-c:v"));
        assertEquals("libx264", args.get(args.indexOf("-c:v") + 1));
        assertEquals("scale=1280:720:force_original_aspect_ratio=decrease:force_divisible_by=2",
                args.get(args.indexOf("-vf") + 1));
        assertEquals("30", args.get(args.indexOf("-r") + 1));
        assertEquals(OUT.toString(), args.get(args.size() - 1));
    }

    @Test
    void convertKeepsAllTracksExceptRemovedOnes() {
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mkv", "libx264", "copy", 23, "auto", "auto", "192k", true,
                null, null, null, CommandBuilder.FilterSpec.NONE, List.of(1), List.of(0)));
        int i = args.indexOf("-map");
        assertTrue(i >= 0);
        assertEquals(List.of("-map", "0:v?", "-map", "0:a?", "-map", "-0:a:1",
                "-map", "0:s?", "-map", "-0:s:0"), args.subList(i, i + 10));
    }

    @Test
    void convertAudioOnlyMapsAllAudioTracksExceptRemovedOne() {
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, Path.of("/media/sortie.m4a"), "m4a", "copy", "aac", 23, "auto", "auto", "192k", false,
                null, null, null, CommandBuilder.FilterSpec.NONE, List.of(0), List.of()));
        int i = args.indexOf("-map");
        assertEquals(List.of("-map", "0:a?", "-map", "-0:a:0"), args.subList(i, args.size() - 1));
    }

    @Test
    void resolutionLabelsUseShortNames() {
        assertEquals("auto", CommandBuilder.resolutionLabel("auto", "auto"));
        assertEquals("1080p (Full HD) — 1920×1080", CommandBuilder.resolutionLabel("1920x1080", "auto"));
        assertEquals("720p (HD) — 1280×720", CommandBuilder.resolutionLabel("1280x720", "auto"));
        assertEquals("480p (SD) — 854×480", CommandBuilder.resolutionLabel("854x480", "auto"));
        assertEquals("360p — 640×360", CommandBuilder.resolutionLabel("640x360", "auto"));
        assertEquals("240p — 426×240", CommandBuilder.resolutionLabel("426x240", "auto"));
        assertEquals("144p — 256×144", CommandBuilder.resolutionLabel("256x144", "auto"));
        assertEquals("2160p (4K UHD) — 3840×2160", CommandBuilder.resolutionLabel("3840x2160", "auto"));
        assertEquals("Originale", CommandBuilder.resolutionLabel(null, "Originale"));
    }

    @Test
    void convertUpscaleDoublesTheVideoSize() {
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "upscale", "auto", "192k", false));
        assertEquals("scale=iw*2:ih*2:flags=lanczos", args.get(args.indexOf("-vf") + 1));
    }

    @Test
    void convertUpscaleUsesTheTypedFactor() {
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "upscale:3", "auto", "192k", false));
        assertEquals("scale=iw*3:ih*3:flags=lanczos", args.get(args.indexOf("-vf") + 1));
        List<String> args5 = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "upscale:5", "auto", "192k", false));
        assertEquals("scale=iw*5:ih*5:flags=lanczos", args5.get(args5.indexOf("-vf") + 1));
        List<String> argsDecimal = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "upscale:1,5", "auto", "192k", false));
        assertEquals("scale=iw*1.5:ih*1.5:flags=lanczos",
                argsDecimal.get(argsDecimal.indexOf("-vf") + 1));
    }

    @Test
    void convertCustomResolutionUsesExactSize() {
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "custom:300x540", "auto", "192k", false));
        assertEquals("scale=300:540:flags=lanczos", args.get(args.indexOf("-vf") + 1));
    }

    @Test
    void convertCustomResolutionRejectsInvalidSize() {
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "custom:abc", "auto", "192k", false)));
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "custom:", "auto", "192k", false)));
    }

    @Test
    void convertUpscaleRejectsInvalidFactor() {
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "upscale:0", "auto", "192k", false)));
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "upscale:abc", "auto", "192k", false)));
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "upscale:-2", "auto", "192k", false)));
    }

    @Test
    void convertAudioOnlyDisablesVideoAndRequiresAudioCodec() {
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, Path.of("/media/sortie.mp3"), "mp3", "copy", "libmp3lame", 23, "auto", "auto", "192k", false));
        assertTrue(args.contains("-vn"));
        assertFalse(args.contains("-c:v"));
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, Path.of("/media/sortie.mp3"), "mp3", "copy", "copy", 23, "auto", "auto", "192k", false)));
    }

    @Test
    void convertRejectsIncompatibleContainer() {
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libvpx-vp9", "aac", 23, "auto", "auto", "192k", false)));
    }

    @Test
    void trimRejectsBadTime() {
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.trim(
                new CommandBuilder.TrimSpec(IN, OUT, "abc", "10", true)));
        List<String> args = CommandBuilder.trim(
                new CommandBuilder.TrimSpec(IN, OUT, "1:30", "30", false));
        assertEquals("-ss", args.get(0));
        assertEquals("1:30", args.get(1));
        assertEquals("-t", args.get(args.indexOf("-t")));
        assertEquals("30", args.get(args.indexOf("-t") + 1));
        assertTrue(args.contains("libx264"));
    }

    @Test
    void trimCopyUsesStreamCopy() {
        List<String> args = CommandBuilder.trim(
                new CommandBuilder.TrimSpec(IN, OUT, "0", "5", true));
        assertEquals("copy", args.get(args.indexOf("-c") + 1));
    }

    @Test
    void audioCommands() {
        List<String> extract = CommandBuilder.extractAudio(IN, Path.of("/media/a.mp3"), "mp3");
        assertTrue(extract.contains("-vn"));
        assertEquals("libmp3lame", extract.get(extract.indexOf("-c:a") + 1));

        List<String> norm = CommandBuilder.normalizeAudio(IN, OUT, -16);
        assertEquals("loudnorm=I=-16.0:TP=-1.5:LRA=11", norm.get(norm.indexOf("-af") + 1));

        List<String> replace = CommandBuilder.replaceAudio(IN, Path.of("/media/musique.wav"), OUT);
        assertEquals("0:v:0", replace.get(replace.indexOf("-map") + 1));
        assertTrue(replace.contains("-shortest"));
    }

    @Test
    void subtitleCommands() {
        Path subs = Path.of("/media/mes sous-titres.srt");
        List<String> embed = CommandBuilder.addSubtitles(IN, subs, OUT, "fra", "Français", false, true);
        assertEquals("mov_text", embed.get(embed.indexOf("-c:s") + 1));
        assertTrue(embed.contains("language=fra"));
        assertTrue(embed.contains("1:s:0"));

        List<String> burn = CommandBuilder.addSubtitles(IN, subs, OUT, "fra", "", true, true);
        String filter = burn.get(burn.indexOf("-vf") + 1);
        assertTrue(filter.startsWith("subtitles="));
        assertTrue(filter.contains("mes sous-titres.srt"));

        List<String> extract = CommandBuilder.extractSubtitles(IN, 1, Path.of("/media/out.srt"));
        assertEquals("0:s:1", extract.get(extract.indexOf("-map") + 1));

        List<String> remove = CommandBuilder.removeSubtitles(IN, OUT);
        assertTrue(remove.contains("-sn"));

        // Plusieurs fichiers de sous-titres ajoutes en une fois.
        List<String> multi = CommandBuilder.addSubtitles(IN, List.of(
                new CommandBuilder.SubtitleInput(subs, "fra", "Francais"),
                new CommandBuilder.SubtitleInput(Path.of("/media/english.srt"), "eng", "English")),
                OUT, 1, false, false);
        assertTrue(multi.contains("1:s:0"));
        assertTrue(multi.contains("2:s:0"));
        assertEquals("srt", multi.get(multi.indexOf("-c:s") + 1));
        assertTrue(multi.contains("language=fra"));
        assertTrue(multi.contains("language=eng"));
        assertTrue(multi.contains("title=Francais"));
        assertTrue(multi.contains("title=English"));
        // Index des metadonnees decale par la piste de sous-titres deja presente.
        assertTrue(multi.contains("-metadata:s:s:1"));
        assertTrue(multi.contains("-metadata:s:s:2"));
    }

    @Test
    void locateFindsFfmpegFromConfiguredPath() {
        String configured = System.getProperty("test.ffmpeg", "");
        if (configured.isBlank()) {
            return;
        }
        FfmpegLocator.Binaries b = FfmpegLocator.locate(configured);
        assertTrue(b != null && java.nio.file.Files.isExecutable(b.ffmpeg()));
    }
}
