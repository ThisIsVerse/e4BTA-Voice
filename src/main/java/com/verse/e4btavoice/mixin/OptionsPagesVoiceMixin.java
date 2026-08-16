package com.verse.e4btavoice.mixin;

import com.verse.e4btavoice.client.VoiceGameOptions;
import net.minecraft.client.gui.options.data.OptionsPages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = OptionsPages.class, remap = false)
public abstract class OptionsPagesVoiceMixin {
    // RETURN targets both normal completion and OptionsPages' early return.
    @Inject(method = "init", at = @At("RETURN"))
    private static void e4btaVoice$registerOptionsPage(CallbackInfo ci) {
        VoiceGameOptions.registerPage();
    }
}
