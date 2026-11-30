package com.math0235.noxecrans.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.math0235.noxecrans.NoxEcrans;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvent;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lecteur de musique des menus NØX.
 * La liste vient du pack de ressources « NØX Musique » (assets/noxecrans/musiques.json).
 * Tant qu'on est dans les menus (pas dans un monde), c'est ce lecteur qui joue la musique.
 */
public final class NoxMusic {
    private NoxMusic() { }

    public record Track(ResourceLocation sound, String title) { }

    private static final List<Track> TRACKS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static int index = -1;
    private static SoundInstance current;
    private static boolean stopped = false;
    private static int gap = 0;

    public static boolean hasTracks() {
        return !TRACKS.isEmpty();
    }

    /** Vrai quand le lecteur NØX remplace la musique de Minecraft. */
    public static boolean controlling(Minecraft mc) {
        return hasTracks() && mc.level == null;
    }

    public static void reload(ResourceManager rm) {
        stopCurrent();
        TRACKS.clear();
        index = -1;
        rm.getResource(NoxEcrans.id("musiques.json")).ifPresent(res -> {
            try (Reader r = res.openAsReader()) {
                JsonArray arr = JsonParser.parseReader(r).getAsJsonArray();
                for (JsonElement el : arr) {
                    JsonObject o = el.getAsJsonObject();
                    TRACKS.add(new Track(ResourceLocation.parse(o.get("son").getAsString()), o.get("titre").getAsString()));
                }
            } catch (Exception ignored) {
                TRACKS.clear();
            }
        });
    }

    public static void tick(Minecraft mc) {
        if (!hasTracks()) return;
        if (mc.level != null) {
            stopCurrent();
            return;
        }
        if (stopped) return;
        if (current == null || !mc.getSoundManager().isActive(current)) {
            if (current != null) {
                current = null;
                gap = 40; // 2 secondes entre deux musiques
            }
            if (gap > 0) {
                gap--;
                return;
            }
            play(index < 0 ? RANDOM.nextInt(TRACKS.size()) : index + 1);
        }
    }

    public static void play(int i) {
        if (!hasTracks()) return;
        Minecraft mc = Minecraft.getInstance();
        stopCurrent();
        mc.getMusicManager().stopPlaying();
        int n = TRACKS.size();
        index = ((i % n) + n) % n;
        current = SimpleSoundInstance.forMusic(SoundEvent.createVariableRangeEvent(TRACKS.get(index).sound()));
        mc.getSoundManager().play(current);
        stopped = false;
        gap = 0;
    }

    public static void next() {
        play(index + 1);
    }

    public static void previous() {
        play(index - 1);
    }

    public static void toggle() {
        if (stopped || current == null) {
            stopped = false;
            play(Math.max(index, 0));
        } else {
            stopCurrent();
            stopped = true;
        }
    }

    public static boolean isStopped() {
        return stopped;
    }

    public static String title() {
        if (!hasTracks() || index < 0) return "";
        return TRACKS.get(index).title();
    }

    public static String position() {
        if (!hasTracks() || index < 0) return "";
        return (index + 1) + "/" + TRACKS.size();
    }

    private static void stopCurrent() {
        if (current != null) {
            Minecraft.getInstance().getSoundManager().stop(current);
            current = null;
        }
    }
}
