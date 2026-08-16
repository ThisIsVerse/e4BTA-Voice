package com.verse.e4btavoice.mixin;

import com.verse.e4btavoice.E4BtaVoice;
import com.verse.e4btavoice.client.VoiceGameOptions;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftVoiceMixin {
    @Inject(method = "runTick", at = @At("TAIL"))
    private void e4btaVoice$tick(CallbackInfo ci) {
        // Client entrypoints run before BTA creates I18n, while option
        // components translate their labels in their constructors. The first
        // tick is the earliest reliable point at which both systems are ready.
        VoiceGameOptions.registerPage();
        VoiceGameOptions.handleSettingsOverlayKey((Minecraft) (Object) this);
        if (E4BtaVoice.client() != null) E4BtaVoice.client().tick();
    }

    @Inject(method = "shutdown", at = @At("HEAD"))
    private void e4btaVoice$shutdown(CallbackInfo ci) {
        if (E4BtaVoice.client() != null) E4BtaVoice.client().close();
    }
}
