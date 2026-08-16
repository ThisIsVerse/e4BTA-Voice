package com.verse.e4btavoice;

import com.verse.e4btavoice.network.VoiceRelayMessage;
import com.verse.e4btavoice.network.GroupControlMessage;
import net.fabricmc.api.ModInitializer;
import turniplabs.halplibe.HalpLibe;
import turniplabs.halplibe.helper.network.NetworkHandler;

/** Common registration used by clients, integrated servers, and dedicated servers. */
public final class E4BtaVoiceCommon implements ModInitializer {
    @Override
    public void onInitialize() {
        HalpLibe.registerMod(E4BtaVoice.MOD_ID);
        NetworkHandler.registerNetworkMessage(VoiceRelayMessage::new);
        NetworkHandler.registerNetworkMessage(GroupControlMessage::new);
    }
}
