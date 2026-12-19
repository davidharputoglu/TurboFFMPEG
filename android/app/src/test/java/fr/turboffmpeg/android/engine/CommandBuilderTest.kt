package fr.turboffmpeg.android.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CommandBuilderTest {

    @Test
    fun convertCopiesStreamsByDefault() {
        val args = CommandBuilder.convert(
            CommandBuilder.ConvertSpec(
                File("/tmp/in.mp4"), File("/tmp/out.mp4"), "mp4", "copy", "copy", 23
            )
        )
        assertTrue(args.containsAll(listOf("-c:v", "copy", "-c:a", "copy")))
        assertTrue(args.contains("-map"))
        assertEquals("/tmp/out.mp4", args.last())
    }

    @Test
    fun convertUsesCrfAndScale() {
        val args = CommandBuilder.convert(
            CommandBuilder.ConvertSpec(
                File("/tmp/in.mp4"), File("/tmp/out.mp4"), "mp4", "libx264", "aac", 21,
                resolution = "1280x720", audioBitrate = "192k"
            )
        )
        val vf = args[args.indexOf("-vf") + 1]
        assertTrue(vf.contains("scale=1280:720"))
        assertTrue(args.containsAll(listOf("-c:v", "libx264", "-crf", "21", "-c:a", "aac", "-b:a", "192k")))
    }

    @Test
    fun convertUsesMediaCodecHardwareEncoder() {
        val args = CommandBuilder.convert(
            CommandBuilder.ConvertSpec(
                File("/tmp/in.mp4"), File("/tmp/out.mp4"), "mp4", "libx264", "aac", 23,
                hardwareEncoder = "h264_mediacodec"
            )
        )
        val i = args.indexOf("-c:v")
        assertEquals("h264_mediacodec", args[i + 1])
    }

    @Test
    fun trimUsesStartDurationAndCopy() {
        val args = CommandBuilder.trim(File("/tmp/in.mp4"), File("/tmp/out.mp4"), "00:00:05", "00:00:10", true)
        assertTrue(args.containsAll(listOf("-ss", "00:00:05", "-i", "/tmp/in.mp4", "-t", "00:00:10", "-c", "copy")))
    }

    @Test
    fun extractAudioMp3() {
        val args = CommandBuilder.extractAudio(File("/tmp/in.mp4"), File("/tmp/out.mp3"), "mp3")
        assertTrue(args.containsAll(listOf("-vn", "-c:a", "libmp3lame", "-b:a", "192k")))
    }

    @Test
    fun addAudioTrackMapsSecondInput() {
        val args = CommandBuilder.addAudioTrack(
            File("/tmp/v.mp4"), File("/tmp/s.mp4"), 0, "fra", "VOSTFR", 1, File("/tmp/out.mkv")
        )
        assertTrue(args.containsAll(listOf("-map", "1:a:0", "-metadata:s:a:1", "language=fra", "-metadata:s:a:1")))
        assertTrue(args.contains("title=VOSTFR"))
    }

    @Test
    fun addSubtitlesEmbedsAllFiles() {
        val subs = listOf(
            CommandBuilder.SubtitleInput(File("/tmp/a.srt"), "fra", "Français"),
            CommandBuilder.SubtitleInput(File("/tmp/b.srt"), "eng", "English")
        )
        val args = CommandBuilder.addSubtitles(File("/tmp/in.mkv"), subs, File("/tmp/out.mkv"), 0, false, false)
        assertTrue(args.containsAll(listOf("-c:s", "srt", "-metadata:s:s:1", "language=eng")))
        assertEquals(2, args.count { it == "1:s:0" || it == "2:s:0" })
    }

    @Test
    fun removeSubtitleAndExtract() {
        val rm = CommandBuilder.removeSubtitleTrack(File("/tmp/in.mkv"), 1, File("/tmp/out.mkv"))
        assertTrue(rm.contains("-0:s:1"))
        val ex = CommandBuilder.extractSubtitles(File("/tmp/in.mkv"), 0, File("/tmp/out.srt"))
        assertTrue(ex.containsAll(listOf("-map", "0:s:0", "-c:s", "srt")))
    }

    @Test
    fun parseTimeSecondsReadsFormats() {
        assertEquals(90.0, CommandBuilder.parseTimeSeconds("1:30")!!, 0.001)
        assertEquals(3723.0, CommandBuilder.parseTimeSeconds("01:02:03")!!, 0.001)
        assertEquals(45.5, CommandBuilder.parseTimeSeconds("45.5")!!, 0.001)
        assertEquals(-1.0, CommandBuilder.parseTimeSeconds("abc")!!, 0.001)
        assertEquals(-1.0, CommandBuilder.parseTimeSeconds("1:75")!!, 0.001)
    }

    @Test
    fun subtitleShiftMovesTimestamps() {
        val srt = "1\n00:00:01,000 --> 00:00:02,000\nBonjour\n"
        val shifted = SubtitleTiming.shift(srt, 1.5)
        assertTrue(shifted.contains("00:00:02,500 --> 00:00:03,500"))
        val early = SubtitleTiming.shift(srt, -5.0)
        assertTrue(early.contains("00:00:00,000 --> 00:00:00,000"))
    }

    @Test
    fun runesTransliterateTurk() {
        val expected = buildString {
            appendCodePoint(0x10C45)
            appendCodePoint(0x10C07)
            appendCodePoint(0x10C3C)
            appendCodePoint(0x10C1C)
        }
        assertEquals(expected, RuneScript.transliterate("TÜRK"))
        assertTrue(RuneScript.hasRunes(expected))
        assertEquals("", RuneScript.transliterate("123 !!!"))
    }

    @Test
    fun commandStringQuotesSpaces() {
        val cmd = CommandBuilder.toCommandString(listOf("-i", "/tmp/my file.mp4", "-c:v", "copy", "/tmp/out.mp4"))
        assertEquals("-i '/tmp/my file.mp4' -c:v copy /tmp/out.mp4", cmd)
    }
}
