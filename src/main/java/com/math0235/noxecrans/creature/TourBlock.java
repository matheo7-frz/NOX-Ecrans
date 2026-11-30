package com.math0235.noxecrans.creature;

import com.math0235.noxecrans.FurnitureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Tour gamer : un vrai modèle 3D de PC (verre, ventilateurs, carte graphique...). */
public class TourBlock extends FurnitureBlock implements EntityBlock {
    public TourBlock(Properties properties, VoxelShape shape) {
        super(properties, shape, -1);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TourBlockEntity(pos, state);
    }
}
