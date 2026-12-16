package dev.chestlog.client;

import dev.chestlog.network.LogS2C;
import dev.chestlog.network.RequestLogC2S;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;

public class ChestLogClient implements ClientModInitializer {
    // Größe des Standard-Truhen-GUIs: 176 breit, 114 + 18 pro Zeile hoch
    private static final int GUI_WIDTH = 176;
    private static final int GUI_BASE_HEIGHT = 114;
    private static final int ROW_HEIGHT = 18;

    @Override
    public void onInitializeClient() {
        // Server antwortet mit dem Protokoll -> Buch öffnen
        ClientPlayNetworking.registerGlobalReceiver(LogS2C.TYPE, (payload, context) -> {
            Minecraft client = context.client();
            Screen current = client.gui.screen();
            if (!(current instanceof AbstractContainerScreen<?> screen)
                    || !(screen.getMenu() instanceof ChestMenu)) {
                return; // Truhe wurde inzwischen geschlossen
            }

            if (!payload.tracked()) {
                if (client.player != null) {
                    client.player.sendSystemMessage(Component.translatable("chestlog.not_tracked"));
                }
                return;
            }
            client.gui.setScreen(new ChestLogBookScreen(current, payload.entries()));
        });

        // "Log"-Button rechts neben jedem Truhen-GUI einfügen
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof AbstractContainerScreen<?> containerScreen
                    && containerScreen.getMenu() instanceof ChestMenu menu) {
                int guiHeight = GUI_BASE_HEIGHT + menu.getRowCount() * ROW_HEIGHT;
                int left = (scaledWidth - GUI_WIDTH) / 2;
                int top = (scaledHeight - guiHeight) / 2;

                Button button = Button.builder(
                                Component.translatable("chestlog.button"),
                                b -> ClientPlayNetworking.send(new RequestLogC2S()))
                        .bounds(left + GUI_WIDTH + 4, top + 6, 40, 20)
                        .build();
                Screens.getWidgets(screen).add(button);
            }
        });
    }
}
