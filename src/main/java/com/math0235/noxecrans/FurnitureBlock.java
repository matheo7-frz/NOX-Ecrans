package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Meuble NØX : modèle 3D orienté, forme réaliste, et on peut s'asseoir dessus si c'est un siège. */
public class FurnitureBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final VoxelShape[] shapes = new VoxelShape[4];
    private final float seatHeight;

    public FurnitureBlock(Properties properties, VoxelShape northShape, float seatHeight) {
        super(properties);
        this.seatHeight = seatHeight;
        for (Direction d : Direction.Plane.HORIZONTAL) shapes[d.get2DDataValue()] = rotate(northShape, d);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Tourne une forme dessinée face au nord vers une autre direction. */
    public static VoxelShape rotate(VoxelShape shape, Direction to) {
        VoxelShape[] out = {Shapes.empty()};
        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
            double ax1, ax2, az1, az2;
            switch (to) {
                case EAST -> { ax1 = 1 - z2; ax2 = 1 - z1; az1 = x1; az2 = x2; }
                case SOUTH -> { ax1 = 1 - x2; ax2 = 1 - x1; az1 = 1 - z2; az2 = 1 - z1; }
                case WEST -> { ax1 = z1; ax2 = z2; az1 = 1 - x2; az2 = 1 - x1; }
                default -> { ax1 = x1; ax2 = x2; az1 = z1; az2 = z2; }
            }
            out[0] = Shapes.or(out[0], Shapes.box(ax1, y1, az1, ax2, y2, az2));
        });
        return out[0];
    }

    public static VoxelShape box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return Block.box(x1, y1, z1, x2, y2, z2);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).get2DDataValue()];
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (seatHeight < 0) return InteractionResult.PASS;
        if (!level.isClientSide) SeatEntity.sit(level, pos, seatHeight, player, state.getValue(FACING));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
