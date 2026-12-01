package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.realmsclient.RealmsMainScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Écran d'accueil NØX — fait par math_0235.
 * Panorama Minecraft (ou image perso), logo NØX + Java Edition, boutons NØX et lecteur de musique.
 */
public class NoxTitleScreen extends Screen {
    private static final ResourceLocation EDITION = ResourceLocation.withDefaultNamespace("textures/gui/title/edition.png");
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("noxecrans");
    private static final Path SETTINGS = DIR.resolve("menu.properties");

    // ---------- Images perso dans .minecraft/config/noxecrans/ ----------
    static final class ConfigImage {
        final String file;
        boolean tried;
        ResourceLocation tex;
        int w, h;

        ConfigImage(String file) {
            this.file = file;
        }

        boolean load() {
            if (!tried) {
                tried = true;
                Path path = DIR.resolve(file);
                try {
                    Files.createDirectories(DIR);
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

    // ---------- Réglage : fond Minecraft ou image perso ----------
    private static Boolean fondPerso;

    private static boolean fondPerso() {
        if (fondPerso == null) {
            fondPerso = false;
            try {
                if (Files.exists(SETTINGS)) {
                    Properties p = new Properties();
                    try (InputStream in = Files.newInputStream(SETTINGS)) {
                        p.load(in);
                    }
                    fondPerso = Boolean.parseBoolean(p.getProperty("fond_perso", "false"));
                }
            } catch (Exception ignored) {
            }
        }
        return fondPerso;
    }

    private static void setFondPerso(boolean v) {
        fondPerso = v;
        try {
            Files.createDirectories(DIR);
            Properties p = new Properties();
            p.setProperty("fond_perso", Boolean.toString(v));
            try (var out = Files.newOutputStream(SETTINGS)) {
                p.store(out, "NOX - menu d'accueil");
            }
        } catch (Exception ignored) {
        }
    }

    private long openedAt = -1;
    private NoxTextButton playButton;

    public NoxTitleScreen() {
        super(Component.literal("NØX"));
    }

    private float time() {
        return openedAt < 0 ? 0f : (Util.getMillis() - openedAt) / 1000f;
    }

    @Override
    protected void init() {
        int x = Math.round(width * 0.07f);
        int y = Math.round(height * 0.47f);
        float big = Math.max(2f, height / 120f);
        float mid = big * 0.8f;
        float small = big * 0.55f;

        NoxTextButton solo = new NoxTextButton(x, y, "§lSOLO", big, 0xFF7A1010, 0xFFFF3A3A,
                b -> minecraft.setScreen(new SelectWorldScreen(this)));
        addRenderableWidget(solo);
        int y2 = y + solo.getHeight() + 2;
        NoxTextButton multi = new NoxTextButton(x, y2, "§lmultijoueur", mid, 0xFF050505, 0xFFB050FF,
                b -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        addRenderableWidget(multi);
        int y3 = y2 + multi.getHeight() + 10;
        NoxTextButton realms = new NoxTextButton(x, y3, "§lrealms", small, 0xFFC8B8E8, 0xFFFFFFFF,
                b -> minecraft.setScreen(new RealmsMainScreen(this)));
        addRenderableWidget(realms);
        int y4 = y3 + realms.getHeight() + 2;
        NoxTextButton opts = new NoxTextButton(x, y4, "§lréglages", small, 0xFFC8B8E8, 0xFFFFFFFF,
                b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        addRenderableWidget(opts);
        int y5 = y4 + opts.getHeight() + 2;
        addRenderableWidget(new NoxTextButton(x, y5, "§lquitter", small, 0xFFC8B8E8, 0xFFFF6060,
                b -> minecraft.stop()));

        // Grand écran (en haut à droite) : un clic, ou la touche F11
        boolean fs = minecraft.getWindow().isFullscreen();
        NoxTextButton full = new NoxTextButton(0, 8, fs ? "§l[ ] Quitter le grand écran" : "§l[ ] Mettre en grand écran", Math.max(1.2f, small * 0.75f),
                0xFFE8DCFF, 0xFFB050FF, b -> {
                    minecraft.getWindow().toggleFullScreen();
                    minecraft.options.fullscreen().set(minecraft.getWindow().isFullscreen());
                    minecraft.options.save();
                    rebuildWidgets();
                });
        full.setX(width - full.getWidth() - 10);
        addRenderableWidget(full);
        NoxTextButton hint = new NoxTextButton(0, 8 + full.getHeight(), "(ou touche F11)", 1f, 0xFF9A8AB0, 0xFF9A8AB0, b -> { });
        hint.setX(width - hint.getWidth() - 10);
        addRenderableWidget(hint);

        // Lecteur de musique (en bas à droite)
        if (NoxMusic.hasTracks()) {
            int py = height - 34;
            int right = width - 8;
            NoxTextButton nextB = new NoxTextButton(0, py, "§l>>", 1.4f, 0xFFBBBBBB, 0xFFFFFFFF, b -> NoxMusic.next());
            nextB.setX(right - nextB.getWidth());
            playButton = new NoxTextButton(0, py, "§l■", 1.4f, 0xFFBBBBBB, 0xFFFF6060, b -> NoxMusic.toggle());
            playButton.setX(nextB.getX() - playButton.getWidth() - 6);
            NoxTextButton prevB = new NoxTextButton(0, py, "§l<<", 1.4f, 0xFFBBBBBB, 0xFFFFFFFF, b -> NoxMusic.previous());
            prevB.setX(playButton.getX() - prevB.getWidth() - 6);
            addRenderableWidget(prevB);
            addRenderableWidget(playButton);
            addRenderableWidget(nextB);
        }

        // Choix du fond (en bas à gauche), seulement si une image perso existe
        if (FOND_PERSO.load()) {
            addRenderableWidget(new NoxTextButton(4, height - 26, fondPerso() ? "Fond : image perso" : "Fond : Minecraft",
                    1f, 0xFF8A8A9A, 0xFFD0C0FF, b -> {
                        setFondPerso(!fondPerso());
                        rebuildWidgets();
                    }));
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (openedAt < 0) openedAt = Util.getMillis();
        float t = time();

        if (fondPerso() && FOND_PERSO.load()) {
            float zoom = 1.03f + 0.03f * Mth.sin(t * 0.15f);
            float sc = Math.max(width / (float) FOND_PERSO.w, height / (float) FOND_PERSO.h) * zoom;
            int dw = Math.round(FOND_PERSO.w * sc);
            int dh = Math.round(FOND_PERSO.h * sc);
            g.blit(FOND_PERSO.tex, (width - dw) / 2, (height - dh) / 2, dw, dh, 0f, 0f,
                    FOND_PERSO.w, FOND_PERSO.h, FOND_PERSO.w, FOND_PERSO.h);
        } else {
            // Panorama de Minecraft qui tourne, comme le vrai menu
            renderPanorama(g, partialTick);
            g.fillGradient(0, 0, width * 2 / 3, height, 0x90000000, 0x00000000);
        }

        g.fillGradient(0, height - 46, width, height, 0x00000000, 0xA0000000);

        float fade = Mth.clamp(1f - t / 1.2f, 0f, 1f);
        if (fade > 0f) g.fill(0, 0, width, height, ((int) (fade * 255) << 24));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (playButton != null) {
            playButton.setText(NoxMusic.isStopped() ? "§l▶" : "§l■");
        }
        super.render(g, mouseX, mouseY, partialTick);
        float t = time();

        // Logo NØX + JAVA EDITION
        int lx = Math.round(width * 0.012f);
        int ly = Math.round(height * 0.015f);
        int lw = Math.round(width * 0.15f);
        int lh;
        if (LOGO.load()) {
            lh = Math.round(lw * LOGO.h / (float) LOGO.w);
            float pulse = 1f + 0.02f * Mth.sin(t * 2f);
            g.pose().pushPose();
            g.pose().translate(lx + lw / 2f, ly + lh / 2f, 0);
            g.pose().scale(pulse, pulse, 1f);
            g.blit(LOGO.tex, -lw / 2, -lh / 2, lw, lh, 0f, 0f, LOGO.w, LOGO.h, LOGO.w, LOGO.h);
            g.pose().popPose();
        } else {
            lh = 45;
            g.pose().pushPose();
            g.pose().translate(lx + 4, ly + 4, 0);
            g.pose().scale(5f, 5f, 1f);
            g.drawString(font, "§lNØX", 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
        int ew = Math.max(64, Math.round(lw * 0.9f));
        int eh = Math.round(ew / 8f);
        g.blit(EDITION, lx + (lw - ew) / 2, ly + lh + 2, ew, eh, 0f, 0f, 128, 16, 128, 16);

        // Musique en cours
        if (NoxMusic.hasTracks()) {
            String title = NoxMusic.isStopped() ? "§7Musique arrêtée" : "§d♫ §f" + NoxMusic.title();
            String pos = "§8" + NoxMusic.position();
            int right = width - 8;
            g.drawString(font, title, right - font.width(title), height - 46, 0xFFFFFFFF, true);
            g.drawString(font, pos, right - font.width(pos), height - 12, 0xFFFFFFFF, false);
        }

        g.drawString(font, "§8NØX Java Edition • fait par math_0235 • Minecraft " + SharedConstants.getCurrentVersion().getName(),
                4, height - 12, 0xFFFFFFFF, false);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Bouton en gros texte : la couleur s'allume au survol. */
    static class NoxTextButton extends Button {
        private String text;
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

        void setText(String t) {
            this.text = t;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean hover = isHoveredOrFocused();
            var font = Minecraft.getInstance().font;
            g.pose().pushPose();
            g.pose().translate(getX() + (hover ? 4 : 0), getY() + 1, 0);
            g.pose().scale(scale, scale, 1f);
            int c = hover ? hoverColor : color;
            // Contour pour bien lire sur n'importe quel fond (blanc autour du texte foncé, noir autour du clair)
            int lum = ((c >> 16) & 0xFF) + ((c >> 8) & 0xFF) + (c & 0xFF);
            int outline = lum < 200 ? 0xE0FFFFFF : 0xC0000000;
            String plain = text;
            g.drawString(font, plain, -1, 0, outline, false);
            g.drawString(font, plain, 1, 0, outline, false);
            g.drawString(font, plain, 0, -1, outline, false);
            g.drawString(font, plain, 0, 1, outline, false);
            g.drawString(font, text, 0, 0, c, false);
            g.pose().popPose();
        }
    }
}
