package com.avarice.util;

import com.avarice.config.AvariceConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DebugUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger("Avarice/Debug");

    private static String lastMessage;

    private DebugUtils() {
    }

    public static boolean isEnabled() {
        return AvariceConfig.INSTANCE.debugMode;
    }

    public static void log(String message) {
        if (!isEnabled() || message == null || message.equals(lastMessage)) {
            return;
        }

        LOGGER.debug(message);
        sendChatMessage(message);
        lastMessage = message;
    }

    public static void chat(String message) {
        if (!isEnabled() || message == null) {
            return;
        }

        LOGGER.debug(message);
        sendChatMessage(message);
        lastMessage = message;
    }

    public static void openLogsFolder() {
        Path logsDir = FabricLoader.getInstance().getGameDir().resolve("logs");

        try {
            Files.createDirectories(logsDir);
            Util.getOperatingSystem().open(logsDir.toFile());
            sendChatMessage("Opened logs folder: " + logsDir.getFileName());
        } catch (IOException | UnsupportedOperationException e) {
            LOGGER.warn("Failed to open logs folder {}", logsDir, e);
            sendChatMessage("Failed to open logs folder. Path: " + logsDir);
        }
    }

    private static void sendChatMessage(String message) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(prefixedText(message), false);
        } else {
            LOGGER.info(message);
        }
    }

    private static MutableText prefixedText(String message) {
        return Text.literal("Debug")
                .formatted(Formatting.AQUA, Formatting.BOLD)
                .append(Text.literal(" > ").formatted(Formatting.DARK_GRAY))
                .append(Text.literal(message).formatted(Formatting.GRAY));
    }
}
