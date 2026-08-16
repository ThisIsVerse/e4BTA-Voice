package com.verse.e4btavoice.client;
import com.verse.e4btavoice.network.VoiceGroupManager;
import java.util.List;
public final class GroupClientState {
    public static volatile String current="", status=""; public static volatile boolean outside; public static volatile List<VoiceGroupManager.Summary> groups=List.of();
    private GroupClientState() {}
    public static void update(String currentGroup, boolean outsideVoice,
                              List<VoiceGroupManager.Summary> list, String message) {
        current = currentGroup;
        outside = outsideVoice;
        groups = List.copyOf(list);
        status = message;
    }
}
