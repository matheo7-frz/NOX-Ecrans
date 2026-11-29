package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;
import com.mojang.realmsclient.RealmsMainScreen;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.fabricmc.loader.api.FabricLoader;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Écran d'accueil NØX — fait par math_0235.
 * Remplace le menu de Minecraft : nom NØX, fond panorama qui défile, boutons NØX.
 */
public class NoxTitleScreen extends Screen {
    private static final ResourceLocation FOND = NoxEcrans.id("textures/gui/menu_fond.png");
    private static final int TEX_W = 2048;
    private static final int TEX_H = 512;

    private long openedAt = -1;

    // Fond perso : .minecraft/config/noxecrans/menu_fond.png
    private static boolean customTried = false;
    private static ResourceLocation customTex = null;
    private static int customW;
    private static int customH;

    private static void loadCustomBackground() {
        if (customTried) return;
        customTried = true;
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("noxecrans");
        Path file = dir.resolve("menu_fond.png");
        try {
            Files.createDirectories(dir);
            if (!Files.exists(file)) return;
            try (InputStream in = Files.newInputStream(file)) {
                NativeImage img = NativeImage.read(in);
                customW = img.getWidth();
                customH = img.getHeight();
                DynamicTexture tex = new DynamicTexture(img);
                customTex = NoxEcrans.id("menu_fond_perso");
                Minecraft.getInstance().getTextureManager().register(customTex, tex);
            }
        } catch (Exception e) {
            customTex = null;
        }
    }

    public NoxTitleScreen() {
        super(Component.literal("NØX"));
    }

    @Override
    protected void init() {
        int x = 40;
        int w = 170;
        int h = 22;
        int y = height / 2 - 20;

        addRenderableWidget(new NoxButton(x, y, w, h, Component.literal("Jouer en solo"),
                b -> minecraft.setScreen(new SelectWorldScreen(this))));
        addRenderableWidget(new NoxButton(x, y + 26, w, h, Component.literal("Jouer avec des amis"),
                b -> minecraft.setScreen(new JoinMultiplayerScreen(this))));
        addRenderableWidget(new NoxButton(x, y + 52, w, h, Component.literal("Realms"),
                b -> minecraft.setScreen(new RealmsMainScreen(this))));
        addRenderableWidget(new NoxButton(x, y + 78, w, h, Component.literal("Réglages"),
                b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));
        addRenderableWidget(new NoxButton(x, y + 110, w, h, Component.literal("Quitter"),
                b -> minecraft.stop()));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (openedAt < 0) openedAt = Util.getMillis();
        float t = (Util.getMillis() - openedAt) / 1000f;

        loadCustomBackground();
        if (customTex != null) {
            // Image perso : remplit l'écran avec un zoom très lent
            float zoom = 1.03f + 0.03f * Mth.sin(t * 0.15f);
            float sc = Math.max(width / (float) customW, height / (float) customH) * zoom;
            int dw = Math.round(customW * sc);
            int dh = Math.round(customH * sc);
            g.blit(customTex, (width - dw) / 2, (height - dh) / 2, dw, dh, 0f, 0f, customW, customH, customW, customH);
        } else {
        // Panorama qui défile doucement (deux copies côte à côte pour boucler)
        int bh = height;
        int bw = Math.round(bh * (TEX_W / (float) TEX_H));
        if (bw < width) {
            bw = width;
            bh = Math.round(bw * (TEX_H / (float) TEX_W));
        }
        int by = (height - bh) / 2;
        int offset = (int) ((t * 12f) % bw);
        g.blit(FOND, -offset, by, bw, bh, 0f, 0f, TEX_W, TEX_H, TEX_W, TEX_H);
        g.blit(FOND, -offset + bw, by, bw, bh, 0f, 0f, TEX_W, TEX_H, TEX_W, TEX_H);
        }

        // Assombrir à gauche (sous les boutons) + bas de l'écran
        g.fillGradient(0, 0, width / 2, height, 0xB0000000, 0x00000000);
        g.fillGradient(0, height - 60, width, height, 0x00000000, 0x90000000);

        // Fondu d'ouverture
        float fade = Mth.clamp(1f - t / 1.2f, 0f, 1f);
        if (fade > 0f) g.fill(0, 0, width, height, ((int) (fade * 255) << 24));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        float t = openedAt < 0 ? 0f : (Util.getMillis() - openedAt) / 1000f;
        int titleY = height / 2 - 95;

        // Grand titre « NØX » avec une lueur violette qui respire
        float pulse = 0.5f + 0.5f * Mth.sin(t * 2f);
        int glow = ((int) (90 + pulse * 100) << 24) | 0x9B30FF;
        g.pose().pushPose();
        g.pose().translate(40, titleY, 0);
        g.pose().scale(6f, 6f, 1f);
        g.drawString(font, "NØX", 1, 1, glow, false);
        g.drawString(font, "NØX", 0, 0, 0xFFFFFFFF, false);
        g.pose().popPose();

        g.drawString(font, "§7fait par §dmath_0235", 42, titleY + 52, 0xFFFFFFFF, true);

        // Bas de l'écran
        g.drawString(font, "§8NØX Pack • Minecraft " + SharedConstants.getCurrentVersion().getName(),
                4, height - 12, 0xFFFFFFFF, false);
        String droite = "§8kick.com/math-0235";
        g.drawString(font, droite, width - font.width(droite) - 4, height - 12, 0xFFFFFFFF, false);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Bouton style NØX : fond sombre, barre violette au survol. */
    static class NoxButton extends Button {
        NoxButton(int x, int y, int w, int h, Component message, OnPress onPress) {
            super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean hover = isHoveredOrFocused();
            int x = getX();
            int y = getY();
            g.fill(x, y, x + width, y + height, hover ? 0xC02A0F45 : 0x80000000);
            g.fill(x, y, x + (hover ? 4 : 2), y + height, hover ? 0xFFB050FF : 0xFF6A2AA0);
            var font = net.minecraft.client.Minecraft.getInstance().font;
            g.drawString(font, getMessage(), x + 12 + (hover ? 4 : 0), y + (height - 8) / 2,
                    hover ? 0xFFFFFFFF : 0xFFCFCFCF, hover);
        }
    }
}
