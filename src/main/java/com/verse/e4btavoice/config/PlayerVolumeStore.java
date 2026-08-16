package com.verse.e4btavoice.config;

import com.verse.e4btavoice.E4BtaVoice;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerVolumeStore {
    private final Path path = FabricLoader.getInstance().getConfigDir().resolve("e4bta-voice-player-volumes.properties");
    private final Map<UUID, Integer> volumes = new ConcurrentHashMap<>();

    public PlayerVolumeStore() {
        load();
    }

    public int get(UUID player) {
        return volumes.getOrDefault(player, 100);
    }

    public void set(UUID player, int percent) {
        int value = Math.max(0, Math.min(600, percent));
        if (value == 100) volumes.remove(player);
        else volumes.put(player, value);
        save();
    }

    private void load() {
        if (!Files.isRegularFile(path)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            properties.load(reader);
            properties.forEach((key, value) -> {
                try {
                    volumes.put(UUID.fromString(key.toString()), Integer.parseInt(value.toString()));
                } catch (IllegalArgumentException ignored) {
                }
            });
        } catch (IOException exception) {
            E4BtaVoice.LOGGER.warn("Could not read player volume settings", exception);
        }
    }

    private void save() {
        Properties properties = new Properties();
        volumes.forEach((uuid, value) -> properties.setProperty(uuid.toString(), Integer.toString(value)));
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                properties.store(writer, "e4BTA Voice per-player playback volumes");
            }
        } catch (IOException exception) {
            E4BtaVoice.LOGGER.warn("Could not save player volume settings", exception);
        }
    }
}
