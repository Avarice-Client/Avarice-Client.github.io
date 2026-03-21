package com.avarice.util;

import net.fabricmc.loader.api.FabricLoader;

public final class VersionUtils {

    private static final String MOD_ID = "avarice";

    private VersionUtils() {
    }

    public static String getModVersion() {
        return FabricLoader.getInstance()
                .getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    public static String getWindowTitle() {
        return "Avarice Client v" + getModVersion();
    }

    public static String getHudTitle() {
        return "Avarice v" + getModVersion();
    }
}
