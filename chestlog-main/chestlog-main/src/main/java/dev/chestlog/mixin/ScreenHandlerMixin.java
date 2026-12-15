package dev.chestlog.mixin;

import dev.chestlog.ChestLogHelper;
import dev.chestlog.ChestLogState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Vergleicht den Truheninhalt vor und nach jedem Slot-Klick des Spielers.
 * Dadurch werden Klick, Shift-Klick, Ziehen, Doppelklick, Zahlentasten usw. erfasst
 * und die Entnahme eindeutig dem klickenden Spieler zugeordnet.
 */
@Mixin(ScreenHandler.class)
public abstract class ScreenHandlerMixin {
    @Unique
    private Map<String, Integer> chestlog$before;
    @Unique
    private ChestLogState.Entry chestlog$current;

    @Inject(method = "onSlotClick", at = @At("HEAD"))
    private void chestlog$head(int slotIndex, int button, SlotActionType actionType,
                               PlayerEntity player, CallbackInfo ci) {
        chestlog$before = null;
        if (!(player instanceof ServerPlayerEntity)) return;
        if (!((Object) this instanceof GenericContainerScreenHandler handler)) return;
        Inventory inv = handler.getInventory();
        if (ChestLogHelper.keyOf(inv) == null) return;
        chestlog$before = ChestLogHelper.count(inv);
    }

    @Inject(method = "onSlotClick", at = @At("RETURN"))
    private void chestlog$return(int slotIndex, int button, SlotActionType actionType,
                                 PlayerEntity player, CallbackInfo ci) {
        Map<String, Integer> before = chestlog$before;
        chestlog$before = null;
        if (before == null || !(player instanceof ServerPlayerEntity serverPlayer)) return;
        if (!((Object) this instanceof GenericContainerScreenHandler handler)) return;

        Inventory inv = handler.getInventory();
        Map<String, Integer> delta = ChestLogHelper.diff(before, ChestLogHelper.count(inv));
        if (delta.isEmpty()) return;

        String key = ChestLogHelper.keyOf(inv);
        if (key == null) return;
        chestlog$current = ChestLogState.get(serverPlayer.server)
                .record(key, chestlog$current, serverPlayer, delta);
    }
}
