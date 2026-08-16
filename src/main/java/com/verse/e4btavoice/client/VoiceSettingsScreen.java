package com.verse.e4btavoice.client;

import com.verse.e4btavoice.E4BtaVoice;
import com.verse.e4btavoice.config.VoiceConfig;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.SliderElement;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

public final class VoiceSettingsScreen extends Screen {
    private static final int ENABLED = 1, PTT = 2, KEY = 3, RANGE = 4, VOLUME = 5,
            TEST = 6, DONE = 7, PLAYER_VOLUMES = 8, GROUPS = 9, MUTE = 10;
    private VoiceConfig config;
    private boolean bindingKey;

    public VoiceSettingsScreen(Screen parent) {
        super(parent);
        config = E4BtaVoice.config();
    }

    @Override
    public void init() {
        buttons.clear();
        int x = width / 2 - 100;
        int y = height / 2 - 102;
        add(new ButtonElement(ENABLED, x, y, labelEnabled()));
        add(new ButtonElement(MUTE, x, y + 24, labelMuted()));
        add(new ButtonElement(PTT, x, y + 48, labelPtt()));
        add(new ButtonElement(KEY, x, y + 72, labelKey()));
        add(new ButtonElement(RANGE, x, y + 96, labelRange()));
        buttons.add(new MasterVolumeSlider(VOLUME, x, y + 120, config.playbackVolume()));
        add(new ButtonElement(PLAYER_VOLUMES, x, y + 144, "Player Volumes...").setListener(button -> {
            apply();
            mc.displayScreen(new PlayerVolumesScreen(this));
        }));
        add(new ButtonElement(GROUPS, x, y + 168, "Groups..."));
        add(new ButtonElement(TEST, x, y + 192, "Test microphone (5 seconds)"));
        add(new ButtonElement(DONE, x, y + 224, "Done"));
    }

    @Override
    protected void buttonClicked(ButtonElement button) {
        switch (button.id) {
            case ENABLED -> config = copy(!config.enabled(), config.pushToTalk(), config.muted(), config.normalRange(), config.playbackVolume(), config.pushToTalkKey());
            case MUTE -> config = copy(config.enabled(), config.pushToTalk(), !config.muted(), config.normalRange(), config.playbackVolume(), config.pushToTalkKey());
            case PTT -> config = copy(config.enabled(), !config.pushToTalk(), config.muted(), config.normalRange(), config.playbackVolume(), config.pushToTalkKey());
            case KEY -> bindingKey = true;
            case RANGE -> config = copy(config.enabled(), config.pushToTalk(), config.muted(), nextRange(config.normalRange()), config.playbackVolume(), config.pushToTalkKey());
            case TEST -> E4BtaVoice.client().startMicrophoneTest();
            case GROUPS -> { apply(); mc.displayScreen(new GroupsScreen(this)); return; }
            case DONE -> { apply(); mc.displayScreen(parentScreen); return; }
            default -> { return; }
        }
        apply();
        init();
    }

    @Override
    public void keyPressed(char character, int keyCode, int x, int y) {
        if (bindingKey) {
            bindingKey = false;
            config = copy(config.enabled(), config.pushToTalk(), config.muted(), config.normalRange(), config.playbackVolume(), keyCode);
            apply();
            init();
            return;
        }
        super.keyPressed(character, keyCode, x, y);
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        drawStringCenteredShadow(fontRenderer, "e4BTA Voice Settings", width / 2, height / 2 - 116, 0xFFFFFF);
        VoiceClient.Diagnostics d = E4BtaVoice.client().diagnostics();
        int y = height - 72;
        String status = "Steam: " + yes(d.steamReady()) + "  Audio: " + yes(d.audioReady())
                + "  Recording: " + yes(d.recording());
        drawStringCenteredShadow(fontRenderer, status, width / 2, y, 0xC0C0C0);
        String counts = "Captured " + d.capturedFrames() + " (last " + d.lastCaptureBytes() + " B), sent "
                + d.sentFrames() + " (failed " + d.unsentFrames() + "), received " + d.receivedFrames()
                + ", played " + d.playedFrames();
        drawStringCenteredShadow(fontRenderer, counts, width / 2, y + 11, 0xC0C0C0);
        if (d.microphoneTest()) drawStringCenteredShadow(fontRenderer, "Mic test active: speak now", width / 2, y + 22, 0x55FF55);
        else if (!"none".equals(d.lastError())) drawStringCenteredShadow(fontRenderer, d.lastError(), width / 2, y + 22, 0xFF7777);
        drawStringCenteredShadow(fontRenderer, "Input device is selected by Steam / Windows Voice settings.", width / 2, y + 33, 0xA0A0A0);
        super.render(mouseX, mouseY, partialTick);
    }

    private void apply() { E4BtaVoice.updateConfig(config); }
    private String labelEnabled() { return "Voice chat: " + (config.enabled() ? "ON" : "OFF"); }
    private String labelMuted() { return config.muted() ? "Microphone: MUTED" : "Microphone: ACTIVE"; }
    private String labelPtt() { return "Mode: " + (config.pushToTalk() ? "Push to talk" : "Voice always on"); }
    private String labelKey() { return bindingKey ? "Press a key..." : "Push-to-talk key: " + Keyboard.getKeyName(config.pushToTalkKey()); }
    private String labelRange() { return "Proximity range: " + config.normalRange() + " blocks"; }
    private static String yes(boolean value) { return value ? "ready" : "no"; }
    private static int nextRange(int value) { return value >= 64 ? 16 : value + 16; }

    private VoiceConfig copy(boolean enabled, boolean ptt, boolean muted, int range, int volume, int key) {
        return new VoiceConfig(enabled, ptt, muted, range, config.whisperRange(), Math.max(range, config.shoutRange()),
                volume, config.jitterBufferMillis(), key);
    }

    private final class MasterVolumeSlider extends SliderElement {
        private MasterVolumeSlider(int id, int x, int y, int value) {
            super(id, x, y, 200, 20, "Playback Volume: " + value + "%", value / 200.0f);
        }

        @Override
        public void mouseDragged(Minecraft minecraft, int mouseX, int mouseY) {
            super.mouseDragged(minecraft, mouseX, mouseY);
            int value = Math.max(0, Math.min(200, (int) Math.round(sliderValue * 200.0)));
            displayString = label(value);
            config = copy(config.enabled(), config.pushToTalk(), config.muted(), config.normalRange(), value, config.pushToTalkKey());
            apply();
        }

        private String label(int value) { return "Playback Volume: " + value + "%"; }
    }
}
