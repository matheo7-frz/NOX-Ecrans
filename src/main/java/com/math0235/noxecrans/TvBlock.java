package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Télé NØX : comme l'écran (plusieurs blocs = grande télé),
 * mais seulement pour tes musiques, films et séries.
 */
public class TvBlock extends ScreenBlock {
    private static final VoxelShape[] SHAPES = new VoxelShape[4];
    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            SHAPES[d.get2DDataValue()] = FurnitureBlock.rotate(FurnitureBlock.box(0, 0, 0, 16, 16, 2.5), d);
        }
    }

    public TvBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public void openMenu(BlockPos master) {
        NoxEcrans.openTvGui.accept(master);
    }
}
