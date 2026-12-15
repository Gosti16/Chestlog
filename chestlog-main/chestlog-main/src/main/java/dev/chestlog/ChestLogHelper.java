package dev.chestlog;

import dev.chestlog.mixin.DoubleInventoryAccessor;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.DoubleInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ChestLogHelper {
    private ChestLogHelper() {}

    public static String key(World world, BlockPos pos) {
        return world.getRegistryKey().getValue() + "|" + pos.asLong();
    }

    /**
     * Eindeutiger Schlüssel einer Truhe/eines Fasses.
     * Bei Doppeltruhen wird immer die kleinere der beiden Positionen verwendet.
     * Gibt null zurück, wenn der Behälter nicht protokolliert wird (Endertruhe, Loren, ...).
     */
    public static String keyOf(Inventory inv) {
        if (inv instanceof DoubleInventory d) {
            DoubleInventoryAccessor acc = (DoubleInventoryAccessor) (Object) d;
            if (acc.chestlog$getFirst() instanceof BlockEntity a
                    && acc.chestlog$getSecond() instanceof BlockEntity b
                    && a.getWorld() != null) {
                BlockPos p = a.getPos().asLong() <= b.getPos().asLong() ? a.getPos() : b.getPos();
                return key(a.getWorld(), p);
            }
            return null;
        }
        if (inv instanceof BlockEntity be && be.getWorld() != null) {
            return key(be.getWorld(), be.getPos());
        }
        return null;
    }

    /** Zählt alle Items im Inventar pro Item-Typ. */
    public static Map<String, Integer> count(Inventory inv) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty()) {
                map.merge(Registries.ITEM.getId(stack.getItem()).toString(), stack.getCount(), Integer::sum);
            }
        }
        return map;
    }

    /** before - after: positiv = entnommen, negativ = hineingelegt. */
    public static Map<String, Integer> diff(Map<String, Integer> before, Map<String, Integer> after) {
        Map<String, Integer> out = new HashMap<>();
        Set<String> keys = new HashSet<>(before.keySet());
        keys.addAll(after.keySet());
        for (String k : keys) {
            int d = before.getOrDefault(k, 0) - after.getOrDefault(k, 0);
            if (d != 0) out.put(k, d);
        }
        return out;
    }
}
