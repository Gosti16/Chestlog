package dev.chestlog;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.chestlog.network.LogS2C;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Speichert pro Truhe die letzten 10 Entnahmen.
 * Die Daten liegen in einer JSON-Datei (chestlog-data.json im Server-Ordner) und werden beim
 * Serverstart geladen, regelmäßig sowie beim Beenden gespeichert.
 */
public final class ChestLogState {
    public static final int MAX_ENTRIES = 10;

    private static final ChestLogState INSTANCE = new ChestLogState();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type STORED_TYPE = new TypeToken<Map<String, List<Stored>>>() {}.getType();

    public static ChestLogState get() {
        return INSTANCE;
    }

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

    /** Dateiformat. */
    private static class Stored {
        String uuid;
        String name;
        long time;
        Map<String, Integer> items = new LinkedHashMap<>();
    }

    private final Map<String, LinkedList<Entry>> logs = new HashMap<>();
    private Path file;
    private boolean dirty;

    private ChestLogState() {}

    /**
     * Trägt eine Entnahme ein. Solange ein Spieler dieselbe Truhe geöffnet hat, wird
     * sein Eintrag fortgeschrieben (eine "Sitzung" = ein Eintrag).
     * delta: positiv = entnommen, negativ = zurückgelegt.
     */
    public synchronized Entry record(String key, Entry current, UUID playerId, String playerName,
                                     Map<String, Integer> delta) {
        LinkedList<Entry> list = logs.computeIfAbsent(key, k -> new LinkedList<>());

        Entry e = (current != null && list.remove(current))
                ? current
                : new Entry(playerId, playerName);
        e.time = System.currentTimeMillis();

        for (Map.Entry<String, Integer> d : delta.entrySet()) {
            int next = e.items.getOrDefault(d.getKey(), 0) + d.getValue();
            if (next > 0) e.items.put(d.getKey(), next);
            else e.items.remove(d.getKey());
        }

        if (!e.items.isEmpty()) list.addFirst(e);
        while (list.size() > MAX_ENTRIES) list.removeLast();

        dirty = true;
        return e.items.isEmpty() ? null : e;
    }

    public synchronized void remove(String key) {
        if (logs.remove(key) != null) dirty = true;
    }

    /** Neueste zuerst. */
    public synchronized List<LogS2C.LogEntry> snapshot(String key) {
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

    public synchronized void load(Path path) {
        this.file = path;
        logs.clear();
        dirty = false;
        if (!Files.exists(path)) return;

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Map<String, List<Stored>> stored = GSON.fromJson(reader, STORED_TYPE);
            if (stored == null) return;
            for (Map.Entry<String, List<Stored>> chest : stored.entrySet()) {
                LinkedList<Entry> entries = new LinkedList<>();
                for (Stored s : chest.getValue()) {
                    Entry e = new Entry(UUID.fromString(s.uuid), s.name);
                    e.time = s.time;
                    if (s.items != null) e.items.putAll(s.items);
                    entries.add(e);
                }
                logs.put(chest.getKey(), entries);
            }
        } catch (Exception ex) {
            System.err.println("[chestlog] Konnte " + path + " nicht lesen: " + ex);
        }
    }

    public synchronized void saveIfDirty() {
        if (!dirty || file == null) return;

        Map<String, List<Stored>> stored = new HashMap<>();
        for (Map.Entry<String, LinkedList<Entry>> chest : logs.entrySet()) {
            List<Stored> list = new ArrayList<>();
            for (Entry e : chest.getValue()) {
                Stored s = new Stored();
                s.uuid = e.playerId.toString();
                s.name = e.playerName;
                s.time = e.time;
                s.items = new LinkedHashMap<>(e.items);
                list.add(s);
            }
            stored.put(chest.getKey(), list);
        }

        try {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(stored, STORED_TYPE, writer);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException ex) {
            System.err.println("[chestlog] Konnte " + file + " nicht speichern: " + ex);
        }
    }
}
