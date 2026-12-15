package dev.chestlog.network;

import dev.chestlog.ChestLogMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> Server: "Gib mir das Protokoll der Truhe, die ich gerade offen habe." */
public record RequestLogC2S() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestLogC2S> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ChestLogMod.MOD_ID, "request_log"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestLogC2S> CODEC =
            StreamCodec.unit(new RequestLogC2S());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
