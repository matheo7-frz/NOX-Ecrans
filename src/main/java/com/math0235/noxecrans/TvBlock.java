package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;

/**
 * Télé NØX : comme l'écran (plusieurs blocs = grande télé),
 * mais seulement pour tes musiques, films et séries.
 */
public class TvBlock extends ScreenBlock {
    public TvBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void openMenu(BlockPos master) {
        NoxEcrans.openTvGui.accept(master);
    }
}
