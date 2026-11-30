package com.math0235.noxecrans.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.math0235.noxecrans.NoxEcrans;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.level.Level;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.Stream;

/**
 * Lien entre le téléphone (Flux OS) et le jeu :
 * heure et météo du monde, position, joueurs en ligne, chat, appareil photo et galerie.
 * Tout reste dans le jeu et dans le dossier noxecrans/photos.
 */
public final class PhoneBridge {
    private PhoneBridge() { }

    private static final Deque<String> CHAT = new ArrayDeque<>();
    private static int photoIn = -1;
    private static boolean hadGui;

    public static void init() {
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, params, time) -> addChat(msg));
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) addChat(msg); });
    }

    private static void addChat(Component c) {
        synchronized (CHAT) {
            CHAT.addLast(c.getString());
            while (CHAT.size() > 40) CHAT.removeFirst();
        }
    }

    public static Path photos() {
        return Library.base().resolve("photos");
    }

    /** Commande envoyée par Flux OS (via le titre de la page). */
    public static void command(String title) {
        Minecraft mc = Minecraft.getInstance();
        String[] p = title.split("\\|", 3);
        if (p.length < 3 || mc.player == null) return;
        String rest = p[2];
        if (rest.equals("photo")) {
            hadGui = mc.options.hideGui;
            mc.setScreen(null);
            mc.options.hideGui = true;
            photoIn = 3;
        } else if (rest.startsWith("msg|")) {
            String[] a = rest.split("\\|", 3);
            if (a.length == 3 && a[1].matches("[A-Za-z0-9_]{1,16}") && !a[2].isBlank()) {
                mc.player.connection.sendCommand("msg " + a[1] + " " + clean(a[2]));
            }
        } else if (rest.startsWith("chat|")) {
            String txt = clean(rest.substring(5));
            if (!txt.isBlank()) mc.player.connection.sendChat(txt);
        } else if (rest.startsWith("del|")) {
            String name = rest.substring(4);
            if (name.matches("photo_[0-9_]+\\.png")) {
                try {
                    Files.deleteIfExists(photos().resolve(name));
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static String clean(String s) {
        s = s.replaceAll("[\\p{Cntrl}§]", "").trim();
        while (s.startsWith("/")) s = s.substring(1);
        return s.length() > 240 ? s.substring(0, 240) : s;
    }

    /** Appelé à chaque tick : prend la photo quand l'écran est libre. */
    public static void tick(Minecraft mc) {
        if (photoIn < 0) return;
        if (photoIn-- > 0) return;
        try {
            NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            String name = "photo_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".png";
            Path dest = photos().resolve(name);
            Util.ioPool().execute(() -> {
                try {
                    Files.createDirectories(photos());
                    img.writeToFile(dest);
                } catch (Exception e) {
                    NoxEcrans.LOGGER.warn("Photo impossible : {}", e.toString());
                } finally {
                    img.close();
                }
            });
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.6f));
        } catch (Exception e) {
            NoxEcrans.LOGGER.warn("Photo impossible : {}", e.toString());
        }
        mc.options.hideGui = hadGui;
        photoIn = -1;
        // Rouvre le téléphone sur la galerie (petit délai pour que la photo soit écrite)
        Util.ioPool().execute(() -> {
            try { Thread.sleep(250); } catch (InterruptedException ignored) { }
            mc.execute(() -> {
                Library.generateAll();
                mc.setScreen(BrowserScreen.phone(Library.fluxUri() + "#galerie"));
            });
        });
    }

    /** Infos du monde envoyées au téléphone (toutes les demi-secondes). */
    public static String gameJson() {
        Minecraft mc = Minecraft.getInstance();
        JsonObject o = new JsonObject();
        if (mc.player == null || mc.level == null) return o.toString();
        Level l = mc.level;
        long dt = l.getDayTime();
        int h = (int) ((dt / 1000 + 6) % 24);
        int m = (int) (dt % 1000 * 60 / 1000);
        o.addProperty("h", h);
        o.addProperty("m", m);
        o.addProperty("jour", dt / 24000 + 1);
        boolean snow = false;
        try {
            snow = l.getBiome(mc.player.blockPosition()).value().coldEnoughToSnow(mc.player.blockPosition());
        } catch (Exception ignored) {
        }
        o.addProperty("meteo", l.isThundering() ? "orage" : l.isRaining() ? (snow ? "neige" : "pluie") : (h >= 20 || h < 6 ? "nuit" : "soleil"));
        String biome = l.getBiome(mc.player.blockPosition()).unwrapKey()
                .map(k -> Component.translatable("biome." + k.location().getNamespace() + "." + k.location().getPath()).getString()).orElse("?");
        o.addProperty("biome", biome);
        String dim = l.dimension().location().getPath();
        o.addProperty("dim", dim.equals("overworld") ? "Surface" : dim.equals("the_nether") ? "Nether" : dim.equals("the_end") ? "End" : dim);
        o.addProperty("x", Math.floor(mc.player.getX()));
        o.addProperty("y", Math.floor(mc.player.getY()));
        o.addProperty("z", Math.floor(mc.player.getZ()));
        o.addProperty("yaw", mc.player.getYRot());
        o.addProperty("vie", mc.player.getHealth());
        o.addProperty("vieMax", mc.player.getMaxHealth());
        o.addProperty("faim", mc.player.getFoodData().getFoodLevel());
        o.addProperty("niveau", mc.player.experienceLevel);
        o.addProperty("moi", mc.player.getGameProfile().getName());
        o.addProperty("serveur", mc.getCurrentServer() != null ? mc.getCurrentServer().name : "Solo");
        JsonArray pl = new JsonArray();
        if (mc.getConnection() != null) {
            for (var info : mc.getConnection().getOnlinePlayers()) {
                String n = info.getProfile().getName();
                if (!n.equals(mc.player.getGameProfile().getName())) pl.add(n);
            }
        }
        o.add("joueurs", pl);
        JsonArray ch = new JsonArray();
        synchronized (CHAT) { CHAT.forEach(ch::add); }
        o.add("chat", ch);
        JsonArray ph = new JsonArray();
        try (Stream<Path> s = Files.list(photos())) {
            List<String> names = new ArrayList<>(s.map(x -> x.getFileName().toString()).filter(n -> n.endsWith(".png")).toList());
            names.sort((a, b) -> b.compareTo(a));
            names.stream().limit(80).forEach(ph::add);
        } catch (Exception ignored) {
        }
        o.add("photos", ph);
        return o.toString();
    }
}
