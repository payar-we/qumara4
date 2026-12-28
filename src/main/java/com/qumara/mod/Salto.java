package com.qumara.mod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** El cliente avisa de cada pulsacion de salto mientras esta agarrado. */
public record Salto() implements CustomPacketPayload {
    public static final Type<Salto> TYPE = new Type<>(Qumara.id("salto"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Salto> CODEC = StreamCodec.unit(new Salto());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
