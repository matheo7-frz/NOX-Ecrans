package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(NoxEcrans.SEAT,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlocks(
                net.minecraft.client.renderer.RenderType.cutout(), NoxEcrans.PC_PORTABLE, NoxEcrans.LAMPE);

        NoxEcrans.openScreenGui = pos -> Minecraft.getInstance().setScreen(new UrlScreen(pos));
        NoxEcrans.openTvGui = pos -> Minecraft.getInstance().setScreen(new TvScreen(pos));
        NoxEcrans.openPc = () -> {
            Library.generateAll();
            Minecraft.getInstance().setScreen(BrowserScreen.pc(Library.osUri()));
        };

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

        // Touche B : emotes
        KeyMapping emotes = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.noxecrans.emotes", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.noxecrans"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (emotes.consumeClick()) if (mc.player != null) mc.setScreen(new EmoteScreen());
            Emotes.tick(mc);
        });
        ClientPlayNetworking.registerGlobalReceiver(com.math0235.noxecrans.EmotePayloads.Sync.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> Emotes.receive(payload.player(), payload.id())));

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
                        String txt = "§d♫ §7" + t;
                        g.drawString(client.font, txt, s.width - client.font.width(txt) - 4, 4, 0xFFFFFFFF, true);
                    }
                });
            }
        });
    }
}
