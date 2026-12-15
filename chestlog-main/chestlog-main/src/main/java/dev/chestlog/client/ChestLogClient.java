package dev.chestlog.client;

import dev.chestlog.mixin.client.HandledScreenAccessor;
import dev.chestlog.network.LogS2C;
import dev.chestlog.network.RequestLogC2S;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.text.Text;

public class ChestLogClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Server antwortet mit dem Protokoll -> Buch öffnen
        ClientPlayNetworking.registerGlobalReceiver(LogS2C.ID, (payload, context) -> {
            MinecraftClient client = context.client();
            Screen current = client.currentScreen;
            if (!(current instanceof GenericContainerScreen)) return; // Truhe wurde inzwischen geschlossen

            if (!payload.tracked()) {
                if (client.player != null) {
                    client.player.sendMessage(Text.translatable("chestlog.not_tracked"), true);
                }
                return;
            }
            client.setScreen(new ChestLogBookScreen(current, payload.entries()));
        });

        // Buch-Icon rechts neben jedem Truhen-GUI einfügen
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof GenericContainerScreen) {
                HandledScreenAccessor acc = (HandledScreenAccessor) screen;
                int x = acc.chestlog$getX() + acc.chestlog$getBackgroundWidth() + 4;
                int y = acc.chestlog$getY() + 6;
                Screens.getButtons(screen).add(
                        new BookButton(x, y, button -> ClientPlayNetworking.send(new RequestLogC2S())));
            }
        });
    }
}
