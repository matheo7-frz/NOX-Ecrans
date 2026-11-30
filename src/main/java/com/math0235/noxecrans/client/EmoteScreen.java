package com.math0235.noxecrans.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Roue des emotes NØX (touche B). */
public class EmoteScreen extends Screen {
    public EmoteScreen() {
        super(Component.literal("Emotes"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;
        int n = Emotes.NOMS.length;
        int radius = Math.min(width, height) / 4 + 20;
        for (int i = 0; i < n; i++) {
            float a = -Mth.HALF_PI + i * Mth.TWO_PI / n;
            int x = cx + Math.round(Mth.cos(a) * radius) - 45;
            int y = cy + Math.round(Mth.sin(a) * radius) - 10;
            final int id = i;
            addRenderableWidget(Button.builder(Component.literal(Emotes.NOMS[i]), b -> {
                Emotes.play(id);
                onClose();
            }).bounds(x, y, 90, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, "§l§dEMOTES NØX", width / 2, height / 2 - 10, 0xFFFFFF);
        g.drawCenteredString(font, "§7bouge pour arrêter", width / 2, height / 2 + 4, 0xFFFFFF);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
