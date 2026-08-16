package com.verse.e4btavoice.network;

import com.verse.e4btavoice.E4BtaVoice;
import com.verse.e4btavoice.protocol.VoiceFrame;
import com.verse.e4btavoice.protocol.VoicePacketCodec;
import net.minecraft.core.entity.player.Player;
import net.minecraft.server.MinecraftServer;
import turniplabs.halplibe.helper.EnvironmentHelper;
import turniplabs.halplibe.helper.network.NetworkHandler;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

/** Server-validated voice frame carried by Minecraft's e4BTA-tunneled connection. */
public final class VoiceRelayMessage implements NetworkMessage {
    private byte[] payload = new byte[0];

    public VoiceRelayMessage() {}

    public VoiceRelayMessage(byte[] payload) {
        if (payload != null && payload.length <= VoicePacketCodec.MAX_PACKET_BYTES) this.payload = payload.clone();
    }

    @Override
    public void encodeToUniversalPacket(UniversalPacket packet) {
        packet.writeInt(payload.length);
        packet.writeBytes(payload);
    }

    @Override
    public void decodeFromUniversalPacket(UniversalPacket packet) {
        int length = packet.readInt();
        if (length < 1 || length > VoicePacketCodec.MAX_PACKET_BYTES) {
            payload = new byte[0];
            return;
        }
        payload = new byte[length];
        packet.readBytes(payload, length);
    }

    @Override
    public void handle(NetworkContext context) {
        if (payload.length == 0) return;
        if (EnvironmentHelper.isServerEnvironment()) {
            Player player = context.player;
            if (player == null) return;
            try {
                VoiceFrame supplied = VoicePacketCodec.decode(payload);
                String speakerGroup = VoiceGroupManager.group(player.uuid);
                for (Player recipient : MinecraftServer.getInstance().playerList.playerEntities) {
                    String recipientGroup = VoiceGroupManager.group(recipient.uuid);
                    boolean sameGroup = !speakerGroup.isEmpty() && speakerGroup.equals(recipientGroup);
                    boolean outsideAllowed = speakerGroup.isEmpty() || VoiceGroupManager.outside(player.uuid);
                    if (!recipientGroup.isEmpty() && !sameGroup) outsideAllowed &= VoiceGroupManager.outside(recipient.uuid);
                    if (!sameGroup && !outsideAllowed) continue;
                    VoiceFrame validated = new VoiceFrame(supplied.sequence(), System.currentTimeMillis(),
                        sameGroup ? com.verse.e4btavoice.protocol.VoiceMode.GROUP : supplied.mode(),
                        player.uuid, player.world.dimension.id, (float) player.x, (float) player.y, (float) player.z,
                        supplied.compressedAudio());
                    NetworkHandler.sendToPlayer(recipient, new VoiceRelayMessage(VoicePacketCodec.encode(validated)));
                }
            } catch (IllegalArgumentException ignored) {
            }
        } else if (E4BtaVoice.client() != null) {
            E4BtaVoice.client().receiveRelayed(payload);
        }
    }
}
