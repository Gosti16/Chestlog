package dev.chestlog;

import dev.chestlog.network.LogS2C;
import dev.chestlog.network.RequestLogC2S;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.nio.file.Path;
import java.util.List;

public class ChestLogMod implements ModInitializer {
    public static final String MOD_ID = "chestlog";

    private static int ticks = 0;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(RequestLogC2S.TYPE, RequestLogC2S.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LogS2C.TYPE, LogS2C.CODEC);

        // Speicherung: JSON-Datei im Server-Ordner
        Path file = FabricLoader.getInstance().getGameDir().resolve("chestlog-data.json");
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ChestLogState.get().load(file));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> ChestLogState.get().saveIfDirty());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks % 6000 == 0) { // alle 5 Minuten
                ChestLogState.get().saveIfDirty();
            }
        });

        // Client klickt auf den Log-Button -> Server schickt das Protokoll der geöffneten Truhe
        ServerPlayNetworking.registerGlobalReceiver(RequestLogC2S.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            LogS2C answer = new LogS2C(false, List.of());

            if (player.containerMenu instanceof ChestMenu menu) {
                String key = ChestLogHelper.keyOf(menu.getContainer());
                if (key != null) {
                    answer = new LogS2C(true, ChestLogState.get().snapshot(key));
                }
            }
            ServerPlayNetworking.send(player, answer);
        });

        // Wird eine Truhe/Fass abgebaut, wird ihr Protokoll gelöscht
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (level.isClientSide()) return;
            boolean chest = state.getBlock() instanceof ChestBlock;
            if (!chest && !(state.getBlock() instanceof BarrelBlock)) return;

            BlockPos normalized = pos;
            if (chest && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
                if (other.asLong() < pos.asLong()) normalized = other;
            }
            ChestLogState.get().remove(ChestLogHelper.key(level, normalized));
        });
    }
}
