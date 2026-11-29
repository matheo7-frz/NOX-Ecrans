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

    // Images perso dans .minecraft/config/noxecrans/ : menu_fond.png et logo.png
    static final class ConfigImage {
        final String file;
        boolean tried;
        ResourceLocation tex;
        int w, h;
        ConfigImage(String file) { this.file = file; }

        boolean load() {
            if (!tried) {
                tried = true;
                Path dir = FabricLoader.getInstance().getConfigDir().resolve("noxecrans");
                Path path = dir.resolve(file);
                try {
                    Files.createDirectories(dir);
                    if (Files.exists(path)) {
                        try (InputStream in = Files.newInputStream(path)) {
                            NativeImage img = NativeImage.read(in);
                            w = img.getWidth();
                            h = img.getHeight();
                            DynamicTexture dt = new DynamicTexture(img);
                            tex = NoxEcrans.id("perso_" + file.replace(".png", ""));
                            Minecraft.getInstance().getTextureManager().register(tex, dt);
                        }
                    }
                } catch (Exception e) {
                    tex = null;
                }
            }
            return tex != null;
        }
    }

    private static final ConfigImage FOND_PERSO = new ConfigImage("menu_fond.png");
    private static final ConfigImage LOGO = new ConfigImage("logo.png");

    public NoxTitleScreen() {
        super(Component.literal("NØX"));
    }

    @Override
    protected void init() {
        int x = Math.round(width * 0.07f);
        int y = Math.round(height * 0.47f);
        float big = Math.max(2f, height / 120f);   // taille de « SOLO »
        float mid = big * 0.8f;
        float small = big * 0.55f;

        NoxTextButton solo = new NoxTextButton(x, y, "§lSOLO", big, 0xFF7A1010, 0xFFFF3A3A,
                b -> minecraft.setScreen(new SelectWorldScreen(this)));
        addRenderableWidget(solo);
        int y2 = y + solo.getHeight() + 2;
        NoxTextButton multi = new NoxTextButton(x, y2, "§lmultijoueur", mid, 0xFF050505, 0xFFFFFFFF,
                b -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        addRenderableWidget(multi);
        int y3 = y2 + multi.getHeight() + 10;
        NoxTextButton realms = new NoxTextButton(x, y3, "§lrealms", small, 0xFF3A3645, 0xFFD0C0FF,
                b -> minecraft.setScreen(new RealmsMainScreen(this)));
        addRenderableWidget(realms);
        int y4 = y3 + realms.getHeight() + 2;
        NoxTextButton opts = new NoxTextButton(x, y4, "§lréglages", small, 0xFF3A3645, 0xFFD0C0FF,
                b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        addRenderableWidget(opts);
        int y5 = y4 + opts.getHeight() + 2;
        addRenderableWidget(new NoxTextButton(x, y5, "§lquitter", small, 0xFF3A3645, 0xFFFF6060,
                b -> minecraft.stop()));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (openedAt < 0) openedAt = Util.getMillis();
        float t = (Util.getMillis() - openedAt) / 1000f;

        if (FOND_PERSO.load()) {
            // Image perso : remplit l'écran avec un zoom très lent
            float zoom = 1.03f + 0.03f * Mth.sin(t * 0.15f);
            float sc = Math.max(width / (float) FOND_PERSO.w, height / (float) FOND_PERSO.h) * zoom;
            int dw = Math.round(FOND_PERSO.w * sc);
            int dh = Math.round(FOND_PERSO.h * sc);
            g.blit(FOND_PERSO.tex, (width - dw) / 2, (height - dh) / 2, dw, dh, 0f, 0f,
                    FOND_PERSO.w, FOND_PERSO.h, FOND_PERSO.w, FOND_PERSO.h);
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

        // Léger assombrissement en bas de l'écran
        g.fillGradient(0, height - 40, width, height, 0x00000000, 0x80000000);

        // Fondu d'ouverture
        float fade = Mth.clamp(1f - t / 1.2f, 0f, 1f);
        if (fade > 0f) g.fill(0, 0, width, height, ((int) (fade * 255) << 24));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        float t = openedAt < 0 ? 0f : (Util.getMillis() - openedAt) / 1000f;
        // Logo NØX en haut à gauche (logo.png perso, sinon texte)
        int lx = Math.round(width * 0.012f);
        int ly = Math.round(height * 0.015f);
        if (LOGO.load()) {
            int lw = Math.round(width * 0.15f);
            int lh = Math.round(lw * LOGO.h / (float) LOGO.w);
            float pulse = 1f + 0.02f * Mth.sin(t * 2f);
            g.pose().pushPose();
            g.pose().translate(lx + lw / 2f, ly + lh / 2f, 0);
            g.pose().scale(pulse, pulse, 1f);
            g.blit(LOGO.tex, -lw / 2, -lh / 2, lw, lh, 0f, 0f, LOGO.w, LOGO.h, LOGO.w, LOGO.h);
            g.pose().popPose();
        } else {
            g.pose().pushPose();
            g.pose().translate(lx + 4, ly + 4, 0);
            g.pose().scale(5f, 5f, 1f);
            g.drawString(font, "§lNØX", 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }

        // Bas de l'écran
        g.drawString(font, "§8NØX Pack • fait par math_0235 • Minecraft " + SharedConstants.getCurrentVersion().getName(),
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

    /** Bouton en gros texte, comme le modèle : la couleur s'allume au survol. */
    static class NoxTextButton extends Button {
        private final String text;
        private final float scale;
        private final int color;
        private final int hoverColor;

        NoxTextButton(int x, int y, String text, float scale, int color, int hoverColor, OnPress onPress) {
            super(x, y,
                    Math.round(Minecraft.getInstance().font.width(text) * scale) + 4,
                    Math.round(9 * scale) + 2,
                    Component.literal(text.replace("§l", "")), onPress, DEFAULT_NARRATION);
            this.text = text;
            this.scale = scale;
            this.color = color;
            this.hoverColor = hoverColor;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean hover = isHoveredOrFocused();
            var font = Minecraft.getInstance().font;
            g.pose().pushPose();
            g.pose().translate(getX() + (hover ? 4 : 0), getY() + 1, 0);
            g.pose().scale(scale, scale, 1f);
            if (hover) g.drawString(font, text, 1, 1, (hoverColor & 0x00FFFFFF) | 0x50000000, false);
            g.drawString(font, text, 0, 0, hover ? hoverColor : color, false);
            g.pose().popPose();
        }
    }
}
