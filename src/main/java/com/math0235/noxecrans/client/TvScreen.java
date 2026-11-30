package com.math0235.noxecrans.client;

import com.cinemamod.mcef.MCEF;
import com.math0235.noxecrans.ScreenBlockEntity;
import com.math0235.noxecrans.SetUrlPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Télécommande de la Télé NØX : musiques, films, séries. */
public class TvScreen extends Screen {
    private final BlockPos master;

    public TvScreen(BlockPos master) {
        super(Component.literal("Télé NØX"));
        this.master = master;
    }

    private boolean isOn() {
        return minecraft != null && minecraft.level != null
                && minecraft.level.getBlockEntity(master) instanceof ScreenBlockEntity s && !s.getUrl().isEmpty();
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = height / 2 - 60;

        addRenderableWidget(Button.builder(Component.literal(isOn() ? "§lAccueil" : "§l§aAllumer la télé"), b -> open(""))
                .bounds(cx - 150, y, 300, 24).build());

        addRenderableWidget(Button.builder(Component.literal("§d♫ Musiques"), b -> open("musiques"))
                .bounds(cx - 150, y + 30, 97, 24).build());
        addRenderableWidget(Button.builder(Component.literal("§d▶ Films"), b -> open("films"))
                .bounds(cx - 49, y + 30, 98, 24).build());
        addRenderableWidget(Button.builder(Component.literal("§d▤ Séries"), b -> open("series"))
                .bounds(cx + 53, y + 30, 97, 24).build());

        // Contrôles du film / de l'épisode
        String[][] ctl = {{"⏮ Préc.", "prev"}, {"⏪ -10 s", "back10"}, {"⏯", "pause"}, {"+10 s ⏩", "fwd10"}, {"Suiv. ⏭", "next"}};
        for (int i = 0; i < ctl.length; i++) {
            String act = ctl[i][1];
            addRenderableWidget(Button.builder(Component.literal(ctl[i][0]), b -> BrowserManager.remote(master, null, null, act))
                    .bounds(cx - 150 + i * 61, y + 60, 58, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("§c✕ Quitter le film"), b -> BrowserManager.remote(master, null, null, "back"))
                .bounds(cx - 150, y + 156, 147, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Plein écran"), b -> js(BrowserManager.JS_PLEIN_ECRAN))
                .bounds(cx + 3, y + 156, 147, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Volume -"),
                b -> BrowserManager.setVolume(master, BrowserManager.getVolume(master) - 0.1f))
                .bounds(cx - 150, y + 84, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Volume +"),
                b -> BrowserManager.setVolume(master, BrowserManager.getVolume(master) + 0.1f))
                .bounds(cx + 60, y + 84, 90, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Contrôler la télé (souris + clavier)"), b -> {
            BrowserManager.Entry e = BrowserManager.get(master);
            if (e != null && minecraft != null) minecraft.setScreen(BrowserScreen.shared(e));
        }).bounds(cx - 150, y + 108, 300, 20).build());

        addRenderableWidget(Button.builder(Component.literal("§cÉteindre"), b -> send(""))
                .bounds(cx - 150, y + 132, 300, 20).build());
    }

    private void open(String page) {
        Library.generateAll();
        String url = page.isEmpty() ? Library.launcherUri() : Library.pageUri(page);
        if (!url.isEmpty()) send(url);
    }

    private void js(String code) {
        BrowserManager.Entry e = BrowserManager.get(master);
        if (e != null) BrowserManager.runJs(e.browser, code);
    }

    private void send(String url) {
        ClientPlayNetworking.send(new SetUrlPayload(master, url));
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int cx = width / 2;
        int y = height / 2 - 60;
        g.drawCenteredString(font, "§l§5TÉLÉ NØX§r  §7— fait par math_0235", cx, y - 30, 0xFFFFFF);
        g.drawCenteredString(font, "§7Tes musiques, tes films et tes séries", cx, y - 16, 0xFFFFFF);
        g.drawCenteredString(font, "Volume : " + Math.round(BrowserManager.getVolume(master) * 100) + " %", cx, y + 90, 0xFFFFFF);
        g.drawCenteredString(font, "§7Télécommande : clic droit = pause ou appuyer sur le bouton visé • clic gauche = épisode suivant", cx, y + 184, 0xFFFFFF);
        g.drawCenteredString(font, "§7Accroupi + clic droit = ce menu • accroupi + clic gauche = mode cinéma", cx, y + 196, 0xFFFFFF);
        if (!MCEF.isInitialized()) {
            g.drawCenteredString(font, "§eLe navigateur MCEF se prépare... (1re fois : téléchargement)", cx, y + 210, 0xFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
