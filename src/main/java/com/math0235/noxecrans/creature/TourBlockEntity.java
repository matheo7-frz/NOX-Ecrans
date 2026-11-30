package com.math0235.noxecrans.creature;

import com.math0235.noxecrans.NoxEcrans;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sert juste à dessiner la tour gamer en vrai modèle 3D. */
public class TourBlockEntity extends BlockEntity {
    public TourBlockEntity(BlockPos pos, BlockState state) {
        super(NoxEcrans.TOUR_BE, pos, state);
    }
}
