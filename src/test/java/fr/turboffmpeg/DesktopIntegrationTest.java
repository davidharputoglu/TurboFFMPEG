package fr.turboffmpeg;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesktopIntegrationTest {

    @Test
    void desktopEntryPointsToTheAppImageAndTheLogo() {
        Path appImage = Path.of("/home/marie/Applications/TurboFFMPEG.AppImage");
        Path icon = Path.of("/home/marie/.local/share/icons/hicolor/256x256/apps/turboffmpeg.png");
        String entry = DesktopIntegration.desktopEntry(appImage, icon);
        assertTrue(entry.contains("Exec=/home/marie/Applications/TurboFFMPEG.AppImage %U"));
        assertTrue(entry.contains("Icon=" + icon.toAbsolutePath()));
        assertTrue(entry.contains("Name=TurboFFMPEG"));
        assertTrue(entry.contains("Categories=AudioVideo;Video;Audio;"));
        assertEquals("\"/home/marie/Mes applis/Turbo FFMPEG.AppImage\"",
                DesktopIntegration.quoteExec("/home/marie/Mes applis/Turbo FFMPEG.AppImage"));
        assertTrue(DesktopIntegration.desktopEntry(Path.of("/home/marie/Mes applis/Turbo FFMPEG.AppImage"), icon)
                .contains("Exec=\"/home/marie/Mes applis/Turbo FFMPEG.AppImage\" %U"));
    }
}
