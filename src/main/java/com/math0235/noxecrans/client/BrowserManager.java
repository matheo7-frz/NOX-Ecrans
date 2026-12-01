package com.math0235.noxecrans.client;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.math0235.noxecrans.NoxEcrans;
import com.math0235.noxecrans.ScreenBlock;
import com.math0235.noxecrans.ScreenBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Collections;
import java.util.WeakHashMap;
import org.cef.browser.CefBrowser;
import org.cef.handler.CefDisplayHandlerAdapter;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/** Un navigateur par grand écran, créé quand on s'approche et fermé quand on s'éloigne. */
public final class BrowserManager {
    private BrowserManager() { }

    public static final double MAX_DISTANCE = 96.0;

    public static final class Entry {
        public MCEFBrowser browser;
        public String url;
        public ResourceLocation texture;
        public int width;
        public int height;
        public Vec3 center = Vec3.ZERO;
        public int sizeW = 1;
        public int sizeH = 1;
        public float lastVolume = -1f;
    }

    // Volume choisi par le joueur pour chaque écran (0 à 1)
    private static final Map<BlockPos, Float> VOLUMES = new HashMap<>();
    private static int ticks = 0;

    public static float getVolume(BlockPos pos) {
        return VOLUMES.getOrDefault(pos, 1f);
    }

    public static void setVolume(BlockPos pos, float v) {
        VOLUMES.put(pos.immutable(), Mth.clamp(v, 0f, 1f));
        Entry e = BROWSERS.get(pos);
        if (e != null) {
            e.lastVolume = -1f;
            if (Library.isTvUrl(e.url)) runJs(e.browser, "window.noxVol&&noxVol(" + Math.round(Mth.clamp(v, 0f, 1f) * 100) + ");");
        }
    }

    public static void runJs(MCEFBrowser browser, String js) {
        browser.executeJavaScript(js, browser.getURL(), 0);
    }

    public static void setPageVolume(MCEFBrowser browser, float v) {
        runJs(browser, "document.querySelectorAll('video,audio').forEach(function(m){m.volume="
                + String.format(Locale.ROOT, "%.3f", v) + ";});");
    }

    public static final String JS_PAUSE =
            "document.querySelectorAll('video,audio').forEach(function(m){if(m.paused){m.play();}else{m.pause();}});";

    public static final String JS_PLEIN_ECRAN =
            "(function(){var s=document.getElementById('noxfs');if(s){s.remove();return;}"
            + "s=document.createElement('style');s.id='noxfs';"
            + "s.textContent='video{position:fixed!important;top:0!important;left:0!important;width:100vw!important;"
            + "height:100vh!important;z-index:2147483647!important;background:#000!important;object-fit:contain!important}"
            + "body{overflow:hidden!important}';document.head.appendChild(s);})();";

    /** Son 3D : plus on est loin, moins c'est fort (et suit le volume Juke-box du jeu). */
    private static float computeVolume(Minecraft mc, BlockPos pos, Entry e) {
        double d = mc.player.getEyePosition().distanceTo(e.center);
        double range = 24.0 + 4.0 * Math.max(e.sizeW, e.sizeH);
        double f = Mth.clamp(1.0 - Math.max(0.0, d - 3.0) / range, 0.0, 1.0);
        float game = mc.options.getSoundSourceVolume(SoundSource.MASTER)
                * mc.options.getSoundSourceVolume(SoundSource.RECORDS);
        return (float) (f * f) * game * getVolume(pos);
    }

    /** Clic sur l'écran à l'endroit visé dans le monde. */
    public static boolean click(BlockPos master, Direction facing, Vec3 hit) {
        Entry e = BROWSERS.get(master);
        if (e == null || e.width <= 0) return false;
        if (Library.isTvUrl(e.url)) return remote(master, facing, hit, "primary");
        Direction r = ScreenBlock.right(facing);
        double lx = hit.x - master.getX();
        double ly = hit.y - master.getY();
        double lz = hit.z - master.getZ();
        double blx = 0.5 + facing.getStepX() * 0.5 - r.getStepX() * 0.5;
        double blz = 0.5 + facing.getStepZ() * 0.5 - r.getStepZ() * 0.5;
        double along = (lx - blx) * r.getStepX() + (lz - blz) * r.getStepZ();
        double u = along / e.sizeW;
        double v = 1.0 - ly / e.sizeH;
        if (u < 0 || u > 1 || v < 0 || v > 1) return false;
        int px = (int) (u * e.width);
        int py = (int) (v * e.height);
        e.browser.sendMouseMove(px, py);
        e.browser.sendMousePress(px, py, 0);
        e.browser.sendMouseRelease(px, py, 0);
        e.browser.setFocus(true);
        return true;
    }

