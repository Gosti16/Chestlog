package dev.chestlog.network;

import dev.chestlog.ChestLogMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> Server: "Gib mir das Protokoll der Truhe, die ich gerade offen habe." */
public record RequestLogC2S() implements CustomPayload {
    public static final CustomPayload.Id<RequestLogC2S> ID =
            new CustomPayload.Id<>(Identifier.of(ChestLogMod.MOD_ID, "request_log"));
    public static final PacketCodec<RegistryByteBuf, RequestLogC2S> CODEC =
            PacketCodec.unit(new RequestLogC2S());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
