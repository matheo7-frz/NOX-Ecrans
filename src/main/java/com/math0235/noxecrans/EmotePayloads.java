package com.math0235.noxecrans;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/** Paquets des emotes : le joueur choisit une emote, le serveur la montre à tout le monde. */
public final class EmotePayloads {
    private EmotePayloads() { }

    /** Client -> serveur : je lance l'emote n° id (-1 = stop). */
    public record Start(int id) implements CustomPacketPayload {
        public static final Type<Start> TYPE = new Type<>(NoxEcrans.id("emote"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Start> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Start::id, Start::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Serveur -> clients : tel joueur fait telle emote. */
    public record Sync(UUID player, int id) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(NoxEcrans.id("emote_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC =
                StreamCodec.composite(UUIDUtil.STREAM_CODEC, Sync::player, ByteBufCodecs.VAR_INT, Sync::id, Sync::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
