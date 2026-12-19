package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Essais réels avec ffmpeg. Actifs seulement si -Dtest.ffmpeg pointe vers un exécutable ffmpeg.
 */
class FfmpegIntegrationTest {

    @TempDir
    Path tmp;

    private FfmpegLocator.Binaries binaries() {
        String configured = System.getProperty("test.ffmpeg", "");
        Assumptions.assumeFalse(configured.isBlank(), "ffmpeg de test non configuré");
        FfmpegLocator.Binaries b = FfmpegLocator.locate(configured);
        assertNotNull(b);
        return b;
    }

    private FfmpegTask.Result exec(FfmpegLocator.Binaries b, List<String> args, double duration) throws Exception {
        AtomicReference<Double> lastFraction = new AtomicReference<>(-2.0);
        FfmpegTask task = new FfmpegTask(b.ffmpeg(), args, duration, new ProgressListener() {
            @Override
            public void onProgress(double fraction, long outMicros) {
                if (fraction >= 0) {
                    lastFraction.set(fraction);
                }
            }

            @Override
            public void onLog(String line) {
            }
        });
        FfmpegTask.Result r = task.run();
        if (r.success() && duration > 0) {
            assertTrue(lastFraction.get() >= 0.99, "la progression doit atteindre la fin : " + lastFraction.get());
        }
        return r;
    }

