package com.math0235.noxecrans.client;

import com.cinemamod.mcef.MCEF;
import com.math0235.noxecrans.ScreenBlockEntity;
import com.math0235.noxecrans.SetUrlPayload;
import com.math0235.noxecrans.UrlUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Menu du grand écran : on colle une URL (vidéo, musique, site) et ça s'affiche. */
public class UrlScreen extends Screen {
    private final BlockPos master;
    private EditBox urlBox;

    public UrlScreen(BlockPos master) {
        super(Component.literal("NØX Écran"));
        this.master = master;
    }

    private String currentUrl() {
        if (minecraft != null && minecraft.level != null
                && minecraft.level.getBlockEntity(master) instanceof ScreenBlockEntity screen) {
            return screen.getUrl();
        }
        return "";
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = height / 2 - 70;

        urlBox = new EditBox(font, cx - 150, y, 300, 20, Component.literal("URL"));
        urlBox.setMaxLength(2048);
        urlBox.setHint(Component.literal("Colle l'URL d'une vidéo, d'une musique, d'un site..."));
        urlBox.setValue(currentUrl());
        addRenderableWidget(urlBox);
        setInitialFocus(urlBox);

        addRenderableWidget(Button.builder(Component.literal("Afficher"), b -> send(urlBox.getValue()))
                .bounds(cx - 150, y + 26, 147, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Éteindre"), b -> send(""))
                .bounds(cx + 3, y + 26, 147, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Google"), b -> send("https://www.google.com"))
                .bounds(cx - 150, y + 50, 97, 20).build());
        addRenderableWidget(Button.builder(Component.literal("YouTube"), b -> send("https://www.youtube.com"))
                .bounds(cx - 49, y + 50, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Kick"), b -> send("https://kick.com/math-0235"))
                .bounds(cx + 53, y + 50, 97, 20).build());

        // Bibliothèque : mes musiques, films et séries
        addRenderableWidget(Button.builder(Component.literal("§dMes musiques"), b -> library("musiques"))
                .bounds(cx - 150, y + 74, 97, 20).build());
        addRenderableWidget(Button.builder(Component.literal("§dMes films"), b -> library("films"))
                .bounds(cx - 49, y + 74, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("§dMes séries"), b -> library("series"))
                .bounds(cx + 53, y + 74, 97, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Contrôler l'écran (souris + clavier)"), b -> {
            BrowserManager.Entry e = BrowserManager.get(master);
            if (e != null && minecraft != null) minecraft.setScreen(BrowserScreen.shared(e));
        }).bounds(cx - 150, y + 98, 300, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Pause / Lecture"), b -> js(BrowserManager.JS_PAUSE))
                .bounds(cx - 150, y + 122, 147, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Vidéo en plein écran"), b -> js(BrowserManager.JS_PLEIN_ECRAN))
                .bounds(cx + 3, y + 122, 147, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Volume -"),
                b -> BrowserManager.setVolume(master, BrowserManager.getVolume(master) - 0.1f))
                .bounds(cx - 150, y + 146, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Volume +"),
                b -> BrowserManager.setVolume(master, BrowserManager.getVolume(master) + 0.1f))
                .bounds(cx + 60, y + 146, 90, 20).build());
    }

    private void library(String kind) {
        String url = Library.page(kind);
        if (!url.isEmpty()) send(url);
    }

    private void js(String code) {
        BrowserManager.Entry e = BrowserManager.get(master);
        if (e != null) BrowserManager.runJs(e.browser, code);
    }

    private void send(String raw) {
        String url = UrlUtil.normalize(raw);
        ClientPlayNetworking.send(new SetUrlPayload(master, url));
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == 257 || keyCode == 335) && urlBox.isFocused()) { // Entrée
            send(urlBox.getValue());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int cx = width / 2;
        int y = height / 2 - 70;
        g.drawCenteredString(font, "§lNØX Écran§r  §7— fait par math_0235", cx, y - 28, 0xFFFFFF);
        g.drawCenteredString(font, "§7Vidéo, musique, site web, ou un mot pour chercher sur Google", cx, y - 14, 0xFFFFFF);
        g.drawCenteredString(font, "Volume : " + Math.round(BrowserManager.getVolume(master) * 100) + " %", cx, y + 152, 0xFFFFFF);
        g.drawCenteredString(font, "§7Astuce : clic droit sur l'écran = cliquer dessus • accroupi + clic droit = ce menu", cx, y + 172, 0xFFFFFF);
        if (!MCEF.isInitialized()) {
            g.drawCenteredString(font, "§eLe navigateur MCEF se prépare... (1re fois : téléchargement)", cx, y + 186, 0xFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
