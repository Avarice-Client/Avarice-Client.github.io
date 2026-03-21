package com.avarice.util;

import com.avarice.handler.MacroHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

public final class LogUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger("Avarice");

    private LogUtils() {
    }

    public static void info(String message) {
        LOGGER.info(message);
    }

    public static void warn(String message) {
        LOGGER.warn(message);
    }

    public static void warn(String message, Throwable throwable) {
        LOGGER.warn(message, throwable);
    }

    public static void error(String message) {
        LOGGER.error(message);
    }

    public static void error(String message, Throwable throwable) {
        LOGGER.error(message, throwable);
    }

    public static synchronized void sendLog(Text text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(text, false);
            return;
        }

        LOGGER.info(text.getString());
    }

    public static void sendSuccess(String message) {
        info(message);
        sendChat(message, Formatting.GREEN);
    }

    public static void sendWarning(String message) {
        warn(message);
        sendChat(message, Formatting.YELLOW);
    }

    public static void sendError(String message) {
        error(message);
        sendChat(message, Formatting.RED);
    }

    public static void sendDebug(String message) {
        DebugUtils.log(message);
    }

    public static void sendNotification(String title, String message, float duration) {
        info("Notification [" + title + "] " + message + " (duration=" + duration + "s)");
        sendChat(title + ": " + message, Formatting.AQUA);
    }

    public static void sendNotification(String title, String message) {
        sendNotification(title, message, 5.0f);
    }

    public static void sendFailsafeMessage(String message) {
        sendFailsafeMessage(message, false);
    }

    public static void sendFailsafeMessage(String message, boolean pingAll) {
        if (pingAll) {
            warn("Failsafe triggered for all listeners: " + message);
        } else {
            warn("Failsafe triggered: " + message);
        }
        sendChat(message, Formatting.LIGHT_PURPLE);
    }

    public static String getRuntimeFormat() {
        return MacroHandler.getRuntimeFormatted();
    }

    public static String formatTime(long millis) {
        if (TimeUnit.MILLISECONDS.toHours(millis) > 0) {
            return String.format("%dh %dm %ds",
                    TimeUnit.MILLISECONDS.toHours(millis),
                    TimeUnit.MILLISECONDS.toMinutes(millis) -
                            TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(millis)),
                    TimeUnit.MILLISECONDS.toSeconds(millis) -
                            TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis))
            );
        } else if (TimeUnit.MILLISECONDS.toMinutes(millis) > 0) {
            return String.format("%dm %ds",
                    TimeUnit.MILLISECONDS.toMinutes(millis),
                    TimeUnit.MILLISECONDS.toSeconds(millis) -
                            TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis))
            );
        } else {
            return TimeUnit.MILLISECONDS.toSeconds(millis) + "." +
                    (TimeUnit.MILLISECONDS.toMillis(millis) -
                            TimeUnit.SECONDS.toMillis(TimeUnit.MILLISECONDS.toSeconds(millis))) / 100 + "s";
        }
    }

    public static String capitalize(String message) {
        String[] words = message.split("_|\\s");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (word.isBlank()) {
                continue;
            }

            sb.append(word.substring(0, 1).toUpperCase())
                    .append(word.substring(1).toLowerCase())
                    .append(' ');
        }
        return sb.toString().trim();
    }

    private static void sendChat(String message, Formatting color) {
        sendLog(prefixedText(message, color));
    }

    private static MutableText prefixedText(String message, Formatting color) {
        return Text.literal("Avarice")
                .formatted(Formatting.GOLD, Formatting.BOLD)
                .append(Text.literal(" > ").formatted(Formatting.DARK_GRAY))
                .append(Text.literal(message).formatted(color));
    }
}
