package com.verse.e4btavoice.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.SliderElement;
import net.minecraft.client.render.PlayerSkinParser;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PlayerVolumesScreen extends Screen {
    private static final double SKIN_PIXEL = 1.0 / 64.0;
    private final List<Player> players = new ArrayList<>();

    public PlayerVolumesScreen(Screen parent) { super(parent); }

    @Override
    public void init() {
        buttons.clear();
        players.clear();
        if (mc.currentWorld != null) {
            for (Player player : mc.currentWorld.players) {
                if (player != mc.thePlayer) players.add(player);
            }
        }
        players.sort(Comparator.comparing(player -> player.username == null ? "" : player.username.toLowerCase()));
        int startY = height / 2 - Math.min(80, players.size() * 12);
        for (int index = 0; index < players.size() && index < 10; index++) {
            Player player = players.get(index);
            int y = startY + index * 24;
            int value = VoiceClient.playerVolumes().get(player.uuid);
            buttons.add(new PlayerSlider(100 + index, width / 2 - 45, y, 145, 20, player, value));
        }
        add(new ButtonElement(1, width / 2 - 100, height - 36, "Done"));
    }

    @Override
    protected void buttonClicked(ButtonElement button) {
        if (button.id == 1) mc.displayScreen(parentScreen);
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        drawStringCenteredShadow(fontRenderer, "Player Voice Volumes", width / 2, 18, 0xFFFFFF);
        if (players.isEmpty()) drawStringCenteredShadow(fontRenderer, "No other players connected", width / 2, height / 2, 0xA0A0A0);
        super.render(mouseX, mouseY, partialTick);
        int startY = height / 2 - Math.min(80, players.size() * 12);
        for (int index = 0; index < players.size() && index < 10; index++) {
            Player player = players.get(index);
            int y = startY + index * 24 + 6;
            drawFace(player, width / 2 - 100, y);
            drawStringShadow(fontRenderer, player.username, width / 2 - 79, y + 1, 0xFFFFFF);
        }
    }

    private void drawFace(Player player, int x, int y) {
        if (player.skinURL == null || !mc.textureManager.bindDownloadableTexture(
                player.skinURL, "/mob/char.png", new PlayerSkinParser(player.slimModel))) return;
        GLRenderer.setColor4f(1, 1, 1, 1);
        drawTexturedModalRect(x, y, 8, 8, 8, 8, SKIN_PIXEL, SKIN_PIXEL);
        drawTexturedModalRect(x, y, 40, 8, 8, 8, SKIN_PIXEL, SKIN_PIXEL);
    }

    private static final class PlayerSlider extends SliderElement {
        private final Player player;

        private PlayerSlider(int id, int x, int y, int width, int height, Player player, int value) {
            super(id, x, y, width, height, label(value), value / 600.0f);
            this.player = player;
        }

        @Override
        public void mouseDragged(Minecraft minecraft, int mouseX, int mouseY) {
            super.mouseDragged(minecraft, mouseX, mouseY);
            int value = Math.max(0, Math.min(600, (int) Math.round(sliderValue * 600.0)));
            displayString = label(value);
            VoiceClient.playerVolumes().set(player.uuid, value);
        }

        private static String label(int value) { return value == 0 ? "Muted" : value + "%"; }
    }
}
