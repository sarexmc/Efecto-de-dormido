package com.despertar;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Paquete servidor -> cliente: "empieza la secuencia de despertar". No lleva datos. */
public record IniciarPayload() implements CustomPayload {
    public static final CustomPayload.Id<IniciarPayload> ID = new CustomPayload.Id<>(Identifier.of("despertar", "iniciar"));
    public static final PacketCodec<RegistryByteBuf, IniciarPayload> CODEC = PacketCodec.unit(new IniciarPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
