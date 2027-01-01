package com.snbt.nbt.cmd.network;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SnbtGetPayload(String content, boolean isSnbt) implements CustomPayload {
    public static final CustomPayload.Id<SnbtGetPayload> ID =
            new CustomPayload.Id<>(Identifier.of("snbt-nbt-manager", "snbt_get"));

    public static final PacketCodec<PacketByteBuf, SnbtGetPayload> CODEC =
            PacketCodec.tuple(
                    PacketCodecs.STRING, SnbtGetPayload::content,
                    PacketCodecs.BOOLEAN, SnbtGetPayload::isSnbt,
                    SnbtGetPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}