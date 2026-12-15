package dev.chestlog.network;

import dev.chestlog.ChestLogMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Server -> Client: das Protokoll einer Truhe (neueste Einträge zuerst). */
public record LogS2C(boolean tracked, List<LogEntry> entries) implements CustomPayload {

    public record ItemCount(String itemId, int count) {}

    public record LogEntry(String player, long time, List<ItemCount> items) {}

    public static final CustomPayload.Id<LogS2C> ID =
            new CustomPayload.Id<>(Identifier.of(ChestLogMod.MOD_ID, "log"));
    public static final PacketCodec<RegistryByteBuf, LogS2C> CODEC =
            PacketCodec.of(LogS2C::write, LogS2C::read);

    private void write(RegistryByteBuf buf) {
        buf.writeBoolean(tracked);
        buf.writeVarInt(entries.size());
        for (LogEntry e : entries) {
            buf.writeString(e.player());
            buf.writeLong(e.time());
            buf.writeVarInt(e.items().size());
            for (ItemCount i : e.items()) {
                buf.writeString(i.itemId());
                buf.writeVarInt(i.count());
            }
        }
    }

    private static LogS2C read(RegistryByteBuf buf) {
        boolean tracked = buf.readBoolean();
        int n = buf.readVarInt();
        List<LogEntry> entries = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String player = buf.readString();
            long time = buf.readLong();
            int m = buf.readVarInt();
            List<ItemCount> items = new ArrayList<>(m);
            for (int j = 0; j < m; j++) {
                items.add(new ItemCount(buf.readString(), buf.readVarInt()));
            }
            entries.add(new LogEntry(player, time, items));
        }
        return new LogS2C(tracked, entries);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
