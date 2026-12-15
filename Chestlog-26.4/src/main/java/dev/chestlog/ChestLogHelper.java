package dev.chestlog;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ChestLogHelper {
    /**
     * Die beiden Kisten-Hälften einer Doppeltruhe stecken in zwei Feldern von CompoundContainer.
     * Wir suchen sie über den Feldtyp statt über den Feldnamen, damit das auch bei
     * Umbenennungen funktioniert.
     */
    private static final List<Field> COMPOUND_FIELDS = findCompoundFields();

    private ChestLogHelper() {}

    private static List<Field> findCompoundFields() {
        List<Field> out = new ArrayList<>();
        for (Field f : CompoundContainer.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && Container.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                out.add(f);
            }
        }
        return out;
    }

    public static String key(Level level, BlockPos pos) {
        return level.dimension() + "|" + pos.asLong();
    }

    /**
     * Eindeutiger Schlüssel einer Truhe/eines Fasses.
     * Bei Doppeltruhen wird immer die kleinere der beiden Positionen verwendet.
     * Gibt null zurück, wenn der Behälter nicht protokolliert wird (Endertruhe, Loren, ...).
     */
    public static String keyOf(Container container) {
        if (container instanceof CompoundContainer) {
            if (COMPOUND_FIELDS.size() < 2) return null;
            try {
                Object a = COMPOUND_FIELDS.get(0).get(container);
                Object b = COMPOUND_FIELDS.get(1).get(container);
                if (a instanceof BlockEntity ba && b instanceof BlockEntity bb
                        && ba.getLevel() != null) {
                    BlockPos pa = ba.getBlockPos();
                    BlockPos pb = bb.getBlockPos();
                    return key(ba.getLevel(), pa.asLong() <= pb.asLong() ? pa : pb);
                }
            } catch (IllegalAccessException e) {
                return null;
            }
            return null;
        }
        if (container instanceof BlockEntity be && be.getLevel() != null) {
            return key(be.getLevel(), be.getBlockPos());
        }
        return null;
    }

    /** Zählt alle Items im Behälter pro Item-Typ. */
    public static Map<String, Integer> count(Container container) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
                map.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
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
