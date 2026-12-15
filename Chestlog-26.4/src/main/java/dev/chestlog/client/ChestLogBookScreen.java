package dev.chestlog.client;

import dev.chestlog.network.LogS2C;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Das Protokoll als echtes Vanilla-Buch (BookViewScreen): gleiche Optik, Seitenwechsel-Pfeile,
 * "Fertig"-Button. Beim Schließen geht es zurück zur Truhe.
 */
public class ChestLogBookScreen extends BookViewScreen {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    /** So viele Item-Zeilen passen sicher auf eine Buchseite (lange Namen brechen um). */
    private static final int ROWS_PER_PAGE = 8;

    private final Screen parent;

    public ChestLogBookScreen(Screen parent, List<LogS2C.LogEntry> entries) {
        super(new BookViewScreen.BookAccess(buildPages(entries)));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent); // zurück zur Truhe
    }

    private static List<Component> buildPages(List<LogS2C.LogEntry> entries) {
        List<Component> pages = new ArrayList<>();

        if (entries.isEmpty()) {
            pages.add(Component.translatable("chestlog.empty"));
            return pages;
        }

        for (LogS2C.LogEntry e : entries) {
            List<LogS2C.ItemCount> items = e.items();
            String date = DATE.format(Instant.ofEpochMilli(e.time()));

            for (int i = 0; i < Math.max(1, items.size()); i += ROWS_PER_PAGE) {
                boolean continued = i > 0;

                MutableComponent page = Component.empty();
                page.append(Component.literal(e.player()).withStyle(ChatFormatting.BOLD));
                page.append(Component.literal("\n"));

                MutableComponent dateLine = Component.literal(date);
                if (continued) {
                    dateLine.append(Component.literal(" ")).append(Component.translatable("chestlog.continued"));
                }
                page.append(dateLine.withStyle(ChatFormatting.DARK_GRAY));
                page.append(Component.literal("\n\n"));

                for (LogS2C.ItemCount ic : items.subList(i, Math.min(items.size(), i + ROWS_PER_PAGE))) {
                    page.append(Component.literal(ic.count() + "× "));
                    page.append(stackOf(ic.itemId()).getHoverName());
                    page.append(Component.literal("\n"));
                }
                pages.add(page);
            }
        }
        return pages;
    }

    private static ItemStack stackOf(String id) {
        Identifier identifier = Identifier.tryParse(id);
        Item item = identifier == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(identifier);
        return new ItemStack(item);
    }
}
