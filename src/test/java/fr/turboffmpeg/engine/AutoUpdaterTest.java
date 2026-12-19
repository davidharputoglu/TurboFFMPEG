package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoUpdaterTest {

    @Test
    void normalizesVersionTags() {
        assertEquals("0.2.0", AutoUpdater.normalizeVersion("v0.2.0"));
        assertEquals("0.2.0", AutoUpdater.normalizeVersion("0.2.0"));
        assertEquals("", AutoUpdater.normalizeVersion("  "));
        assertEquals("", AutoUpdater.normalizeVersion(null));
    }

    @Test
    void mapsJavaArchitectureToPackageArchitecture() {
        assertEquals("x86_64", AutoUpdater.archToken("amd64"));
        assertEquals("x86_64", AutoUpdater.archToken("x86_64"));
        assertEquals("aarch64", AutoUpdater.archToken("aarch64"));
        assertEquals("aarch64", AutoUpdater.archToken("arm64"));
        assertNull(AutoUpdater.archToken("arm"));
        assertNull(AutoUpdater.archToken(null));
    }

    @Test
    void extractsChecksumFromSumsFile() {
        String sums = "aaa111  turboffmpeg_0.1.10_amd64.deb\n"
                + "bbb222  turboffmpeg-0.1.10-linux-x86_64.sh\n"
                + "ccc333 *TurboFFMPEG-0.1.10-linux-aarch64.AppImage\n";
        assertEquals("bbb222", AutoUpdater.checksumFor(sums, "turboffmpeg-0.1.10-linux-x86_64.sh"));
        assertEquals("ccc333", AutoUpdater.checksumFor(sums, "TurboFFMPEG-0.1.10-linux-aarch64.AppImage"));
        assertNull(AutoUpdater.checksumFor(sums, "absent.deb"));
        assertNull(AutoUpdater.checksumFor(null, "x"));
    }

    @Test
    void computesSha256(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("abc.txt");
        Files.writeString(file, "abc", StandardCharsets.UTF_8);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", AutoUpdater.sha256(file));
    }

    @Test
    void plansSelfExtractInstall(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("bin"));
        Files.createDirectories(root.resolve("lib/app"));
        Files.writeString(root.resolve("bin/TurboFFMPEG"), "#!/bin/sh\n");
        AutoUpdater.Plan plan = AutoUpdater.planFor("v0.2.0", root.resolve("lib/app"), false, null,
                "Linux", "amd64");
        assertEquals(AutoUpdater.Mode.SH_INSTALL, plan.mode());
        assertEquals("turboffmpeg-0.2.0-linux-x86_64.sh", plan.asset());
        assertEquals(root.toAbsolutePath().normalize(), plan.target());
    }

    @Test
    void plansPortableInstall(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("bin"));
        Files.createDirectories(root.resolve("lib/app"));
        Files.writeString(root.resolve("bin/TurboFFMPEG"), "#!/bin/sh\n");
        Files.writeString(root.resolve("lib/app/portable.txt"), "TurboFFMPEG portable mode\n");
        AutoUpdater.Plan plan = AutoUpdater.planFor("0.2.0", root.resolve("lib/app"), false, null,
                "Linux", "aarch64");
        assertEquals(AutoUpdater.Mode.SH_PORTABLE, plan.mode());
        assertEquals("turboffmpeg-0.2.0-linux-aarch64.sh", plan.asset());
    }

    @Test
    void plansAppImageReplacement(@TempDir Path dir) throws Exception {
        Path appImage = dir.resolve("TurboFFMPEG.AppImage");
        Files.writeString(appImage, "fake");
        AutoUpdater.Plan plan = AutoUpdater.planFor("0.2.0", null, false, appImage.toString(),
                "Linux", "arm64");
        assertEquals(AutoUpdater.Mode.APPIMAGE, plan.mode());
        assertEquals("TurboFFMPEG-0.2.0-linux-aarch64.AppImage", plan.asset());
        assertEquals(appImage, plan.target());
    }

    @Test
    void refusesUnsupportedPlatforms(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("bin"));
        Files.createDirectories(root.resolve("lib/app"));
        Files.writeString(root.resolve("bin/TurboFFMPEG"), "#!/bin/sh\n");
        assertNull(AutoUpdater.planFor("0.2.0", root.resolve("lib/app"), false, null, "Windows 11", "amd64"));
        assertNull(AutoUpdater.planFor("0.2.0", root.resolve("lib/app"), false, null, "Linux", "arm"));
        assertNull(AutoUpdater.planFor("0.2.0", root.resolve("app"), false, null, "Linux", "amd64"));
    }

    @Test
    void rejectsBadChecksumBeforeInstall(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("file.bin");
        Files.writeString(file, "abc");
        String sums = "0000  file.bin\n";
        String expected = AutoUpdater.checksumFor(sums, "file.bin");
        assertFalse(expected.equalsIgnoreCase(AutoUpdater.sha256(file)));
        assertTrue(AutoUpdater.checksumFor("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad  file.bin\n",
                "file.bin").equalsIgnoreCase(AutoUpdater.sha256(file)));
    }

    @Test
    void replacesAppImageAndKeepsItExecutable(@TempDir Path dir) throws Exception {
        Path downloaded = dir.resolve("download-new.AppImage");
        Path target = dir.resolve("TurboFFMPEG.AppImage");
        Files.writeString(downloaded, "nouvelle version");
        Files.writeString(target, "ancienne version");
        AutoUpdater.replaceAppImage(downloaded, target);
        assertEquals("nouvelle version", Files.readString(target));
        assertTrue(Files.isExecutable(target));
        assertFalse(Files.exists(dir.resolve("TurboFFMPEG.AppImage.update")));
    }
}