    @Test
    void fullWorkflowOnGeneratedVideo() throws Exception {
        FfmpegLocator.Binaries b = binaries();

        // 1. Génère une vidéo de test (2 s, 640x360, audio stéréo).
        Path source = tmp.resolve("source.mp4");
        FfmpegTask.Result gen = exec(b, List.of(
                "-f", "lavfi", "-i", "testsrc=size=640x360:rate=25:duration=2",
                "-f", "lavfi", "-i", "sine=frequency=440:duration=2",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", "-c:a", "aac", "-shortest",
                source.toString()), 2);
        assertTrue(gen.success(), gen.errorSummary());
        assertTrue(Files.size(source) > 0);

        // 2. Analyse ffprobe.
        MediaInfo info = ProbeService.probe(b.ffprobe(), source);
        assertTrue(info.durationSeconds() > 1.5 && info.durationSeconds() < 2.6, "durée: " + info.durationSeconds());
        assertTrue(info.firstVideo().isPresent());
        assertTrue(!info.audios().isEmpty());

        // 3. Convertit en mkv 320x180 avec libx264/aac.
        Path converted = tmp.resolve("converted.mkv");
        FfmpegTask.Result conv = exec(b, CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                source, converted, "mkv", "libx264", "aac", 28, "320x180", "15", "128k", false)), 2);
        assertTrue(conv.success(), conv.errorSummary());
        MediaInfo convertedInfo = ProbeService.probe(b.ffprobe(), converted);
        assertEqualsInt(320, convertedInfo.firstVideo().orElseThrow().width());

        // 4. Coupe 0,8 s.
        Path trimmed = tmp.resolve("trim.mp4");
        FfmpegTask.Result trim = exec(b, CommandBuilder.trim(new CommandBuilder.TrimSpec(
                source, trimmed, "0", "0.8", false)), 0.8);
        assertTrue(trim.success(), trim.errorSummary());
        MediaInfo trimmedInfo = ProbeService.probe(b.ffprobe(), trimmed);
        assertTrue(trimmedInfo.durationSeconds() < 1.4 && trimmedInfo.durationSeconds() > 0.4,
                "durée coupée: " + trimmedInfo.durationSeconds());

        // 5. Extrait l'audio en wav.
        Path wav = tmp.resolve("audio.wav");
        FfmpegTask.Result ex = exec(b, CommandBuilder.extractAudio(source, wav, "wav"), 2);
        assertTrue(ex.success(), ex.errorSummary());
        assertTrue(Files.size(wav) > 1000);

        // 6. Normalise le son.
        Path normalized = tmp.resolve("normalized.mp4");
        FfmpegTask.Result norm = exec(b, CommandBuilder.normalizeAudio(trimmed, normalized, -16), 0.8);
        assertTrue(norm.success(), norm.errorSummary());

        // 7. Remplace l'audio.
        Path replaced = tmp.resolve("replaced.mp4");
        FfmpegTask.Result rep = exec(b, CommandBuilder.replaceAudio(trimmed, wav, replaced), 0.8);
        assertTrue(rep.success(), rep.errorSummary());

        // 8. Sous-titres : crée un .srt, ajoute en piste,.brûle, extrait, retire.
        Path srt = tmp.resolve("subs.srt");
        Files.writeString(srt, "1\n00:00:00,000 --> 00:00:01,500\nBonjour TurboFFMPEG\n");
        Path embedded = tmp.resolve("embedded.mkv");
        FfmpegTask.Result add = exec(b, CommandBuilder.addSubtitles(
                source, srt, embedded, "fra", "Français", false, false), 2);
        assertTrue(add.success(), add.errorSummary());
        MediaInfo embeddedInfo = ProbeService.probe(b.ffprobe(), embedded);
        assertTrue(embeddedInfo.subtitles().size() == 1, "piste sous-titre attendue");
        assertTrue("fra".equals(embeddedInfo.subtitles().get(0).language()));

        Path extracted = tmp.resolve("extracted.srt");
        FfmpegTask.Result extract = exec(b, CommandBuilder.extractSubtitles(embedded, 0, extracted), 2);
        assertTrue(extract.success(), extract.errorSummary());
        assertTrue(Files.readString(extracted).contains("Bonjour TurboFFMPEG"));

        Path burned = tmp.resolve("burned.mp4");
        FfmpegTask.Result burn = exec(b, CommandBuilder.addSubtitles(
                source, srt, burned, "fra", "", true, true), 2);
        assertTrue(burn.success(), burn.errorSummary());
        assertTrue(Files.size(burned) > 0);

        Path removed = tmp.resolve("removed.mkv");
        FfmpegTask.Result remove = exec(b, CommandBuilder.removeSubtitles(embedded, removed), 2);
        assertTrue(remove.success(), remove.errorSummary());
        assertTrue(ProbeService.probe(b.ffprobe(), removed).subtitles().isEmpty());

        // 9. Annulation : une tâche longue s'arrête et renvoie cancelled.
        Path longOut = tmp.resolve("long.mp4");
        FfmpegTask longTask = new FfmpegTask(b.ffmpeg(), List.of(
                "-f", "lavfi", "-i", "testsrc=size=1280x720:rate=30:duration=60",
                "-c:v", "libx264", "-preset", "veryslow", longOut.toString()), 60, new ProgressListener() {
            @Override
            public void onProgress(double fraction, long outMicros) {
            }

            @Override
            public void onLog(String line) {
            }
        });
        Thread canceller = new Thread(() -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {
            }
            longTask.cancel();
        });
        canceller.start();
        FfmpegTask.Result cancelled = longTask.run();
        canceller.join();
        assertTrue(cancelled.cancelled(), "la tâche doit être marquée annulée");
        assertTrue(!cancelled.success());
    }

    @Test
    void newFeaturesWithRealFfmpeg() throws Exception {
        FfmpegLocator.Binaries b = binaries();
        Path source = tmp.resolve("feature-source.mp4");
        FfmpegTask.Result gen = exec(b, List.of(
                "-f", "lavfi", "-i", "testsrc=size=640x360:rate=25:duration=4",
                "-f", "lavfi", "-i", "sine=frequency=440:duration=4",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", "-c:a", "aac", "-shortest",
                source.toString()), 4);
        assertTrue(gen.success(), gen.errorSummary());
        MediaInfo info = ProbeService.probe(b.ffprobe(), source);
        assertTrue(info.sizeBytes() > 0 && info.bitrate() > 0);

        // Compression par taille cible (environ 0,4 Mo).
        Path sized = tmp.resolve("sized.mp4");
        FfmpegTask.Result sizedResult = exec(b, CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                source, sized, "mp4", "libx264", "aac", 23, "auto", "auto", "96k", false,
                0.4, info.durationSeconds(), null, CommandBuilder.FilterSpec.NONE)), 4);
        assertTrue(sizedResult.success(), sizedResult.errorSummary());
        assertTrue(Files.size(sized) > 100_000 && Files.size(sized) < 700_000,
                "taille cible non respectée : " + Files.size(sized));

        // Filtres : rotation, rognage, netteté et réduction du bruit.
        Path filtered = tmp.resolve("filtered.mp4");
        FfmpegTask.Result filterResult = exec(b, CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                source, filtered, "mp4", "libx264", "aac", 30, "320x180", "15", "96k", false,
                null, null, null, new CommandBuilder.FilterSpec(90, "300:200:0:0", true, true, false))), 4);
        assertTrue(filterResult.success(), filterResult.errorSummary());
        MediaInfo filteredInfo = ProbeService.probe(b.ffprobe(), filtered);
        assertTrue(filteredInfo.firstVideo().orElseThrow().width() <= 320
                && filteredInfo.firstVideo().orElseThrow().height() == 180, "dimensions filtrées");

        // Miniature.
        Path thumb = tmp.resolve("thumb.png");
        Path got = ProbeService.thumbnail(b.ffmpeg(), source, thumb, 160);
        assertTrue(got != null && Files.size(got) > 500, "miniature absente");

        // Pause, reprise puis annulation.
        Path pausedOut = tmp.resolve("paused.mp4");
        FfmpegTask task = new FfmpegTask(b.ffmpeg(), List.of(
                "-f", "lavfi", "-i", "testsrc=size=640x360:rate=25:duration=20",
                "-c:v", "libx264", "-preset", "medium", pausedOut.toString()), 20,
                new ProgressListener() {
                    @Override
                    public void onProgress(double fraction, long outMicros) {
                    }

                    @Override
                    public void onLog(String line) {
                    }
                });
        Thread controller = new Thread(() -> {
            try {
                Thread.sleep(800);
                task.pause();
                Thread.sleep(1200);
                task.resume();
                Thread.sleep(500);
                task.cancel();
            } catch (InterruptedException ignored) {
            }
        });
        controller.start();
        long start = System.currentTimeMillis();
        FfmpegTask.Result pauseResult = task.run();
        controller.join();
        long elapsed = System.currentTimeMillis() - start;
        assertTrue(pauseResult.cancelled(), "tâche annulée attendue");
        assertTrue(elapsed >= 2300, "pause comprise dans la durée : " + elapsed);
    }

    @Test
    void newContainersWithRealFfmpeg() throws Exception {
        FfmpegLocator.Binaries b = binaries();
        Path source = tmp.resolve("formats-source.mp4");
        FfmpegTask.Result gen = exec(b, List.of(
                "-f", "lavfi", "-i", "testsrc=size=320x180:rate=25:duration=1",
                "-f", "lavfi", "-i", "sine=frequency=440:duration=1",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", "-c:a", "aac", "-shortest",
                source.toString()), 0);
        assertTrue(gen.success(), gen.errorSummary());

        // Ogg Theora + Vorbis.
        checkFormat(b, source, tmp.resolve("out.ogg"), "ogg", "libtheora", "libvorbis", true);
        // Nouveaux conteneurs vidéo.
        checkFormat(b, source, tmp.resolve("out.m4v"), "m4v", "libx264", "aac", true);
        // Le ffprobe statique de test plante sur le MPEG-TS : on vérifie seulement la conversion.
        checkFormat(b, source, tmp.resolve("out.ts"), "ts", "libx264", "aac", true, false);
        checkFormat(b, source, tmp.resolve("out.flv"), "flv", "libx264", "aac", true);
        checkFormat(b, source, tmp.resolve("out.3gp"), "3gp", "libx264", "aac", true);
        checkFormat(b, source, tmp.resolve("out.wmv"), "wmv", "wmv2", "wmav2", true);
        checkFormat(b, source, tmp.resolve("out.mpg"), "mpg", "mpeg2video", "mp2", true);
        // Nouveaux conteneurs audio.
        checkFormat(b, source, tmp.resolve("out.wma"), "wma", "copy", "wmav2", false);
        checkFormat(b, source, tmp.resolve("out.aiff"), "aiff", "copy", "pcm_s16be", false);
        checkFormat(b, source, tmp.resolve("out.opus"), "opus", "copy", "libopus", false);
    }

    private void checkFormat(FfmpegLocator.Binaries b, Path source, Path out, String container,
                             String vcodec, String acodec, boolean expectVideo) throws Exception {
        checkFormat(b, source, out, container, vcodec, acodec, expectVideo, true);
    }

    private void checkFormat(FfmpegLocator.Binaries b, Path source, Path out, String container,
                             String vcodec, String acodec, boolean expectVideo, boolean probe) throws Exception {
        FfmpegTask.Result r = exec(b, CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                source, out, container, vcodec, acodec, 28, "auto", "auto", "128k", false)), 0);
        assertTrue(r.success(), container + " : " + r.errorSummary());
        assertTrue(Files.size(out) > 100, container + " : fichier vide");
        if (!probe) {
            return;
        }
        MediaInfo info = ProbeService.probe(b.ffprobe(), out);
        assertTrue(info.audios().size() == 1, container + " : piste audio attendue");
        assertTrue(expectVideo == info.firstVideo().isPresent(), container + " : vidéo");
    }

    private static void assertEqualsInt(int expected, int actual) {
        assertTrue(expected == actual, "attendu " + expected + " mais reçu " + actual);
    }

    @Test
    void progressReachesEndForConvert() throws Exception {
        FfmpegLocator.Binaries b = binaries();
        Path source = tmp.resolve("src.mp4");
        exec(b, List.of("-f", "lavfi", "-i", "testsrc=size=320x240:rate=10:duration=1",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", source.toString()), 1);
        Path out = tmp.resolve("out.mkv");
        List<Double> seen = new ArrayList<>();
        FfmpegTask task = new FfmpegTask(b.ffmpeg(), CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                source, out, "mkv", "libx264", "aac", 30, "auto", "auto", "128k", false)), 1,
                new ProgressListener() {
                    @Override
                    public void onProgress(double fraction, long outMicros) {
                        if (fraction >= 0) {
                            seen.add(fraction);
                        }
                    }

                    @Override
                    public void onLog(String line) {
                    }
                });
        FfmpegTask.Result r = task.run();
        assertTrue(r.success(), r.errorSummary());
        assertTrue(seen.stream().anyMatch(f -> f >= 0.99), "progressions vues: " + seen);
    }
}
