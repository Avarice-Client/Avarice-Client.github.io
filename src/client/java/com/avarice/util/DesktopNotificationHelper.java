package com.avarice.util;

import javax.imageio.ImageIO;
import java.awt.AWTException;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Locale;

public final class DesktopNotificationHelper {

    private static TrayIcon trayIcon;
    private static boolean trayInitialized = false;

    private DesktopNotificationHelper() {
    }

    public static void send(String title, String message) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

        try {
            if (os.contains("win")) {
                sendWindowsNotification(title, message);
                return;
            }

            if (os.contains("mac")) {
                sendMacNotification(title, message);
                return;
            }

            if (os.contains("linux")) {
                sendLinuxNotification(title, message);
                return;
            }

            sendTrayNotification(title, message);
        } catch (Exception e) {
            LogUtils.warn("Failed to send desktop notification.", e);
        }
    }

    private static void sendWindowsNotification(String title, String message) throws IOException {
        String script = String.format(
                Locale.ROOT,
                "$notify = New-Object -ComObject WScript.Shell; " +
                        "$notify.Popup('%s', 5, '%s', 0x30)",
                escapePowerShell(message),
                escapePowerShell(title)
        );

        new ProcessBuilder(
                "powershell",
                "-NoProfile",
                "-ExecutionPolicy", "Bypass",
                "-Command",
                script
        ).start();
    }

    private static void sendTrayNotification(String title, String message) throws AWTException, IOException {
        if (!SystemTray.isSupported()) {
            return;
        }

        if (!trayInitialized) {
            trayInitialized = true;
            SystemTray tray = SystemTray.getSystemTray();
            Image image = loadTrayImage();
            trayIcon = new TrayIcon(image, "Avarice Client");
            trayIcon.setImageAutoSize(true);
            tray.add(trayIcon);
        }

        if (trayIcon != null) {
            trayIcon.displayMessage(title, message, TrayIcon.MessageType.WARNING);
        }
    }

    private static Image loadTrayImage() throws IOException {
        var resource = DesktopNotificationHelper.class.getResource("/assets/avarice/icon.png");
        if (resource != null) {
            return ImageIO.read(resource);
        }

        BufferedImage fallback = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = fallback.createGraphics();
        graphics.fillRect(0, 0, 16, 16);
        graphics.dispose();
        return fallback;
    }

    private static void sendMacNotification(String title, String message) throws IOException {
        new ProcessBuilder(
                "osascript",
                "-e",
                "display notification \"" + escape(message) + "\" with title \"" + escape(title) + "\""
        ).start();
    }

    private static void sendLinuxNotification(String title, String message) throws IOException {
        new ProcessBuilder("notify-send", title, message).start();
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String escapePowerShell(String text) {
        return text.replace("'", "''");
    }
}
