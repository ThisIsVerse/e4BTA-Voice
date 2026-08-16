package com.verse.e4btavoice.config;

import com.verse.e4btavoice.E4BtaVoice;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record VoiceConfig(
        boolean enabled,
        boolean pushToTalk,
        boolean muted,
        int normalRange,
        int whisperRange,
        int shoutRange,
        int playbackVolume,
        int jitterBufferMillis,
        int pushToTalkKey
) {
    private static final String FILE_NAME = "e4bta-voice.properties";

    public VoiceConfig {
        normalRange = clamp(normalRange, 4, 128);
        whisperRange = clamp(whisperRange, 2, normalRange);
        shoutRange = clamp(shoutRange, normalRange, 256);
        playbackVolume = clamp(playbackVolume, 0, 200);
        jitterBufferMillis = clamp(jitterBufferMillis, 20, 250);
    }

    public static VoiceConfig defaults() {
        return new VoiceConfig(true, true, false, 32, 8, 64, 100, 80, 48);
    }

    public static VoiceConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        VoiceConfig defaults = defaults();
        Properties properties = new Properties();
        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                properties.load(reader);
            } catch (IOException exception) {
                E4BtaVoice.LOGGER.warn("Could not read {}; using defaults", path, exception);
            }
        }
        VoiceConfig loaded = new VoiceConfig(
                bool(properties, "enabled", defaults.enabled),
                bool(properties, "pushToTalk", defaults.pushToTalk),
                bool(properties, "muted", defaults.muted),
                integer(properties, "normalRange", defaults.normalRange),
                integer(properties, "whisperRange", defaults.whisperRange),
                integer(properties, "shoutRange", defaults.shoutRange),
                integer(properties, "playbackVolume", defaults.playbackVolume),
                integer(properties, "jitterBufferMillis", defaults.jitterBufferMillis),
                integer(properties, "pushToTalkKey", defaults.pushToTalkKey)
        );
        loaded.save(path);
        return loaded;
    }

    public void save() {
        save(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
    }

    private void save(Path path) {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("pushToTalk", Boolean.toString(pushToTalk));
        properties.setProperty("muted", Boolean.toString(muted));
        properties.setProperty("normalRange", Integer.toString(normalRange));
        properties.setProperty("whisperRange", Integer.toString(whisperRange));
        properties.setProperty("shoutRange", Integer.toString(shoutRange));
        properties.setProperty("playbackVolume", Integer.toString(playbackVolume));
        properties.setProperty("jitterBufferMillis", Integer.toString(jitterBufferMillis));
        properties.setProperty("pushToTalkKey", Integer.toString(pushToTalkKey));
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                properties.store(writer, "e4BTA Voice configuration");
            }
        } catch (IOException exception) {
            E4BtaVoice.LOGGER.warn("Could not write {}", path, exception);
        }
    }

    private static boolean bool(Properties properties, String key, boolean fallback) {
        return Boolean.parseBoolean(properties.getProperty(key, Boolean.toString(fallback)));
    }

    private static int integer(Properties properties, String key, int fallback) {
        try {
            return Integer.parseInt(properties.getProperty(key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
