package dev.chestlog.network;

import dev.chestlog.ChestLogMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Server -> Client: das Protokoll einer Truhe (neueste Einträge zuerst). */
public record LogS2C(boolean tracked, List<LogEntry> entries) implements CustomPacketPayload {

    public record ItemCount(String itemId, int count) {}

    public record LogEntry(String player, long time, List<ItemCount> items) {}

    public static final CustomPacketPayload.Type<LogS2C> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ChestLogMod.MOD_ID, "log"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LogS2C> CODEC =
            StreamCodec.ofMember(LogS2C::write, LogS2C::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(tracked);
        buf.writeVarInt(entries.size());
        for (LogEntry e : entries) {
            buf.writeUtf(e.player());
            buf.writeLong(e.time());
            buf.writeVarInt(e.items().size());
            for (ItemCount i : e.items()) {
                buf.writeUtf(i.itemId());
                buf.writeVarInt(i.count());
            }
        }
    }

    private static LogS2C read(RegistryFriendlyByteBuf buf) {
        boolean tracked = buf.readBoolean();
        int n = buf.readVarInt();
        List<LogEntry> entries = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String player = buf.readUtf();
            long time = buf.readLong();
            int m = buf.readVarInt();
            List<ItemCount> items = new ArrayList<>(m);
            for (int j = 0; j < m; j++) {
                items.add(new ItemCount(buf.readUtf(), buf.readVarInt()));
            }
            entries.add(new LogEntry(player, time, items));
        }
        return new LogS2C(tracked, entries);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
