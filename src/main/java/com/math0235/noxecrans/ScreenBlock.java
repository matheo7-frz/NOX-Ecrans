package com.math0235.noxecrans;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bloc écran. Plusieurs écrans posés côte à côte (même direction) forment un grand écran.
 * Le bloc en bas à gauche est le « maître » : c'est lui qui garde l'URL et affiche l'image.
 */
public class ScreenBlock extends BaseEntityBlock {
    public static final MapCodec<ScreenBlock> CODEC = simpleCodec(ScreenBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int MAX_SIZE = 32;

    public ScreenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ScreenBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            Direction facing = state.getValue(FACING);
            BlockPos master = findMaster(level, pos, facing);
            // Clic droit = cliquer sur l'écran ; accroupi + clic droit = menu
            boolean clicked = !player.isShiftKeyDown() && hit.getDirection() == facing
                    && NoxEcrans.clickHook.click(master, facing, hit.getLocation());
            if (!clicked) openMenu(master);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Menu ouvert par accroupi + clic droit (la télé a son propre menu). */
    public void openMenu(BlockPos master) {
        NoxEcrans.openScreenGui.accept(master);
    }

    // ---------- Grand écran (multibloc) ----------

    /** Direction « droite » vue par quelqu'un qui regarde l'écran de face. */
    public static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    /** Même type de bloc (écran avec écran, télé avec télé) et même direction. */
    public static boolean isScreen(Level level, BlockPos pos, Direction facing, Block kind) {
        if (!(kind instanceof ScreenBlock)) return false; // bloc cassé : plus d'écran ici
        BlockState s = level.getBlockState(pos);
        return s.getBlock() == kind && s.hasProperty(FACING) && s.getValue(FACING) == facing;
    }

    public static boolean isMaster(Level level, BlockPos pos, Direction facing) {
        Block k = level.getBlockState(pos).getBlock();
        return !isScreen(level, pos.below(), facing, k)
                && !isScreen(level, pos.relative(right(facing).getOpposite()), facing, k);
    }

    public static BlockPos findMaster(Level level, BlockPos pos, Direction facing) {
        Block k = level.getBlockState(pos).getBlock();
        Direction left = right(facing).getOpposite();
        BlockPos p = pos;
        for (int i = 0; i < MAX_SIZE * 2; i++) {
            boolean moved = false;
            if (isScreen(level, p.below(), facing, k)) { p = p.below(); moved = true; }
            if (isScreen(level, p.relative(left), facing, k)) { p = p.relative(left); moved = true; }
            if (!moved) break;
        }
        return p;
    }

    /** Largeur et hauteur (en blocs) du grand écran à partir du bloc maître. */
    public static int[] size(Level level, BlockPos master, Direction facing) {
        Block k = level.getBlockState(master).getBlock();
        Direction r = right(facing);
        int w = 1;
        while (w < MAX_SIZE && isScreen(level, master.relative(r, w), facing, k)) w++;
        int h = 1;
        while (h < MAX_SIZE && isScreen(level, master.above(h), facing, k)) h++;
        return new int[]{w, h};
    }
}
