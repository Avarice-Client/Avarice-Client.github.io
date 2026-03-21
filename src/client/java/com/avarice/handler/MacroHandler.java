package com.avarice.handler;

import com.avarice.config.AvariceConfig;
import com.avarice.failsafe.FailsafeEffects;
import com.avarice.failsafe.FailsafeManager;
import com.avarice.macro.AbstractMacro;
import com.avarice.macro.impl.MelonKingdeMacro;
import com.avarice.macro.impl.SShapeMacro;
import com.avarice.util.DebugUtils;
import com.avarice.util.LogUtils;
import net.minecraft.client.MinecraftClient;

public class MacroHandler {

    public static final String[] FAILSAFE_TEST_TYPES = {
            "Rotation Check",
            "Teleport Check",
            "GUI Open Check",
            "Bedrock Check",
            "Stuck Movement",
            "Random Pause"
    };

    private static AbstractMacro activeMacro;
    private static long macroStartTime = 0;

    public static void toggleMacro() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            LogUtils.warn("Ignored macro toggle because no player is available.");
            return;
        }

        if (activeMacro != null && activeMacro.isRunning()) {
            stopActiveMacro(null, false);
            return;
        }

        if (!AvariceConfig.INSTANCE.farmingEnabled) {
            LogUtils.sendWarning("Enable the farming macro in config before starting it.");
            return;
        }

        int cropType = AvariceConfig.INSTANCE.cropType;

        if (cropType == 0) {
            activeMacro = new SShapeMacro();
        } else if (cropType == 1) {
            activeMacro = new MelonKingdeMacro();
        } else {
            LogUtils.sendWarning("No macro is implemented for crop type " + cropType + " yet.");
            return;
        }

        macroStartTime = System.currentTimeMillis();
        activeMacro.start();
        FailsafeManager.arm();
        LogUtils.info("Started macro " + activeMacro.getClass().getSimpleName());
    }

    public static void onClientTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        if (activeMacro != null && activeMacro.isRunning()) {
            String failsafeReason = FailsafeManager.tick(activeMacro);
            if (failsafeReason != null) {
                stopActiveMacro(failsafeReason, true);
                return;
            }

            activeMacro.tick();

            if (!activeMacro.isRunning()) {
                activeMacro = null;
                FailsafeManager.reset();
            }
        }
    }

    public static boolean isMacroRunning() {
        return activeMacro != null && activeMacro.isRunning();
    }

    public static String getActiveMacroName() {
        if (activeMacro == null || !activeMacro.isRunning()) return "None";
        return activeMacro.getClass().getSimpleName();
    }

    public static String getRuntimeFormatted() {
        if (!isMacroRunning()) return "00:00:00";
        long elapsed = System.currentTimeMillis() - macroStartTime;
        long h = elapsed / 3600000;
        long m = (elapsed % 3600000) / 60000;
        long s = (elapsed % 60000) / 1000;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    public static String getCurrentStateName() {
        if (activeMacro instanceof SShapeMacro macro) {
            return macro.getStateName();
        }
        if (activeMacro instanceof MelonKingdeMacro macro) {
            return macro.getStateName();
        }
        return "IDLE";
    }

    public static void triggerFailsafeAction(String reason) {
        stopActiveMacro(reason, true);
    }

    public static void triggerFailsafeTest(int selectedType) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            LogUtils.sendWarning("Failsafe tests can only be triggered while you are in a world.");
            return;
        }

        int clampedType = Math.max(0, Math.min(selectedType, FAILSAFE_TEST_TYPES.length - 1));
        String label = FAILSAFE_TEST_TYPES[clampedType];
        DebugUtils.chat("Triggering failsafe test: " + label);
        String reason = switch (clampedType) {
            case 0 -> "Rotation check triggered (manual test). Macro stopped.";
            case 1 -> "Teleport check triggered (manual test). Macro stopped.";
            case 2 -> "GUI open check triggered (manual test). Macro stopped.";
            case 3 -> "Bedrock check triggered (manual test). Macro stopped.";
            case 4 -> "Stuck movement check triggered (manual test). Macro stopped.";
            case 5 -> "Random pause triggered (manual test). Macro stopped.";
            default -> label + " triggered (manual test). Macro stopped.";
        };

        stopActiveMacro(reason, true);
    }

    private static void stopActiveMacro(String reason, boolean failsafeTriggered) {
        if (failsafeTriggered && reason != null && !reason.isBlank()) {
            FailsafeEffects.onFailsafeTriggered(reason);
            LogUtils.sendFailsafeMessage(reason);
        } else if (reason != null && !reason.isBlank()) {
            LogUtils.sendWarning(reason);
        }

        if (activeMacro != null) {
            LogUtils.info("Stopping macro " + activeMacro.getClass().getSimpleName());
            activeMacro.stop();
            activeMacro = null;
        }

        FailsafeManager.reset();
    }
}
