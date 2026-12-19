package fr.turboffmpeg;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesktopIntegrationTest {

    @Test
    void desktopEntryPointsToTheAppImageAndTheLogo() {
        Path appImage = Path.of("Applications", "TurboFFMPEG.AppImage");
        Path icon = Path.of("icons", "turboffmpeg.png");
        String entry = DesktopIntegration.desktopEntry(appImage, icon);
        String absoluteAppImage = appImage.toAbsolutePath().toString();
        assertTrue(entry.contains("Exec=" + DesktopIntegration.quoteExec(absoluteAppImage) + " %U"));
        assertTrue(entry.contains("Icon=" + icon.toAbsolutePath()));
        assertTrue(entry.contains("Name=TurboFFMPEG"));
        assertTrue(entry.contains("Categories=AudioVideo;Video;Audio;"));
        assertEquals("\"/home/marie/Mes applis/Turbo FFMPEG.AppImage\"",
                DesktopIntegration.quoteExec("/home/marie/Mes applis/Turbo FFMPEG.AppImage"));
        assertEquals("/home/marie/Applications/TurboFFMPEG.AppImage",
                DesktopIntegration.quoteExec("/home/marie/Applications/TurboFFMPEG.AppImage"));
    }
}
