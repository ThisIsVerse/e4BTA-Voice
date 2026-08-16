package com.verse.e4btavoice.client;

import com.verse.e4btavoice.E4BtaVoice;
import com.verse.e4btavoice.config.VoiceConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScreenPause;
import net.minecraft.client.gui.options.components.BooleanOptionComponent;
import net.minecraft.client.gui.options.components.KeyBindingComponent;
import net.minecraft.client.gui.options.components.OptionsCategory;
import net.minecraft.client.gui.options.data.OptionsPage;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.client.input.InputDevice;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionRange;
import net.minecraft.core.item.Items;
import org.lwjgl.input.Keyboard;

/** Native BTA options-page integration and canonical runtime option values. */
public final class VoiceGameOptions {
    public static OptionBoolean ENABLED;
    public static OptionBoolean PUSH_TO_TALK;
    public static OptionRange RANGE;
    public static OptionRange VOLUME;
    public static KeyBinding PUSH_TO_TALK_KEY;
    public static KeyBinding OPEN_SETTINGS_KEY;
    private static boolean initialized;
    private static boolean pageRegistered;
    private static boolean settingsKeyHeld;

    private VoiceGameOptions() {}

    public static synchronized void initialize(VoiceConfig defaults) {
        if (initialized) return;
        initialized = true;
        ENABLED = GameSettings.register(new OptionBoolean("e4bta_voice.enabled", defaults.enabled()));
        PUSH_TO_TALK = GameSettings.register(new OptionBoolean("e4bta_voice.pushToTalk", defaults.pushToTalk()));
        RANGE = GameSettings.register(new OptionRange("e4bta_voice.range", defaults.normalRange(), 16, 64).withStep(8));
        VOLUME = GameSettings.register(new OptionRange("e4bta_voice.volume", defaults.playbackVolume(), 0, 200).withStep(10));
        int pushToTalkKey = defaults.pushToTalkKey() == Keyboard.KEY_V
                || defaults.pushToTalkKey() == Keyboard.KEY_CAPITAL ? Keyboard.KEY_B : defaults.pushToTalkKey();
        PUSH_TO_TALK_KEY = GameSettings.register(new KeyBinding("e4bta_voice.key.pushToTalk")
                .setDefault(InputDevice.keyboard, Keyboard.KEY_B)
                .bind(InputDevice.keyboard, pushToTalkKey));
        OPEN_SETTINGS_KEY = GameSettings.register(new KeyBinding("e4bta_voice.key.openSettings")
                .setDefault(InputDevice.keyboard, Keyboard.KEY_V)
                .bind(InputDevice.keyboard, Keyboard.KEY_V));
        ENABLED.addOnChangeCallback((minecraft, option) -> apply());
        PUSH_TO_TALK.addOnChangeCallback((minecraft, option) -> apply());
        RANGE.addOnChangeCallback((minecraft, option) -> apply());
        VOLUME.addOnChangeCallback((minecraft, option) -> apply());
    }

    public static synchronized void registerPage() {
        if (pageRegistered || !initialized) return;
        OptionsCategory voice = new OptionsCategory("gui.options.page.e4bta_voice.category.voice")
                .withComponent(new BooleanOptionComponent(ENABLED))
                .withComponent(new KeyBindingComponent(PUSH_TO_TALK_KEY))
                .withComponent(new KeyBindingComponent(OPEN_SETTINGS_KEY));
        OptionsPages.register(new OptionsPage("gui.options.page.e4bta_voice.title", Items.RECORD_13.getDefaultStack())
                .withComponent(voice));
        pageRegistered = true;
        E4BtaVoice.LOGGER.info("Registered e4BTA Voice in the native BTA options sidebar");
    }

    public static VoiceConfig snapshot(VoiceConfig fallback) {
        if (!initialized) return fallback;
        return new VoiceConfig(ENABLED.value, PUSH_TO_TALK.value, RANGE.value,
                Math.min(fallback.whisperRange(), RANGE.value), Math.max(fallback.shoutRange(), RANGE.value),
                VOLUME.value, fallback.jitterBufferMillis(), PUSH_TO_TALK_KEY.getKeyCode());
    }

    public static boolean pushToTalkPressed() {
        return PUSH_TO_TALK_KEY != null && PUSH_TO_TALK_KEY.isPressed();
    }

    public static void handleSettingsOverlayKey(Minecraft minecraft) {
        boolean pressed = OPEN_SETTINGS_KEY != null && OPEN_SETTINGS_KEY.isPressed();
        if (pressed && !settingsKeyHeld
                && (minecraft.currentScreen == null || minecraft.currentScreen instanceof ScreenPause)) {
            minecraft.displayScreen(new VoiceSettingsScreen(minecraft.currentScreen));
        }
        settingsKeyHeld = pressed;
    }

    private static void apply() {
        VoiceConfig current = E4BtaVoice.config();
        if (current != null) E4BtaVoice.updateConfig(snapshot(current));
    }
}
