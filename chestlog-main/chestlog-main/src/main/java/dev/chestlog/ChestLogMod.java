package dev.chestlog;

import dev.chestlog.network.LogS2C;
import dev.chestlog.network.RequestLogC2S;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.List;

public class ChestLogMod implements ModInitializer {
    public static final String MOD_ID = "chestlog";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(RequestLogC2S.ID, RequestLogC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(LogS2C.ID, LogS2C.CODEC);

        // Client klickt auf das Buch-Icon -> Server schickt das Protokoll der geöffneten Truhe
        ServerPlayNetworking.registerGlobalReceiver(RequestLogC2S.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            LogS2C answer = new LogS2C(false, List.of());

            if (player.currentScreenHandler instanceof GenericContainerScreenHandler handler) {
                String key = ChestLogHelper.keyOf(handler.getInventory());
                if (key != null) {
                    answer = new LogS2C(true, ChestLogState.get(context.server()).snapshot(key));
                }
            }
            ServerPlayNetworking.send(player, answer);
        });

        // Wird eine Truhe/Fass abgebaut, wird ihr Protokoll gelöscht
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world.isClient() || world.getServer() == null) return;
            if (!(state.getBlock() instanceof ChestBlock) && !(state.getBlock() instanceof BarrelBlock)) return;

            BlockPos normalized = pos;
            if (state.getBlock() instanceof ChestBlock
                    && state.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
                BlockPos other = pos.offset(ChestBlock.getFacing(state));
                if (other.asLong() < pos.asLong()) normalized = other;
            }
            ChestLogState.get(world.getServer()).remove(ChestLogHelper.key(world, normalized));
        });
    }
}
