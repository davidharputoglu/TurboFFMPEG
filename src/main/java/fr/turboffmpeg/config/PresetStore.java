package fr.turboffmpeg.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Préréglages de conversion enregistrés par l'utilisateur (fichier presets.json).
 */
public final class PresetStore {

    public record Preset(
            String name,
            String container,
            String videoCodec,
            String audioCodec,
            int crf,
            String resolution,
            String fps,
            String audioBitrate,
            boolean copySubs) {
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Preset>>() {
    }.getType();

    private final Path dir;
    private final List<Preset> presets = new ArrayList<>();

    public PresetStore(Path dir) {
        this.dir = dir;
        load();
    }

    private Path file() {
        return dir.resolve("presets.json");
    }

    private void load() {
        presets.clear();
        if (dir == null || !Files.isRegularFile(file())) {
            return;
        }
        try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
            List<Preset> loaded = GSON.fromJson(r, LIST_TYPE);
            if (loaded != null) {
                for (Preset p : loaded) {
                    if (p != null && p.name() != null && !p.name().isBlank()) {
                        presets.add(p);
                    }
                }
            }
        } catch (Exception ignored) {
            // Fichier illisible : on repart d'une liste vide.
        }
    }

    public List<Preset> list() {
        return List.copyOf(presets);
    }

    public Preset find(String name) {
        if (name == null) {
            return null;
        }
        for (Preset p : presets) {
            if (name.equals(p.name())) {
                return p;
            }
        }
        return null;
    }

    public void save(Preset preset) throws IOException {
        if (preset == null || preset.name() == null || preset.name().isBlank()) {
            throw new IllegalArgumentException("Nom du préréglage manquant.");
        }
        int existing = -1;
        for (int i = 0; i < presets.size(); i++) {
            if (preset.name().equals(presets.get(i).name())) {
                existing = i;
                break;
            }
        }
        if (existing >= 0) {
            presets.set(existing, preset);
        } else {
            presets.add(preset);
        }
        write();
    }

    public boolean delete(String name) {
        if (name == null) {
            return false;
        }
        boolean removed = presets.removeIf(p -> name.equals(p.name()));
        if (removed) {
            try {
                write();
            } catch (IOException ignored) {
                // La suppression en mémoire reste effective.
            }
        }
        return removed;
    }

    private void write() throws IOException {
        Files.createDirectories(dir);
        try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            GSON.toJson(presets, LIST_TYPE, w);
        }
    }
}
