package com.math0235.noxecrans.client;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.math0235.noxecrans.NoxEcrans;
import com.math0235.noxecrans.ScreenBlock;
import com.math0235.noxecrans.ScreenBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Iterator;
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
    }

    private static final Map<BlockPos, Entry> BROWSERS = new HashMap<>();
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
        if (BROWSERS.isEmpty()) return;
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
                BlockState st = be.getBlockState();
                keep = st.getBlock() instanceof ScreenBlock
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
    }
}
