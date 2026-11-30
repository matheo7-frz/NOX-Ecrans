package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Bloc PC / portable / téléphone : clic droit = démarre NØX OS (ou Flux OS pour le téléphone). Se pose aussi sur la table basse. */
public class PcBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public static final BooleanProperty BAS = BooleanProperty.create("bas");
    /** Hauteur du plateau de la table basse (7,5 px) : l'objet descend de 8,5 px. */
    public static final double DESCENTE = 8.5 / 16.0;

    private final VoxelShape[] shapes = new VoxelShape[8];
    private final boolean phone;

    public PcBlock(Properties properties, VoxelShape northShape) {
        this(properties, northShape, false);
    }

    public PcBlock(Properties properties, VoxelShape northShape, boolean phone) {
        super(properties);
        this.phone = phone;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape s = FurnitureBlock.rotate(northShape, d);
            shapes[d.get2DDataValue()] = s;
            shapes[4 + d.get2DDataValue()] = s.move(0, -DESCENTE, 0);
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BAS, false));
    }

    public static boolean surTable(BlockState below) {
        return below.getBlock() == NoxEcrans.TABLE_BASSE;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (dir == Direction.DOWN) return state.setValue(BAS, surTable(other));
        return state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[(state.getValue(BAS) ? 4 : 0) + state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BAS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(BAS, surTable(context.getLevel().getBlockState(context.getClickedPos().below())));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            if (phone) NoxEcrans.openPhone.run();
            else NoxEcrans.openPc.run();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
