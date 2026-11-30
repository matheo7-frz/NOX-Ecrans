package com.math0235.noxecrans.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** F4 : changer les touches de la télécommande (clavier ou bouton de souris). */
public class TvKeysScreen extends Screen {
    private final Screen parent;
    private KeyMapping waiting;

    public TvKeysScreen(Screen parent) {
        super(Component.literal("Touches de la télécommande"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = Math.max(34, height / 2 - TvKeys.ALL.length * 11 - 10);
        for (int i = 0; i < TvKeys.ALL.length; i++) {
            KeyMapping km = TvKeys.ALL[i];
            int y = top + i * 22;
            Component lbl = waiting == km ? Component.literal("§e> appuie sur une touche <")
                    : km.getTranslatedKeyMessage().copy();
            addRenderableWidget(Button.builder(lbl, b -> { waiting = km; rebuildWidgets(); })
                    .bounds(cx + 10, y, 130, 20).build());
            addRenderableWidget(Button.builder(Component.literal("§c✕"), b -> set(km, InputConstants.UNKNOWN))
                    .bounds(cx + 144, y, 20, 20).build());
        }
        int by = top + TvKeys.ALL.length * 22 + 8;
        addRenderableWidget(Button.builder(Component.literal("Tout remettre par défaut"), b -> {
            for (KeyMapping km : TvKeys.ALL) km.setKey(km.getDefaultKey());
            save();
        }).bounds(cx - 160, by, 155, 20).build());
        addRenderableWidget(Button.builder(Component.literal("§aTerminé"), b -> onClose())
                .bounds(cx + 5, by, 155, 20).build());
    }

    private void set(KeyMapping km, InputConstants.Key key) {
        km.setKey(key);
        waiting = null;
        save();
    }

    private void save() {
        KeyMapping.resetMapping();
        minecraft.options.save();
        rebuildWidgets();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waiting != null) {
            set(waiting, keyCode == 256 ? InputConstants.UNKNOWN : InputConstants.getKey(keyCode, scanCode));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (waiting != null && button > 0) {
            set(waiting, InputConstants.Type.MOUSE.getOrCreate(button));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int cx = width / 2;
        int top = Math.max(34, height / 2 - TvKeys.ALL.length * 11 - 10);
        g.drawCenteredString(font, "§l§5TÉLÉCOMMANDE NØX§r §7— tes touches", cx, top - 26, 0xFFFFFF);
        g.drawCenteredString(font, "§7Clique sur une touche puis appuie sur la nouvelle (clavier, ou bouton de souris)", cx, top - 14, 0xFFFFFF);
        for (int i = 0; i < TvKeys.ALL.length; i++) {
            String name = Component.translatable(TvKeys.ALL[i].getName()).getString();
            g.drawString(font, name, cx - 160, top + i * 22 + 6, 0xFFFFFF);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
