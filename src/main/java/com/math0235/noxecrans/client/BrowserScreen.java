package com.math0235.noxecrans.client;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.math0235.noxecrans.UrlUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;

/**
 * Navigateur plein écran.
 * - Mode PC : un vrai navigateur avec barre d'adresse (Google au démarrage).
 * - Mode écran partagé : on contrôle le grand écran à la souris et au clavier.
 */
public class BrowserScreen extends Screen {
    private static final int BAR = 24;

    private MCEFBrowser browser;
    private final boolean owned;
    private final String startUrl;
    private final BrowserManager.Entry entry;
    private boolean cinema = false;
    private boolean phone = false;
    private long openedAt = 0;
    private EditBox addressBar;

    // Zone où la page est dessinée (coordonnées de l'interface)
    private int x0, y0, dw, dh;

    private BrowserScreen(MCEFBrowser browser, boolean owned, String startUrl, BrowserManager.Entry entry) {
        super(Component.literal("NØX PC"));
        this.browser = browser;
        this.owned = owned;
        this.startUrl = startUrl;
        this.entry = entry;
    }

    public static BrowserScreen pc(String url) {
        return new BrowserScreen(null, true, url, null);
    }

    /** Téléphone Flux OS : écran vertical au milieu, le jeu reste visible derrière. */
    public static BrowserScreen phone(String url) {
        BrowserScreen s = new BrowserScreen(null, true, url, null);
        s.phone = true;
        return s;
    }

    public static BrowserScreen shared(BrowserManager.Entry entry) {
        return new BrowserScreen(entry.browser, false, null, entry);
    }

    public static BrowserScreen cinema(BrowserManager.Entry entry) {
        BrowserScreen s = new BrowserScreen(entry.browser, false, null, entry);
        s.cinema = true;
        return s;
    }

    private double scale() {
        return minecraft.getWindow().getGuiScale();
    }

