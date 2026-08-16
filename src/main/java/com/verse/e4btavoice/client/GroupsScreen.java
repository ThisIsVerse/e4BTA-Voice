package com.verse.e4btavoice.client;

import com.verse.e4btavoice.network.GroupControlMessage;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.TextFieldElement;
import turniplabs.halplibe.helper.network.NetworkHandler;

public final class GroupsScreen extends Screen {
    private TextFieldElement name;
    private TextFieldElement password;
    private String selected = "";

    public GroupsScreen(Screen parent) {
        super(parent);
    }

    @Override
    public void init() {
        rebuild(true);
    }

    public void stateUpdated() {
        rebuild(false);
    }

    private void rebuild(boolean request) {
        buttons.clear();
        int x = width / 2 - 120;
        name = new TextFieldElement(this, fontRenderer, x, 48, 150, 20, "", "Group name");
        name.setMaxStringLength(24);
        password = new TextFieldElement(this, fontRenderer, x, 74, 150, 20, "", "Password (optional)");
        password.setMaxStringLength(32);
        add(new ButtonElement(1, x + 156, 48, 84, 20, "Create"));
        add(new ButtonElement(2, x + 156, 74, 84, 20, "Join"));

        int y = 110;
        int index = 0;
        for (var group : GroupClientState.groups) {
            if (index++ >= 8) break;
            String label = (group.locked() ? "[Locked] " : "") + group.name() + " (" + group.members() + ")";
            add(new ButtonElement(100 + index, x, y, 240, 20, label));
            y += 22;
        }

        add(new ButtonElement(3, x, height - 62, 76, 20, "Leave"));
        add(new ButtonElement(4, x + 82, height - 62, 158, 20,
                "Talk Outside Group: " + (GroupClientState.outside ? "ON" : "OFF")));
        add(new ButtonElement(5, width / 2 - 100, height - 36, "Done"));
        if (request) {
            NetworkHandler.sendToServer(new GroupControlMessage(GroupControlMessage.Action.REFRESH, "", ""));
        }
    }

    @Override
    protected void buttonClicked(ButtonElement button) {
        if (button.id == 1) {
            send(GroupControlMessage.Action.CREATE, name.getText());
        } else if (button.id == 2) {
            send(GroupControlMessage.Action.JOIN, selected.isEmpty() ? name.getText() : selected);
        } else if (button.id == 3) {
            send(GroupControlMessage.Action.LEAVE, "");
        } else if (button.id == 4) {
            send(GroupControlMessage.Action.TOGGLE_OUTSIDE, "");
        } else if (button.id == 5) {
            mc.displayScreen(parentScreen);
        } else if (button.id >= 100) {
            int index = button.id - 101;
            if (index >= 0 && index < GroupClientState.groups.size()) {
                selected = GroupClientState.groups.get(index).name();
                name.setText(selected);
            }
        }
    }

    private void send(GroupControlMessage.Action action, String group) {
        NetworkHandler.sendToServer(new GroupControlMessage(action, group, password.getText()));
    }

    @Override
    public void keyPressed(char character, int key, int x, int y) {
        if (name.isFocused) name.textboxKeyTyped(character, key);
        else if (password.isFocused) password.textboxKeyTyped(character, key);
        else super.keyPressed(character, key, x, y);
    }

    @Override
    public void mouseClicked(int x, int y, int button) {
        name.mouseClicked(x, y, button);
        password.mouseClicked(x, y, button);
        super.mouseClicked(x, y, button);
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        drawStringCenteredShadow(fontRenderer, "Voice Groups", width / 2, 18, 0xFFFFFF);
        String current = GroupClientState.current.isEmpty() ? "None" : GroupClientState.current;
        drawStringCenteredShadow(fontRenderer, "Current: " + current, width / 2, 31, 0xC0C0C0);
        name.drawTextBox();
        password.drawTextBox();
        super.render(mouseX, mouseY, partialTick);
        if (!GroupClientState.status.isEmpty()) {
            drawStringCenteredShadow(fontRenderer, GroupClientState.status, width / 2, height - 78, 0xFFFF80);
        }
    }
}
