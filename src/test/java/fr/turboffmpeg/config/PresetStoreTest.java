package fr.turboffmpeg.config;

import fr.turboffmpeg.engine.UpdateChecker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresetStoreTest {

    @TempDir
    Path tmp;

    @Test
    void presetStoreSavesFindsReplacesAndDeletes() throws Exception {
        PresetStore store = new PresetStore(tmp);
        assertTrue(store.list().isEmpty());

        PresetStore.Preset p1 = new PresetStore.Preset("web", "mp4", "libx264", "aac", 23,
                "1920x1080", "30", "192k", true);
        PresetStore.Preset p2 = new PresetStore.Preset("audio", "mp3", "copy", "libmp3lame", 23,
                "auto", "auto", "192k", false);
        store.save(p1);
        store.save(p2);
        assertEquals(2, store.list().size());
        assertEquals("web", store.find("web").name());
        assertTrue(Files.isRegularFile(tmp.resolve("presets.json")));

        PresetStore.Preset p1b = new PresetStore.Preset("web", "mp4", "libx265", "aac", 28,
                "1280x720", "25", "128k", false);
        store.save(p1b);
        assertEquals(2, store.list().size());
        assertEquals("libx265", store.find("web").videoCodec());

        PresetStore reloaded = new PresetStore(tmp);
        assertEquals(2, reloaded.list().size());
        assertEquals("libx265", reloaded.find("web").videoCodec());
        assertTrue(reloaded.delete("audio"));
        assertFalse(reloaded.delete("absent"));
        assertNull(reloaded.find("audio"));
        assertEquals(List.of("web"), reloaded.list().stream().map(PresetStore.Preset::name).toList());
    }

    @Test
    void presetStoreHandlesCorruptFile() throws Exception {
        Files.writeString(tmp.resolve("presets.json"), "{pas du json");
        PresetStore store = new PresetStore(tmp);
        assertTrue(store.list().isEmpty());
        store.save(new PresetStore.Preset("x", "mp4", "libx264", "aac", 23, "auto", "auto", "192k", false));
        assertNotNull(store.find("x"));
    }

    @Test
    void versionComparison() {
        assertTrue(UpdateChecker.compareVersions("0.1.12", "0.1") > 0);
        assertEquals(0, UpdateChecker.compareVersions("v0.1.12", "0.1.12"));
        assertTrue(UpdateChecker.compareVersions("0.1", "0.1.12") < 0);
        assertTrue(UpdateChecker.compareVersions("1.0", "0.9.9") > 0);
        assertTrue(UpdateChecker.isNewer("0.1.12", "v0.2.0"));
        assertFalse(UpdateChecker.isNewer("0.1.12", "0.1.12"));
    }
}
