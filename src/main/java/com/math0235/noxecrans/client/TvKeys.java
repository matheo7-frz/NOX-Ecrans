package com.math0235.noxecrans.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.lwjgl.glfw.GLFW;

/** Touches clavier/souris de la télécommande (modifiables avec F4). */
public final class TvKeys {
    private TvKeys() { }

    public static final String CAT = "key.categories.noxtele";
    public static KeyMapping PAUSE, RECULER, AVANCER, SUIVANT, PRECEDENT, QUITTER, VOL_PLUS, VOL_MOINS, MENU, CINEMA, REGLAGES;
    public static KeyMapping[] ALL;

    private static KeyMapping k(String id, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.noxecrans.tv_" + id, InputConstants.Type.KEYSYM, key, CAT));
    }

    public static void init() {
        PAUSE = k("pause", GLFW.GLFW_KEY_K);
        RECULER = k("reculer", GLFW.GLFW_KEY_LEFT);
        AVANCER = k("avancer", GLFW.GLFW_KEY_RIGHT);
        SUIVANT = k("suivant", GLFW.GLFW_KEY_UP);
        PRECEDENT = k("precedent", GLFW.GLFW_KEY_DOWN);
        QUITTER = k("quitter", GLFW.GLFW_KEY_BACKSPACE);
        VOL_PLUS = k("vol_plus", GLFW.GLFW_KEY_EQUAL);
        VOL_MOINS = k("vol_moins", GLFW.GLFW_KEY_MINUS);
        MENU = k("menu", GLFW.GLFW_KEY_M);
        CINEMA = k("cinema", GLFW.GLFW_KEY_UNKNOWN);
        REGLAGES = k("reglages", GLFW.GLFW_KEY_F4);
        ALL = new KeyMapping[]{PAUSE, RECULER, AVANCER, SUIVANT, PRECEDENT, QUITTER, VOL_PLUS, VOL_MOINS, MENU, CINEMA, REGLAGES};
        ClientTickEvents.END_CLIENT_TICK.register(TvKeys::tick);
    }

    private static void act(Minecraft mc, String action) {
        BlockPos m = BrowserManager.target(mc);
        if (m != null) BrowserManager.remote(m, null, null, action);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null) {
            for (KeyMapping km : ALL) while (km.consumeClick()) { }
            return;
        }
        while (REGLAGES.consumeClick()) mc.setScreen(new TvKeysScreen(mc.screen));
        while (PAUSE.consumeClick()) act(mc, "pause");
        while (RECULER.consumeClick()) act(mc, "back10");
        while (AVANCER.consumeClick()) act(mc, "fwd10");
        while (SUIVANT.consumeClick()) act(mc, "next");
        while (PRECEDENT.consumeClick()) act(mc, "prev");
        while (QUITTER.consumeClick()) act(mc, "back");
        while (VOL_PLUS.consumeClick() | VOL_MOINS.consumeClick()) { }
        while (CINEMA.consumeClick()) RemoteControl.cinema(mc);
        while (MENU.consumeClick()) {
            BlockPos m = BrowserManager.target(mc);
            if (m != null) mc.setScreen(new TvScreen(m));
        }
        // Volume : on garde la touche enfoncée
        if (VOL_PLUS.isDown() || VOL_MOINS.isDown()) {
            if (mc.player.tickCount % 3 == 0) {
                BlockPos m = BrowserManager.target(mc);
                if (m != null) {
                    float v = BrowserManager.getVolume(m) + (VOL_PLUS.isDown() ? 0.05f : -0.05f);
                    BrowserManager.setVolume(m, Math.max(0f, Math.min(1f, v)));
                    mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "§d♫ Volume de la télé : " + Math.round(BrowserManager.getVolume(m) * 100) + " %"), true);
                }
            }
        }
    }
}
