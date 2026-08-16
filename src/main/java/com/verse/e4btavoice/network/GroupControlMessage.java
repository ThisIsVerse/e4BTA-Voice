package com.verse.e4btavoice.network;

import com.verse.e4btavoice.client.GroupClientState;
import com.verse.e4btavoice.client.GroupsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.player.Player;
import turniplabs.halplibe.helper.EnvironmentHelper;
import turniplabs.halplibe.helper.network.NetworkHandler;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

import java.util.ArrayList;
import java.util.List;

public final class GroupControlMessage implements NetworkMessage {
    public enum Action { REFRESH, CREATE, JOIN, LEAVE, TOGGLE_OUTSIDE, STATE }
    private Action action = Action.REFRESH;
    private String name = "", password = "", status = "";
    private boolean outside;
    private List<VoiceGroupManager.Summary> groups = List.of();

    public GroupControlMessage() {}

    public GroupControlMessage(Action action, String name, String password) {
        this.action = action;
        this.name = name;
        this.password = password;
    }

    private GroupControlMessage(Player player, String status) {
        action = Action.STATE;
        name = VoiceGroupManager.group(player.uuid);
        outside = VoiceGroupManager.outside(player.uuid);
        groups = VoiceGroupManager.summaries();
        this.status = status;
    }

    @Override
    public void encodeToUniversalPacket(UniversalPacket packet) {
        packet.writeInt(action.ordinal());
        packet.writeString(name);
        packet.writeString(password);
        packet.writeString(status);
        packet.writeBoolean(outside);
        packet.writeInt(groups.size());
        for (VoiceGroupManager.Summary group : groups) {
            packet.writeString(group.name());
            packet.writeBoolean(group.locked());
            packet.writeInt(group.members());
        }
    }

    @Override
    public void decodeFromUniversalPacket(UniversalPacket packet) {
        int ordinal = Math.max(0, Math.min(Action.values().length - 1, packet.readInt()));
        action = Action.values()[ordinal];
        name = packet.readString();
        password = packet.readString();
        status = packet.readString();
        outside = packet.readBoolean();
        int count = Math.max(0, Math.min(100, packet.readInt()));
        List<VoiceGroupManager.Summary> decoded = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            decoded.add(new VoiceGroupManager.Summary(packet.readString(), packet.readBoolean(), packet.readInt()));
        }
        groups = decoded;
    }

    @Override
    public void handle(NetworkContext context) {
        if (EnvironmentHelper.isServerEnvironment()) {
            Player player = context.player;
            if (player == null) return;
            String result = switch (action) {
                case CREATE -> VoiceGroupManager.create(player, name, password);
                case JOIN -> VoiceGroupManager.join(player, name, password);
                case LEAVE -> VoiceGroupManager.leave(player.uuid);
                case TOGGLE_OUTSIDE -> "Outside-group voice "
                        + (VoiceGroupManager.toggleOutside(player.uuid) ? "enabled" : "muted");
                default -> "";
            };
            NetworkHandler.sendToPlayer(player, new GroupControlMessage(player, result));
        } else if (action == Action.STATE) {
            GroupClientState.update(name, outside, groups, status);
            if (Minecraft.getMinecraft().currentScreen instanceof GroupsScreen screen) {
                screen.stateUpdated();
            }
        }
    }
}
