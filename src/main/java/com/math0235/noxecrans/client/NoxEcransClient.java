package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class NoxEcransClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(NoxEcrans.ECRAN_BE, ScreenRenderer::new);

        NoxEcrans.openScreenGui = pos -> Minecraft.getInstance().setScreen(new UrlScreen(pos));
        NoxEcrans.openPc = () -> Minecraft.getInstance().setScreen(BrowserScreen.pc("https://www.google.com"));

        NoxEcrans.clickHook = BrowserManager::click;
        ClientTickEvents.END_CLIENT_TICK.register(BrowserManager::tick);
    }
}
