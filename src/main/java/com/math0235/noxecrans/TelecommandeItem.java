package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Télécommande : vise un grand écran jusqu'à 96 blocs.
 * Clic droit = cliquer sur l'écran, accroupi + clic droit = menu de l'écran.
 */
public class TelecommandeItem extends Item {
    public TelecommandeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            HitResult hr = player.pick(96.0, 1.0f, false);
            if (hr.getType() == HitResult.Type.BLOCK && hr instanceof BlockHitResult bhr) {
                BlockState st = level.getBlockState(bhr.getBlockPos());
                if (st.getBlock() instanceof ScreenBlock) {
                    Direction facing = st.getValue(ScreenBlock.FACING);
                    BlockPos master = ScreenBlock.findMaster(level, bhr.getBlockPos(), facing);
                    boolean clicked = !player.isShiftKeyDown() && bhr.getDirection() == facing
                            && NoxEcrans.clickHook.click(master, facing, bhr.getLocation());
                    if (!clicked) ((ScreenBlock) st.getBlock()).openMenu(master);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
