package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

public class NoxEcransClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(NoxEcrans.ECRAN_BE, ScreenRenderer::new);

        NoxEcrans.openScreenGui = pos -> Minecraft.getInstance().setScreen(new UrlScreen(pos));
        NoxEcrans.openTvGui = pos -> Minecraft.getInstance().setScreen(new TvScreen(pos));
        NoxEcrans.openPc = () -> Minecraft.getInstance().setScreen(BrowserScreen.pc("https://www.google.com"));

        NoxEcrans.clickHook = BrowserManager::click;
        Library.init();
        ClientTickEvents.END_CLIENT_TICK.register(BrowserManager::tick);
        ClientTickEvents.END_CLIENT_TICK.register(NoxMusic::tick);

        // Touche V : mode cinéma
        KeyMapping cinema = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.noxecrans.cinema", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.noxecrans"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (cinema.consumeClick()) RemoteControl.cinema(mc);
        });

        // Liste des musiques (pack de ressources « NØX Musique »)
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return NoxEcrans.id("musiques");
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                NoxMusic.reload(manager);
                Library.copyPackMusic(manager);
            }
        });

        // Nom de la musique en bas des autres menus (réglages, solo, multijoueur...)
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (client.level == null && !(screen instanceof NoxTitleScreen)) {
                ScreenEvents.afterRender(screen).register((s, g, mx, my, pt) -> {
                    String t = NoxMusic.title();
                    if (!t.isEmpty() && !NoxMusic.isStopped()) {
                        g.drawString(client.font, "§d♫ §7" + t, 4, s.height - 11, 0xFFFFFFFF, true);
                    }
                });
            }
        });
    }
}
