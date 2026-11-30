package com.math0235.noxecrans.client;

import com.math0235.noxecrans.ScreenBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Télécommande : clic gauche = suivant ; accroupi + clic gauche = mode cinéma. */
public final class RemoteControl {
    private RemoteControl() { }

    public static void leftClick(Minecraft mc) {
        if (mc.player.isShiftKeyDown()) {
            cinema(mc);
            return;
        }
        BlockPos master = null;
        Direction facing = null;
        HitResult hr = mc.player.pick(96.0, 1.0f, false);
        if (hr.getType() == HitResult.Type.BLOCK && hr instanceof BlockHitResult bhr) {
            BlockState st = mc.level.getBlockState(bhr.getBlockPos());
            if (st.getBlock() instanceof ScreenBlock) {
                facing = st.getValue(ScreenBlock.FACING);
                master = ScreenBlock.findMaster(mc.level, bhr.getBlockPos(), facing);
            }
        }
        if (master == null) master = BrowserManager.target(mc);
        if (master != null) BrowserManager.remote(master, facing, null, "next");
    }

    /** Mode cinéma : la télé en plein écran sur ton écran, sans le viseur. */
    public static void cinema(Minecraft mc) {
        BlockPos m = BrowserManager.target(mc);
        if (m == null) return;
        BrowserManager.Entry e = BrowserManager.get(m);
        if (e != null) mc.setScreen(BrowserScreen.cinema(e));
    }
}