    private static final Map<BlockPos, Entry> BROWSERS = new HashMap<>();

    // ---------- État de lecture (la page écrit « NOX|playing » dans son titre) ----------
    private static final Map<CefBrowser, Boolean> PLAYING = Collections.synchronizedMap(new WeakHashMap<>());
    private static boolean titleHooked = false;

    private static void hookTitles() {
        if (titleHooked || !MCEF.isInitialized()) return;
        titleHooked = true;
        MCEF.getClient().addDisplayHandler(new CefDisplayHandlerAdapter() {
            @Override
            public void onTitleChange(CefBrowser browser, String title) {
                if (title != null && title.startsWith("NOX|")) PLAYING.put(browser, title.equals("NOX|playing"));
                // Messagerie du PC -> LUX (seulement depuis NØX OS, jamais depuis un site web)
                if (title != null && title.startsWith("NOXCMD|") && browser.getURL() != null
                        && browser.getURL().startsWith(LocalServer.base())) {
                    String[] parts = title.split("\\|", 4);
                    if (parts.length == 4 && parts[2].equals("lux")) {
                        String txt = parts[3];
                        net.minecraft.client.Minecraft.getInstance().execute(() -> LuxClient.message(txt, true));
                    }
                }
            }
        });
    }

    /** Vrai si l'écran est en train de jouer (pages NØX) ou s'il affiche un autre site (YouTube...). */
    private static boolean isPlaying(Entry e) {
        Boolean p = PLAYING.get(e.browser);
        return p != null ? p : !Library.isTvUrl(e.url);
    }

    // ---------- Son du jeu baissé pendant qu'on regarde ----------
    private static float duck = 0f;

    public static float duck() {
        return duck;
    }

    private static void updateDuck(Minecraft mc) {
        float target = 0f;
        for (Entry e : BROWSERS.values()) {
            if (e.lastVolume > 0.05f && isPlaying(e)) target = 1f;
        }
        float old = duck;
        duck += Mth.clamp(target - duck, -0.05f, 0.05f);
        if (Math.abs(duck - old) > 0.0001f) {
            for (SoundSource src : SoundSource.values()) {
                if (src != SoundSource.MASTER) {
                    mc.getSoundManager().updateSourceVolume(src, mc.options.getSoundSourceVolume(src));
                }
            }
            if (duck > 0.5f) mc.getMusicManager().stopPlaying();
        }
    }

