package com.math0235.noxecrans.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** F8 : donner des ordres à LUX (boutons ou texte libre). */
public class LuxScreen extends Screen {
    private EditBox box;

    public LuxScreen() {
        super(Component.literal("LUX"));
    }

    @Override
    protected void init() {
        int cx = width / 2, y = height / 2 - 86;
        String[][] b = {{"Viens", "viens"}, {"Suis-moi", "suis"}, {"Assis", "assis"}, {"Regarde un film", "film"},
                {"Change de chaîne", "chaine"}, {"Pause télé", "pause"}, {"Musique", "musique"}, {"Danse", "danse"},
                {"Saute", "saute"}, {"Protège-moi", "defend"}, {"Reste calme", "paix"}, {"§cAu revoir", "partir"}};
        for (int i = 0; i < b.length; i++) {
            String c = b[i][1], label = b[i][0];
            int col = i % 3, row = i / 3;
            addRenderableWidget(Button.builder(Component.literal(label), x -> {
                        LuxClient.reply(switch (c) {
                            case "viens" -> "J'arrive !"; case "suis" -> "Je te suis partout."; case "assis" -> "Ok, je t'attends ici.";
                            case "film" -> "Allez, on se met un film !"; case "chaine" -> "Je change !"; case "pause" -> "Pause.";
                            case "musique" -> "Un peu de musique !"; case "danse" -> "Regarde-moi danser !"; case "saute" -> "Hop !";
                            case "defend" -> "Je te protège."; case "paix" -> "D'accord, je reste calme."; default -> "À plus !";
                        }, false);
                        LuxClient.run(c);
                        onClose();
                    })
                    .bounds(cx - 150 + col * 102, y + row * 24, 98, 20).build());
        }
        box = new EditBox(font, cx - 150, y + 108, 230, 20, Component.literal("Message"));
        box.setMaxLength(240);
        box.setHint(Component.literal("Écris à LUX (ex : coucou, viens regarder un film)"));
        addRenderableWidget(box);
        addRenderableWidget(Button.builder(Component.literal("Envoyer"), x -> send()).bounds(cx + 84, y + 108, 66, 20).build());
        addRenderableWidget(Button.builder(Component.literal(LuxClient.voix() ? "Voix : oui" : "Voix : non"), x -> {
            LuxClient.setVoix(!LuxClient.voix());
            rebuildWidgets();
        }).bounds(cx - 150, y + 136, 98, 20).build());
        setInitialFocus(box);
    }

    private void send() {
        String t = box.getValue().trim();
        if (t.isEmpty()) return;
        if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal("§7Toi → LUX : §f" + t), false);
        LuxClient.message(t, false);
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == 257 || key == 335) && box.isFocused()) { send(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int cx = width / 2, y = height / 2 - 86;
        g.drawCenteredString(font, "§l§dLUX §r§7— ton compagnon", cx, y - 28, 0xFFFFFF);
        g.drawCenteredString(font, LuxClient.hasAi() ? "§aIA activée" : "§7Sans IA (clé à mettre dans config/noxecrans/lux.properties)", cx, y - 15, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
