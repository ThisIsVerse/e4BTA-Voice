package com.verse.e4btavoice.mixin;

import com.verse.e4btavoice.client.VoiceSettingsScreen;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenPause;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScreenPause.class, remap = false)
public abstract class ScreenPauseVoiceMixin extends Screen {
    private static final int VOICE_SETTINGS = 8400;

    @Inject(method = "init", at = @At("TAIL"))
    private void e4btaVoice$addSettings(CallbackInfo ci) {
        buttons.add(new ButtonElement(VOICE_SETTINGS, 8, height - 28, 120, 20, "Voice Settings"));
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void e4btaVoice$openSettings(ButtonElement button, CallbackInfo ci) {
        if (button.id == VOICE_SETTINGS) {
            mc.displayScreen(new VoiceSettingsScreen((Screen) (Object) this));
            ci.cancel();
        }
    }
}
