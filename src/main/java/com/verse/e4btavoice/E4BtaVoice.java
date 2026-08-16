package com.verse.e4btavoice;

import com.verse.e4btavoice.config.VoiceConfig;
import com.verse.e4btavoice.client.VoiceClient;
import com.verse.e4btavoice.client.VoiceGameOptions;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entrypoint for the e4BTA proximity-voice companion mod. */
public final class E4BtaVoice implements ClientModInitializer {
    public static final String MOD_ID = "e4bta_voice";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static volatile VoiceConfig config = VoiceConfig.defaults();
    private static volatile VoiceClient client;

    @Override
    public void onInitializeClient() {
        config = VoiceConfig.load();
        VoiceGameOptions.initialize(config);
        config = VoiceGameOptions.snapshot(config);
        client = new VoiceClient(config);
        LOGGER.info("e4BTA Voice initialized (push-to-talk={}, range={} blocks)",
                config.pushToTalk(), config.normalRange());
    }

    public static VoiceConfig config() {
        return config;
    }

    public static VoiceClient client() { return client; }

    public static void updateConfig(VoiceConfig updated) {
        config = updated;
        updated.save();
        VoiceClient current = client;
        if (current != null) current.updateConfig(updated);
    }
}
