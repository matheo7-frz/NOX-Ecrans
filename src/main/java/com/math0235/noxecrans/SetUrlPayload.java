package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paquet envoyé par le joueur pour changer l'URL d'un grand écran. */
public record SetUrlPayload(BlockPos pos, String url) implements CustomPacketPayload {
    public static final Type<SetUrlPayload> TYPE = new Type<>(NoxEcrans.id("set_url"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetUrlPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetUrlPayload::pos,
            ByteBufCodecs.STRING_UTF8, SetUrlPayload::url,
            SetUrlPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
