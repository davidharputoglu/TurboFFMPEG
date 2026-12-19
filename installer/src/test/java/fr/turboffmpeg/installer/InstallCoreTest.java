package fr.turboffmpeg.installer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstallCoreTest {

    @TempDir
    Path tmp;

    private Path fakePayload() throws IOException {
        Path jar = tmp.resolve("turboffmpeg-app.jar");
        Files.writeString(jar, "fake-application-archive");
        return jar;
    }

    private Path fakeFfmpeg() throws IOException {
        Path dir = tmp.resolve("bundled-ffmpeg");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("ffmpeg"), "#!/bin/sh\n");
        Files.writeString(dir.resolve("ffprobe"), "#!/bin/sh\n");
        return dir;
    }

    @Test
    void customInstallWritesFilesAndSettings() throws Exception {
        Path home = tmp.resolve("home");
        Path target = tmp.resolve("install/TurboFFMPEG");
        List<String> steps = new ArrayList<>();
        InstallOptions options = new InstallOptions(InstallOptions.Mode.CUSTOM, "en", target, true,
                !InstallCore.isMac(), true, false);
        InstallCore.Result result = InstallCore.install(options, fakePayload(), fakeFfmpeg(), home,
                (msg, pct) -> steps.add(pct + ":" + msg));

        assertTrue(result.ffmpegInstalled());
        assertTrue(Files.isRegularFile(target.resolve("app/turboffmpeg.jar")));
        assertTrue(Files.isRegularFile(target.resolve("app/turboffmpeg.png")));
        assertTrue(Files.isRegularFile(target.resolve("app/turboffmpeg.ico")));
        assertFalse(Files.exists(target.resolve("app/portable.txt")));
        assertTrue(Files.isExecutable(target.resolve("app/ffmpeg/ffmpeg")));
        assertTrue(Files.isExecutable(target.resolve("app/ffmpeg/ffprobe")));

        Properties dist = new Properties();
        try (Reader r = Files.newBufferedReader(target.resolve("app/distribution.properties"), StandardCharsets.UTF_8)) {
            dist.load(r);
        }
        assertEquals("en", dist.getProperty("language"));
        assertEquals("custom", dist.getProperty("mode"));
        assertEquals("0.1.11", dist.getProperty("version"));

        assertTrue(steps.size() >= 5);
        assertEquals("100", steps.get(steps.size() - 1).split(":")[0]);

        if (InstallCore.isWindows()) {
            assertTrue(Files.isRegularFile(target.resolve("TurboFFMPEG.bat")));
        } else {
            Path launcher = target.resolve("TurboFFMPEG.sh");
            assertTrue(Files.isExecutable(launcher));
            String script = Files.readString(launcher);
            assertTrue(script.contains("app/turboffmpeg.jar"));
            assertTrue(Files.isRegularFile(home.resolve("Desktop/TurboFFMPEG.desktop")));
            assertTrue(Files.readString(home.resolve("Desktop/TurboFFMPEG.desktop"))
                    .contains("Icon=" + target.resolve("app/turboffmpeg.png")));
            if (!InstallCore.isMac()) {
                assertTrue(Files.isRegularFile(home.resolve(".local/share/applications/turboffmpeg.desktop")));
            }
        }
    }

    @Test
    void portableInstallMarksFolderAndCreatesBothLaunchers() throws Exception {
        Path target = tmp.resolve("usb/TurboFFMPEG");
        InstallOptions options = new InstallOptions(InstallOptions.Mode.PORTABLE, "fr", target, false, false, false, false);
        InstallCore.Result result = InstallCore.install(options, fakePayload(), null, tmp.resolve("home"), null);

        assertTrue(result.ffmpegInstalled() == false);
        assertTrue(Files.isRegularFile(target.resolve("app/portable.txt")));
        assertTrue(Files.isRegularFile(target.resolve("TurboFFMPEG.sh")));
        assertTrue(Files.isRegularFile(target.resolve("TurboFFMPEG.bat")));
        assertTrue(Files.isRegularFile(target.resolve("app/turboffmpeg.jar")));
        Properties dist = new Properties();
        try (Reader r = Files.newBufferedReader(target.resolve("app/distribution.properties"), StandardCharsets.UTF_8)) {
            dist.load(r);
        }
        assertEquals("portable", dist.getProperty("mode"));
        assertEquals("fr", dist.getProperty("language"));
        assertFalse(Files.exists(tmp.resolve("home/Desktop")));
    }

    @Test
    void refusesNonEmptyTargetAndMissingPayload() throws Exception {
        Path target = tmp.resolve("nonempty");
        Files.createDirectories(target);
        Files.writeString(target.resolve("existing.txt"), "x");
        InstallOptions options = new InstallOptions(InstallOptions.Mode.CUSTOM, "fr", target, false, false, false, false);
        assertThrows(IOException.class, () -> InstallCore.install(options, fakePayload(), null, tmp, null));

        Path emptyTarget = tmp.resolve("empty-target");
        assertThrows(IOException.class, () -> InstallCore.install(options, tmp.resolve("missing.jar"), null,
                tmp, null));
    }

    @Test
    void installerResourcesContainLegalFilesAndMessages() throws Exception {
        assertTrue(InstallCoreTest.class.getResource("/payload/LICENSE") != null);
        assertTrue(InstallCoreTest.class.getResource("/payload/NOTICE") != null);
        assertTrue(InstallCoreTest.class.getResource("/payload/turboffmpeg.png") != null);
        assertTrue(InstallCoreTest.class.getResource("/payload/turboffmpeg.ico") != null);
        assertTrue(InstallCoreTest.class.getResource("/installer/messages_fr.properties") != null);
        assertTrue(InstallCoreTest.class.getResource("/installer/messages_en.properties") != null);
    }
}
