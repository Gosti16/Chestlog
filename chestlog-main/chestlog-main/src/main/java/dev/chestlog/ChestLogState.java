package dev.chestlog;

import dev.chestlog.network.LogS2C;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;

import java.util.*;

/** Speichert pro Truhe die letzten 10 Entnahmen (wird mit der Welt gespeichert). */
public class ChestLogState extends PersistentState {
    public static final int MAX_ENTRIES = 10;

    private static final PersistentState.Type<ChestLogState> TYPE =
            new PersistentState.Type<>(ChestLogState::new, ChestLogState::fromNbt, null);

    public static class Entry {
        public UUID playerId;
        public String playerName;
        public long time;
        public final LinkedHashMap<String, Integer> items = new LinkedHashMap<>();

        public Entry(UUID playerId, String playerName) {
            this.playerId = playerId;
            this.playerName = playerName;
        }
    }

    private final Map<String, LinkedList<Entry>> logs = new HashMap<>();

    public static ChestLogState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "chestlog");
    }

    /**
     * Trägt eine Entnahme ein. Solange ein Spieler dieselbe Truhe geöffnet hat, wird
     * sein Eintrag fortgeschrieben (eine "Sitzung" = ein Eintrag).
     * delta: positiv = entnommen, negativ = zurückgelegt.
     */
    public Entry record(String key, Entry current, ServerPlayerEntity player, Map<String, Integer> delta) {
        LinkedList<Entry> list = logs.computeIfAbsent(key, k -> new LinkedList<>());

        Entry e = (current != null && list.remove(current))
                ? current
                : new Entry(player.getUuid(), player.getGameProfile().getName());
        e.time = System.currentTimeMillis();

        for (Map.Entry<String, Integer> d : delta.entrySet()) {
            int next = e.items.getOrDefault(d.getKey(), 0) + d.getValue();
            if (next > 0) e.items.put(d.getKey(), next);
            else e.items.remove(d.getKey());
        }

        if (!e.items.isEmpty()) list.addFirst(e);
        while (list.size() > MAX_ENTRIES) list.removeLast();

        markDirty();
        return e.items.isEmpty() ? null : e;
    }

    public void remove(String key) {
        if (logs.remove(key) != null) markDirty();
    }

    /** Neueste zuerst. */
    public List<LogS2C.LogEntry> snapshot(String key) {
        List<LogS2C.LogEntry> out = new ArrayList<>();
        for (Entry e : logs.getOrDefault(key, new LinkedList<>())) {
            List<LogS2C.ItemCount> items = new ArrayList<>();
            e.items.forEach((id, count) -> items.add(new LogS2C.ItemCount(id, count)));
            items.sort((a, b) -> Integer.compare(b.count(), a.count()));
            out.add(new LogS2C.LogEntry(e.playerName, e.time, items));
        }
        return out;
    }

    // ---------- Speichern / Laden ----------

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NbtCompound all = new NbtCompound();
        for (Map.Entry<String, LinkedList<Entry>> chest : logs.entrySet()) {
            NbtList list = new NbtList();
            for (Entry e : chest.getValue()) {
                NbtCompound c = new NbtCompound();
                c.putUuid("Uuid", e.playerId);
                c.putString("Name", e.playerName);
                c.putLong("Time", e.time);
                NbtList items = new NbtList();
                for (Map.Entry<String, Integer> it : e.items.entrySet()) {
                    NbtCompound ic = new NbtCompound();
                    ic.putString("Id", it.getKey());
                    ic.putInt("Count", it.getValue());
                    items.add(ic);
                }
                c.put("Items", items);
                list.add(c);
            }
            all.put(chest.getKey(), list);
        }
        nbt.put("Logs", all);
        return nbt;
    }

    public static ChestLogState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        ChestLogState state = new ChestLogState();
        NbtCompound all = nbt.getCompound("Logs");
        for (String key : all.getKeys()) {
            NbtList list = all.getList(key, NbtElement.COMPOUND_TYPE);
            LinkedList<Entry> entries = new LinkedList<>();
            for (int i = 0; i < list.size(); i++) {
                NbtCompound c = list.getCompound(i);
                Entry e = new Entry(c.getUuid("Uuid"), c.getString("Name"));
                e.time = c.getLong("Time");
                NbtList items = c.getList("Items", NbtElement.COMPOUND_TYPE);
                for (int j = 0; j < items.size(); j++) {
                    NbtCompound ic = items.getCompound(j);
                    e.items.put(ic.getString("Id"), ic.getInt("Count"));
                }
                entries.add(e);
            }
            state.logs.put(key, entries);
        }
        return state;
    }
}
