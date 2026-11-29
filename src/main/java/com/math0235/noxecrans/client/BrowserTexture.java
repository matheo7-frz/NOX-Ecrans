package com.math0235.noxecrans.client;

import com.cinemamod.mcef.MCEFBrowser;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Texture Minecraft qui pointe sur l'image du navigateur Chromium (MCEF).
 * Permet de dessiner une page web sur un bloc comme n'importe quelle texture.
 */
public class BrowserTexture extends AbstractTexture {
    private final MCEFBrowser browser;

    public BrowserTexture(MCEFBrowser browser) {
        this.browser = browser;
    }

    @Override
    public void load(ResourceManager resourceManager) {
        // Rien à charger : l'image vient du navigateur
    }

    @Override
    public int getId() {
        return browser.getRenderer().getTextureID();
    }

    @Override
    public void setFilter(boolean blur, boolean mipmap) {
        super.setFilter(true, false); // image lisse
    }

    @Override
    public void releaseId() {
        // La texture appartient à MCEF : on ne la supprime pas ici
    }

    @Override
    public void close() {
    }
}
