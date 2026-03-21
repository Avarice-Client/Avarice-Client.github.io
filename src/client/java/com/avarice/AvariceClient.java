package com.avarice;

import com.avarice.config.AvariceConfig;
import com.avarice.config.AvariceHomeScreen;
import com.avarice.helpers.FreeLookManager;
import com.avarice.handler.MacroHandler;
import com.avarice.util.LogUtils;
import com.avarice.util.VersionUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import com.avarice.keybind.AvariceKeybinds;

public class AvariceClient implements ClientModInitializer {

    private static final String WINDOW_TITLE = VersionUtils.getWindowTitle();

    @Override
    public void onInitializeClient() {
        AvariceConfig.load();
        applyWindowTitle();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            applyWindowTitle();
            if (!(mc.currentScreen instanceof TitleScreen)) return;
            com.avarice.helpers.TitleScreenClickHandler.tick(mc);
        });

        AvariceKeybinds.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (AvariceKeybinds.OPEN_CONFIG_KEY.wasPressed()) {
                MinecraftClient.getInstance().setScreen(new AvariceHomeScreen());
            }

            while (AvariceKeybinds.TOGGLE_MACRO_KEY.wasPressed()) {
                MacroHandler.toggleMacro();
            }

            while (AvariceKeybinds.FREELOOK_KEY.wasPressed()) {
                FreeLookManager.toggle(client);
            }

            MacroHandler.onClientTick();
            FreeLookManager.tick(client);
        });

        com.avarice.hud.HudOverlay.init();
        com.avarice.helpers.RewarpRenderer.init();

        LogUtils.info("Avarice client initialized.");
    }

    private static void applyWindowTitle() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getWindow() != null) {
            client.getWindow().setTitle(WINDOW_TITLE);
        }
    }
}
