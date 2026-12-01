package com.math0235.noxecrans.creature;

import com.math0235.noxecrans.NoxEcrans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> serveur : un ordre pour LUX (invoque, assis, suis, film, danse...). */
public record LuxPayload(String cmd) implements CustomPacketPayload {
    public static final Type<LuxPayload> TYPE = new Type<>(NoxEcrans.id("lux"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LuxPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, LuxPayload::cmd, LuxPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
