package com.avarice.config;

import com.avarice.util.LogUtils;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.BlockPos;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class AvariceConfig {

    public static final AvariceConfig INSTANCE = new AvariceConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("avarice.json");

    /* ===== FARMING ===== */
    public boolean farmingEnabled       = false;
    public int     cropType             = 0;
    public boolean autoKillPests        = true;
    public boolean useMousepad          = false;
    public boolean holdWWhileFarming    = false;
    public boolean ungrabMouse          = false;

    /* ===== REWARP POINT ===== */
    public double rewarpX = 0;
    public double rewarpY = 0;
    public double rewarpZ = 0;
    public boolean hasRewarpPoint = false;

    /* ===== FAILSAFES ===== */
    public boolean rotationCheckFailsafe  = true;
    public boolean teleportCheckFailsafe  = true;
    public double rotationCheckSensitivity = 0.5;
    public double teleportCheckSensitivity = 0.5;
    public int notifySound = 0;
    public boolean sendDesktopNotifications = false;
    public boolean autoMovementReaction = false;
    public boolean sendChatMessagesReaction = false;
    public boolean restartMacroAfterCheck = false;
    public boolean guiOpenFailsafe        = true;
    public boolean bedrockCheckFailsafe   = true;
    public boolean stuckMovementFailsafe  = true;
    public boolean randomPauseFailsafe    = true;

    /* ===== PERFORMANCE ===== */
    public boolean stopRenderCropsWhilePerforming = false;
    public boolean muteGame = false;
    public boolean lowerVideoSettings = false;

    /* ===== MISC ===== */
    public boolean hudEnabled     = true;
    public boolean inventoryOverlayEnabled = false;
    public boolean freeLookEnabled = false;

    /* ===== DEBUG ===== */
    public boolean debugMode = false;
    public int selectedFailsafeTest = 0;

    // -------------------------------------------------------
    // Persistence
    // -------------------------------------------------------

    public void save() {
        try (Writer writer = new FileWriter(CONFIG_PATH.toFile())) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            LogUtils.error("Failed to save config to " + CONFIG_PATH, e);
        }
    }

    public void setRewarpPoint(BlockPos pos) {
        rewarpX = pos.getX();
        rewarpY = pos.getY();
        rewarpZ = pos.getZ();
        hasRewarpPoint = true;
        save();
    }

    public BlockPos getRewarpBlockPos() {
        return new BlockPos((int) rewarpX, (int) rewarpY, (int) rewarpZ);
    }

    public static void load() {
        File file = CONFIG_PATH.toFile();
        if (!file.exists()) {
            INSTANCE.save();
            return;
        }
        try {
            String json = Files.readString(CONFIG_PATH);
            AvariceConfig loaded = GSON.fromJson(json, AvariceConfig.class);
            if (loaded == null) return;

            INSTANCE.farmingEnabled          = loaded.farmingEnabled;
            INSTANCE.cropType                = loaded.cropType;
            INSTANCE.autoKillPests           = loaded.autoKillPests;
            INSTANCE.useMousepad             = loaded.useMousepad;
            INSTANCE.holdWWhileFarming       = loaded.holdWWhileFarming;
            INSTANCE.ungrabMouse             = loaded.ungrabMouse;
            INSTANCE.rewarpX                 = loaded.rewarpX;
            INSTANCE.rewarpY                 = loaded.rewarpY;
            INSTANCE.rewarpZ                 = loaded.rewarpZ;
            INSTANCE.hasRewarpPoint          = loaded.hasRewarpPoint;
            INSTANCE.rotationCheckFailsafe   = loaded.rotationCheckFailsafe;
            INSTANCE.teleportCheckFailsafe   = loaded.teleportCheckFailsafe;
            INSTANCE.rotationCheckSensitivity = json.contains("\"rotationCheckSensitivity\"")
                    ? clampSensitivity(loaded.rotationCheckSensitivity)
                    : 0.5;
            INSTANCE.teleportCheckSensitivity = json.contains("\"teleportCheckSensitivity\"")
                    ? clampSensitivity(loaded.teleportCheckSensitivity)
                    : 0.5;
            INSTANCE.notifySound            = clampChoice(loaded.notifySound, 0, 2);
            INSTANCE.sendDesktopNotifications = loaded.sendDesktopNotifications;
            INSTANCE.autoMovementReaction   = loaded.autoMovementReaction;
            INSTANCE.sendChatMessagesReaction = loaded.sendChatMessagesReaction;
            INSTANCE.restartMacroAfterCheck = loaded.restartMacroAfterCheck;
            INSTANCE.guiOpenFailsafe         = loaded.guiOpenFailsafe;
            INSTANCE.bedrockCheckFailsafe    = loaded.bedrockCheckFailsafe;
            INSTANCE.stuckMovementFailsafe   = loaded.stuckMovementFailsafe;
            INSTANCE.randomPauseFailsafe     = loaded.randomPauseFailsafe;
            INSTANCE.stopRenderCropsWhilePerforming = loaded.stopRenderCropsWhilePerforming;
            INSTANCE.muteGame                = loaded.muteGame;
            INSTANCE.lowerVideoSettings      = loaded.lowerVideoSettings;
            INSTANCE.hudEnabled              = loaded.hudEnabled;
            INSTANCE.inventoryOverlayEnabled = loaded.inventoryOverlayEnabled;
            INSTANCE.freeLookEnabled         = loaded.freeLookEnabled;
            INSTANCE.debugMode               = loaded.debugMode;
            INSTANCE.selectedFailsafeTest    = clampChoice(loaded.selectedFailsafeTest, 0, 5);

            LogUtils.info("Loaded config from " + CONFIG_PATH);
        } catch (IOException | RuntimeException e) {
            LogUtils.error("Failed to load config from " + CONFIG_PATH + ". Keeping defaults.", e);
        }
    }

    private static double clampSensitivity(double value) {
        if (Double.isNaN(value)) {
            return 0.5;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static int clampChoice(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