    @Override
    protected void init() {
        super.init();
        if (owned && browser == null && MCEF.isInitialized()) {
            browser = MCEF.createBrowser(startUrl, false);
        }

        if (owned && phone) {
            layout();
            int bx = x0 + dw + 10;
            addRenderableWidget(Button.builder(Component.literal("⌂"), b -> { if (browser != null) browser.loadURL(startUrl); })
                    .bounds(bx, y0 + dh / 2 - 34, 22, 20).build());
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { if (browser != null) browser.goBack(); })
                    .bounds(bx, y0 + dh / 2 - 10, 22, 20).build());
            addRenderableWidget(Button.builder(Component.literal("§c✕"), b -> onClose())
                    .bounds(bx, y0 + dh / 2 + 14, 22, 20).build());
            return;
        }
        if (owned) {
            addressBar = new EditBox(font, 76, 2, width - 134, 20, Component.literal("Adresse"));
            addressBar.setMaxLength(2048);
            addressBar.setHint(Component.literal("Tape une adresse ou une recherche..."));
            addressBar.setValue(startUrl);
            addRenderableWidget(addressBar);
            addRenderableWidget(Button.builder(Component.literal("⌂"), b -> { if (browser != null) browser.loadURL(Library.osUri()); })
                    .bounds(2, 2, 22, 20).build());
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { if (browser != null) browser.goBack(); })
                    .bounds(26, 2, 22, 20).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> { if (browser != null) browser.goForward(); })
                    .bounds(50, 2, 22, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Aller"), b -> go())
                    .bounds(width - 54, 2, 52, 20).build());
        }
        layout();
    }

    private void go() {
        if (browser == null || addressBar == null) return;
        String url = UrlUtil.normalize(addressBar.getValue());
        if (!url.isEmpty()) {
            browser.loadURL(url);
            addressBar.setFocused(false);
            setFocused(null);
        }
    }

    private void layout() {
        int availY = cinema ? 0 : BAR;
        int availW = width;
        int availH = height - availY;
        if (openedAt == 0) openedAt = net.minecraft.Util.getMillis();
        if (owned && phone) {
            dh = height - 24;
            dw = Math.round(dh * 9f / 19.5f);
            x0 = (width - dw) / 2;
            y0 = 12;
            if (browser != null && dw > 10 && dh > 10) browser.resize((int) (dw * scale()), (int) (dh * scale()));
        } else if (owned) {
            x0 = 0; y0 = availY; dw = availW; dh = availH;
            if (browser != null && dw > 10 && dh > 10) {
                browser.resize((int) (dw * scale()), (int) (dh * scale()));
            }
        } else {
            // Écran partagé : on garde la forme du grand écran
            float aspect = entry.width / (float) Math.max(1, entry.height);
            dw = availW;
            dh = Math.round(dw / aspect);
            if (dh > availH) { dh = availH; dw = Math.round(dh * aspect); }
            x0 = (width - dw) / 2;
            y0 = availY + (availH - dh) / 2;
        }
    }

    @Override
    public void resize(net.minecraft.client.Minecraft mc, int w, int h) {
        String typed = addressBar != null ? addressBar.getValue() : null;
        super.resize(mc, w, h);
        if (typed != null && addressBar != null) addressBar.setValue(typed);
    }

    // Conversion souris -> pixels du navigateur
    private int bx(double mx) {
        int bw = owned ? (int) (dw * scale()) : entry.width;
        return (int) ((mx - x0) / Math.max(1, dw) * bw);
    }

    private int by(double my) {
        int bh = owned ? (int) (dh * scale()) : entry.height;
        return (int) ((my - y0) / Math.max(1, dh) * bh);
    }

    private boolean inPage(double mx, double my) {
        return mx >= x0 && mx < x0 + dw && my >= y0 && my < y0 + dh;
    }

    private boolean typingInBar() {
        return addressBar != null && addressBar.isFocused();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (!owned && !cinema) {
            g.drawCenteredString(font, "§lNØX Écran§r §7— souris et clavier contrôlent l'écran • Échap pour quitter", width / 2, 8, 0xFFFFFF);
        }
        if (browser == null) {
            g.drawCenteredString(font, "§eLe navigateur MCEF se prépare... réessaie dans un instant.", width / 2, height / 2, 0xFFFFFF);
            return;
        }
        if (phone) {
            // Coque du téléphone
            g.fill(x0 - 7, y0 - 7, x0 + dw + 7, y0 + dh + 7, 0xFF2A2A30);
            g.fill(x0 - 5, y0 - 5, x0 + dw + 5, y0 + dh + 5, 0xFF050507);
            g.fill(x0 + dw + 7, y0 + dh / 4, x0 + dw + 8, y0 + dh / 4 + 30, 0xFF3A3A42);
            g.drawString(font, "§7Échap = ranger", 6, height - 12, 0xFFFFFF);
        }
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, browser.getRenderer().getTextureID());
        Tesselator t = Tesselator.getInstance();
        BufferBuilder buffer = t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buffer.addVertex(x0, y0 + dh, 0).setUv(0f, 1f).setColor(255, 255, 255, 255);
        buffer.addVertex(x0 + dw, y0 + dh, 0).setUv(1f, 1f).setColor(255, 255, 255, 255);
        buffer.addVertex(x0 + dw, y0, 0).setUv(1f, 0f).setColor(255, 255, 255, 255);
        buffer.addVertex(x0, y0, 0).setUv(0f, 0f).setColor(255, 255, 255, 255);
        BufferUploader.drawWithShader(buffer.build());
        RenderSystem.setShaderTexture(0, 0);
        RenderSystem.enableDepthTest();
        if (cinema && net.minecraft.Util.getMillis() - openedAt < 3000) {
            g.drawCenteredString(font, "§7Mode cinéma • Échap pour revenir au jeu", width / 2, 6, 0xFFFFFF);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, cinema ? 0xFF000000 : phone ? 0x88000000 : 0xFF101014);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (browser != null && inPage(mx, my)) {
            if (addressBar != null) addressBar.setFocused(false);
            setFocused(null);
            browser.sendMousePress(bx(mx), by(my), button);
            browser.setFocus(true);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (browser != null) {
            browser.sendMouseRelease(bx(mx), by(my), button);
            browser.setFocus(true);
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        if (browser != null) browser.sendMouseMove(bx(mx), by(my));
        super.mouseMoved(mx, my);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (browser != null && inPage(mx, my)) {
            browser.sendMouseWheel(bx(mx), by(my), scrollY, 0);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // Échap
            onClose();
            return true;
        }
        if (typingInBar()) {
            if (keyCode == 257 || keyCode == 335) { go(); return true; }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (browser != null) {
            browser.sendKeyPress(keyCode, scanCode, modifiers);
            browser.setFocus(true);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (!typingInBar() && browser != null) {
            browser.sendKeyRelease(keyCode, scanCode, modifiers);
            browser.setFocus(true);
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (c == (char) 0) return false;
        if (typingInBar()) return super.charTyped(c, modifiers);
        if (browser != null) {
            browser.sendKeyTyped(c, modifiers);
            browser.setFocus(true);
            return true;
        }
        return super.charTyped(c, modifiers);
    }

    private int ticks = 0;

    @Override
    public void tick() {
        super.tick();
        // Le téléphone reçoit les infos du monde (heure, météo, position, joueurs, chat, photos)
        if (phone && browser != null && ticks++ % 10 == 0) {
            BrowserManager.runJs(browser, "window.noxGame&&noxGame(" + PhoneBridge.gameJson() + ");");
        }
    }

    @Override
    public void onClose() {
        if (owned && browser != null) {
            browser.close();
            browser = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
