package dev.chestlog.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Kleiner Button mit dem originalen Minecraft-Buch als Icon. */
public class BookButton extends ButtonWidget {
    private final ItemStack icon = new ItemStack(Items.BOOK);

    public BookButton(int x, int y, PressAction onPress) {
        super(x, y, 20, 20, Text.empty(), onPress, DEFAULT_NARRATION_SUPPLIER);
        setTooltip(Tooltip.of(Text.translatable("chestlog.title")));
    }

    @Override
    public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderWidget(context, mouseX, mouseY, delta);
        context.drawItem(icon, getX() + 2, getY() + 2);
    }
}