    /** Télécommande : "primary" (clic droit), "next", "prev", "back". */
    public static boolean remote(BlockPos master, Direction facing, Vec3 hit, String action) {
        Entry e = BROWSERS.get(master);
        if (e == null) return false;
        if (Library.isTvUrl(e.url)) {
            int px = 0, py = 0;
            if (hit != null) {
                int[] p = pixel(e, master, facing, hit);
                if (p == null) return false;
                px = p[0];
                py = p[1];
            }
            runJs(e.browser, "window.noxRemote&&noxRemote('" + action + "'," + px + "," + py + ");");
            return true;
        }
        if (action.equals("back")) {
            // Sur Netflix, YouTube... : « Quitter » ramène à l'accueil de la télé
            Library.generateAll();
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                    new com.math0235.noxecrans.SetUrlPayload(master, Library.launcherUri()));
            return true;
        }
        if (action.equals("pause")) {
            runJs(e.browser, "(function(){var v=document.querySelector('video');if(v){v.paused?v.play():v.pause();}})();");
            return true;
        }
        if (action.equals("back10") || action.equals("fwd10")) {
            runJs(e.browser, "(function(){var v=document.querySelector('video');if(v)v.currentTime+=" + (action.equals("back10") ? "-10" : "10") + ";})();");
            return true;
        }
        if (action.equals("next")) {
            runJs(e.browser, "(function(){var b=document.querySelector('.ytp-next-button');if(b){b.click();return;}"
                    + "var v=document.querySelector('video');if(v)v.currentTime+=10;})();");
            return true;
        }
        if (action.equals("prev")) {
            runJs(e.browser, "(function(){var v=document.querySelector('video');if(v)v.currentTime-=10;})();");
            return true;
        }
        return false;
    }

    /** Écran visé (jusqu'à 96 blocs) ou le plus proche qui joue. */
    public static BlockPos target(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        var hr = mc.player.pick(96.0, 1.0f, false);
        if (hr instanceof net.minecraft.world.phys.BlockHitResult bhr && hr.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            var st = mc.level.getBlockState(bhr.getBlockPos());
            if (st.getBlock() instanceof ScreenBlock) {
                BlockPos m = ScreenBlock.findMaster(mc.level, bhr.getBlockPos(), st.getValue(ScreenBlock.FACING));
                if (BROWSERS.containsKey(m)) return m;
            }
        }
        BlockPos best = null;
        double bd = 48 * 48;
        for (Map.Entry<BlockPos, Entry> me : BROWSERS.entrySet()) {
            double d = mc.player.getEyePosition().distanceToSqr(me.getValue().center);
            if (d < bd) { bd = d; best = me.getKey(); }
        }
        return best;
    }

    private static int[] pixel(Entry e, BlockPos master, Direction facing, Vec3 hit) {
        Direction r = ScreenBlock.right(facing);
        double lx = hit.x - master.getX();
        double ly = hit.y - master.getY();
        double lz = hit.z - master.getZ();
        double blx = 0.5 + facing.getStepX() * 0.5 - r.getStepX() * 0.5;
        double blz = 0.5 + facing.getStepZ() * 0.5 - r.getStepZ() * 0.5;
        double along = (lx - blx) * r.getStepX() + (lz - blz) * r.getStepZ();
        double u = along / e.sizeW;
        double v = 1.0 - ly / e.sizeH;
        if (u < 0 || u > 1 || v < 0 || v > 1) return null;
        return new int[]{(int) (u * e.width), (int) (v * e.height)};
    }
    private static int counter = 0;

    public static Entry get(BlockPos pos) {
        return BROWSERS.get(pos);
    }

    public static Entry ensure(BlockPos pos, String url, int width, int height) {
        if (url == null || url.isEmpty()) {
            close(pos);
            return null;
        }
        if (!MCEF.isInitialized()) return null;

        Entry e = BROWSERS.get(pos);
        if (e == null) {
            e = new Entry();
            e.url = url;
            e.browser = MCEF.createBrowser(url, false);
            e.texture = NoxEcrans.id("navigateur_" + (counter++));
            Minecraft.getInstance().getTextureManager().register(e.texture, new BrowserTexture(e.browser));
            BROWSERS.put(pos.immutable(), e);
        } else if (!e.url.equals(url)) {
            e.browser.loadURL(url);
            e.url = url;
        }
        if (e.width != width || e.height != height) {
            e.browser.resize(width, height);
            e.width = width;
            e.height = height;
        }
        return e;
    }

    public static void close(BlockPos pos) {
        Entry e = BROWSERS.remove(pos);
        if (e != null) {
            e.browser.close();
            Minecraft.getInstance().getTextureManager().release(e.texture);
        }
    }

    public static void closeAll() {
        for (BlockPos pos : BROWSERS.keySet().toArray(new BlockPos[0])) close(pos);
    }

    public static void tick(Minecraft mc) {
        if (BROWSERS.isEmpty()) {
            if (duck > 0f) updateDuck(mc);
            return;
        }
        if (mc.level == null || mc.player == null) {
            closeAll();
            return;
        }
        Iterator<Map.Entry<BlockPos, Entry>> it = BROWSERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Entry> me = it.next();
            BlockPos pos = me.getKey();
            BlockEntity be = mc.level.getBlockEntity(pos);
            boolean keep = false;
            if (be instanceof ScreenBlockEntity screen && !screen.getUrl().isEmpty()) {
                BlockState st = mc.level.getBlockState(pos);
                keep = st.getBlock() instanceof ScreenBlock && !be.isRemoved()
                        && ScreenBlock.isMaster(mc.level, pos, st.getValue(ScreenBlock.FACING))
                        && mc.player.distanceToSqr(pos.getCenter()) < MAX_DISTANCE * MAX_DISTANCE;
            }
            if (!keep) {
                Entry e = me.getValue();
                it.remove();
                e.browser.close();
                mc.getTextureManager().release(e.texture);
            }
        }

        hookTitles();
        updateDuck(mc);

        // Mise à jour du son toutes les demi-secondes
        ticks++;
        if (ticks % 10 == 0) {
            for (Map.Entry<BlockPos, Entry> me : BROWSERS.entrySet()) {
                Entry e = me.getValue();
                float vol = computeVolume(mc, me.getKey(), e);
                if (Math.abs(vol - e.lastVolume) > 0.01f || ticks % 40 == 0) {
                    setPageVolume(e.browser, vol);
                    e.lastVolume = vol;
                }
            }
        }
    }
}
