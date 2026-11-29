package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Garde l'URL affichée par le grand écran (sauvegardée dans le monde). */
public class ScreenBlockEntity extends BlockEntity {
    private String url = "";

    public ScreenBlockEntity(BlockPos pos, BlockState state) {
        super(NoxEcrans.ECRAN_BE, pos, state);
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String newUrl) {
        if (newUrl == null) newUrl = "";
        if (newUrl.length() > 2048) newUrl = newUrl.substring(0, 2048);
        url = newUrl;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("url", url);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        url = tag.getString("url");
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
