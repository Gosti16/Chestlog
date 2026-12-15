package dev.chestlog.client;

import dev.chestlog.network.LogS2C;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.PageTurnWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Das Protokoll-Buch im Look des Vanilla-Buchs (gleiche Textur, Seitenwechsel-Pfeile). */
public class ChestLogBookScreen extends Screen {
    private static final Identifier BOOK_TEXTURE = Identifier.ofVanilla("textures/gui/book.png");
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    private static final int PAGE_W = 192;
    private static final int PAGE_H = 192;
    private static final int TEXT_W = 114;
    private static final int ROW_H = 18;
    private static final int ROWS_PER_PAGE = 5;

    private record Page(String player, long time, List<LogS2C.ItemCount> items, boolean continued, boolean empty) {}

    private final Screen parent;
    private final List<Page> pages = new ArrayList<>();
    private int pageIndex = 0;
    private PageTurnWidget nextButton;
    private PageTurnWidget prevButton;

    public ChestLogBookScreen(Screen parent, List<LogS2C.LogEntry> entries) {
        super(Text.translatable("chestlog.title"));
        this.parent = parent;

        if (entries.isEmpty()) {
            pages.add(new Page("", 0, List.of(), false, true));
        }
        for (LogS2C.LogEntry e : entries) {
            List<LogS2C.ItemCount> items = e.items();
            for (int i = 0; i < Math.max(1, items.size()); i += ROWS_PER_PAGE) {
                pages.add(new Page(e.player(), e.time(),
                        items.subList(i, Math.min(items.size(), i + ROWS_PER_PAGE)), i > 0, false));
            }
        }
    }

    @Override
    protected void init() {
        int left = (this.width - PAGE_W) / 2;
        nextButton = addDrawableChild(new PageTurnWidget(left + 116, 159, true, b -> turn(1), true));
        prevButton = addDrawableChild(new PageTurnWidget(left + 43, 159, false, b -> turn(-1), true));
        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, b -> close())
                .dimensions(this.width / 2 - 100, 196, 200, 20).build());
        updateButtons();
    }

    private void turn(int delta) {
        pageIndex = MathHelper.clamp(pageIndex + delta, 0, pages.size() - 1);
        updateButtons();
    }

    private void updateButtons() {
        nextButton.visible = pageIndex < pages.size() - 1;
        prevButton.visible = pageIndex > 0;
    }

    @Override
    public void close() {
        this.client.setScreen(parent); // zurück zur Truhe
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            turn(1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            turn(-1);
            return true;
        }
        if (this.client.options.inventoryKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        int left = (this.width - PAGE_W) / 2;
        context.drawTexture(BOOK_TEXTURE, left, 2, 0, 0, PAGE_W, PAGE_H);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int left = (this.width - PAGE_W) / 2;
        int x = left + 36;
        int y = 32;
        Page page = pages.get(pageIndex);

        // "Seite x von y" oben rechts, wie im Vanilla-Buch
        Text indicator = Text.translatable("chestlog.page", pageIndex + 1, pages.size());
        int indicatorWidth = this.textRenderer.getWidth(indicator);
        context.drawText(this.textRenderer, indicator, left - indicatorWidth + PAGE_W - 44, 18, 0x000000, false);

        if (page.empty()) {
            int ty = y;
            for (OrderedText line : this.textRenderer.wrapLines(Text.translatable("chestlog.empty"), TEXT_W)) {
                context.drawText(this.textRenderer, line, x, ty, 0x000000, false);
                ty += 9;
            }
            return;
        }

        // Kopf: Spielername (fett) und Datum
        Text name = Text.literal(page.player()).formatted(Formatting.BOLD);
        context.drawText(this.textRenderer, name, x, y, 0x000000, false);

        String date = DATE.format(Instant.ofEpochMilli(page.time()));
        Text dateLine = page.continued()
                ? Text.literal(date + " ").append(Text.translatable("chestlog.continued"))
                : Text.literal(date);
        context.drawText(this.textRenderer, dateLine, x, y + 11, 0x555555, false);

        // Items: Icon + "Anzahl× Name"
        ItemStack hovered = null;
        int rowY = y + 30;
        for (LogS2C.ItemCount ic : page.items()) {
            ItemStack stack = stackOf(ic.itemId());
            context.drawItem(stack, x, rowY);

            Text line = Text.literal(ic.count() + "× ").append(stack.getName());
            StringVisitable trimmed = this.textRenderer.trimToWidth(line, TEXT_W - 20);
            context.drawText(this.textRenderer, Language.getInstance().reorder(trimmed),
                    x + 20, rowY + 4, 0x000000, false);

            if (mouseX >= x && mouseX <= x + TEXT_W && mouseY >= rowY && mouseY < rowY + ROW_H - 2) {
                hovered = stack;
            }
            rowY += ROW_H;
        }

        if (hovered != null && !hovered.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, hovered, mouseX, mouseY);
        }
    }

    private static ItemStack stackOf(String id) {
        Identifier identifier = Identifier.tryParse(id);
        Item item = identifier == null ? Items.AIR : Registries.ITEM.get(identifier);
        return new ItemStack(item);
    }
}
