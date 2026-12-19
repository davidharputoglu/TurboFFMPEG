package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineFeaturesTest {

    private static final Path IN = Path.of("/media/source.mp4");
    private static final Path OUT = Path.of("/media/sortie.mp4");

    private static CommandBuilder.ConvertSpec spec(String container, String vcodec, int crf,
                                                   Double targetMb, Double duration, String hw,
                                                   CommandBuilder.FilterSpec filters) {
        return new CommandBuilder.ConvertSpec(IN, OUT, container, vcodec, "aac", crf,
                "auto", "auto", "192k", false, targetMb, duration, hw, filters);
    }

    @Test
    void targetSizeComputesVideoBitrateAndArgs() {
        int kbps = CommandBuilder.targetVideoBitrateKbps(100, 100, 192);
        assertTrue(kbps > 7900 && kbps < 8100, "débit: " + kbps);

        List<String> args = CommandBuilder.convert(spec("mp4", "copy", 23, 100.0, 100.0, null,
                CommandBuilder.FilterSpec.NONE));
        assertEquals("libx264", args.get(args.indexOf("-c:v") + 1));
        assertEquals("-b:v", args.get(args.indexOf("-b:v")));
        assertTrue(args.get(args.indexOf("-b:v") + 1).endsWith("k"));
        assertFalse(args.contains("-crf"));

        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(
                spec("mp4", "libx264", 23, 100.0, null, null, CommandBuilder.FilterSpec.NONE)));
        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(
                spec("mp3", "copy", 23, 100.0, 100.0, null, CommandBuilder.FilterSpec.NONE)));
    }

    @Test
    void hardwareEncoderArgs() {
        List<String> nvenc = CommandBuilder.convert(spec("mp4", "libx264", 24, null, null,
                "h264_nvenc", CommandBuilder.FilterSpec.NONE));
        assertEquals("h264_nvenc", nvenc.get(nvenc.indexOf("-c:v") + 1));
        assertEquals("24", nvenc.get(nvenc.indexOf("-cq:v") + 1));
        assertEquals("0", nvenc.get(nvenc.indexOf("-b:v") + 1));

        List<String> hevc = CommandBuilder.convert(spec("mp4", "libx265", 24, null, null,
                "h264_nvenc", CommandBuilder.FilterSpec.NONE));
        assertEquals("hevc_nvenc", hevc.get(hevc.indexOf("-c:v") + 1));

        List<String> qsv = CommandBuilder.convert(spec("mp4", "libx264", 24, null, null,
                "h264_qsv", CommandBuilder.FilterSpec.NONE));
        assertEquals("24", qsv.get(qsv.indexOf("-global_quality") + 1));

        List<String> vt = CommandBuilder.convert(spec("mp4", "libx264", 51, null, null,
                "h264_videotoolbox", CommandBuilder.FilterSpec.NONE));
        assertEquals("1", vt.get(vt.indexOf("-q:v") + 1));
    }

    @Test
    void filtersBuildSingleChainAndValidateCrop() {
        CommandBuilder.FilterSpec filters = new CommandBuilder.FilterSpec(90, "1280:720:10:20", true, true, true);
        List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "640x360", "auto", "192k", false,
                null, null, null, filters));
        long vfCount = args.stream().filter("-vf"::equals).count();
        assertEquals(1, vfCount);
        String vf = args.get(args.indexOf("-vf") + 1);
        assertEquals("transpose=1,crop=1280:720:10:20,unsharp=5:5:0.8:3:3:0.4,hqdn3d=4:3:6:4.5,deshake,"
                + "scale=640:360:force_original_aspect_ratio=decrease:force_divisible_by=2", vf);

        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "libx264", "aac", 23, "auto", "auto", "192k", false,
                null, null, null, new CommandBuilder.FilterSpec(0, "abc", false, false, false))));

        assertThrows(IllegalArgumentException.class, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                IN, OUT, "mp4", "copy", "aac", 23, "auto", "auto", "192k", false,
                null, null, null, new CommandBuilder.FilterSpec(0, "", true, false, false))));
    }

    @Test
    void mediaInfoParseReadsSizeAndBitrate() throws Exception {
        String json = "{\"format\":{\"format_name\":\"mov,mp4\",\"duration\":\"12.5\",\"size\":\"102400\","
                + "\"bit_rate\":\"65536\"},\"streams\":[{\"index\":0,\"codec_type\":\"video\","
                + "\"codec_name\":\"h264\",\"width\":1280,\"height\":720,\"r_frame_rate\":\"25/1\"}]}";
        MediaInfo info = ProbeService.parse(json);
        assertEquals(102400, info.sizeBytes());
        assertEquals(65536, info.bitrate());
        assertEquals(12.5, info.durationSeconds(), 0.01);
        assertTrue(info.firstVideo().isPresent());
        assertEquals(1280, info.firstVideo().orElseThrow().width());
    }
}
