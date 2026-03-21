package com.avarice.failsafe;

import com.avarice.config.AvariceConfig;
import com.avarice.macro.AbstractMacro;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

public final class FailsafeManager {

    private static final int STARTUP_GRACE_TICKS = 10;

    private static boolean primed = false;
    private static int startupGraceTicks = 0;

    private static double lastX;
    private static double lastY;
    private static double lastZ;

    private FailsafeManager() {
    }

    public static void arm() {
        primed = false;
        startupGraceTicks = STARTUP_GRACE_TICKS;
    }

    public static void reset() {
        primed = false;
        startupGraceTicks = 0;
    }

    public static String tick(AbstractMacro activeMacro) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (activeMacro == null || mc.player == null || mc.world == null) {
            reset();
            return null;
        }

        if (!primed) {
            captureSnapshot(mc);
            primed = true;
            return null;
        }

        if (startupGraceTicks > 0) {
            startupGraceTicks--;
            captureSnapshot(mc);
            return null;
        }

        if (AvariceConfig.INSTANCE.teleportCheckFailsafe && !activeMacro.shouldIgnoreTeleportFailsafe()) {
            String teleportFailure = checkTeleport(mc);
            if (teleportFailure != null) {
                return teleportFailure;
            }
        } else {
            captureSnapshot(mc);
        }

        if (AvariceConfig.INSTANCE.rotationCheckFailsafe
                && activeMacro.supportsRotationFailsafe()
                && !activeMacro.shouldIgnoreRotationFailsafe()) {
            String rotationFailure = checkRotation(activeMacro, mc);
            if (rotationFailure != null) {
                return rotationFailure;
            }
        }

        captureSnapshot(mc);
        return null;
    }

    private static String checkTeleport(MinecraftClient mc) {
        double deltaX = mc.player.getX() - lastX;
        double deltaY = mc.player.getY() - lastY;
        double deltaZ = mc.player.getZ() - lastZ;

        double horizontalDistance = Math.hypot(deltaX, deltaZ);
        double verticalDistance = Math.abs(deltaY);
        double horizontalThreshold = lerp(4.5, 1.5, AvariceConfig.INSTANCE.teleportCheckSensitivity);
        double verticalThreshold = lerp(2.75, 0.75, AvariceConfig.INSTANCE.teleportCheckSensitivity);

        if (horizontalDistance < horizontalThreshold && verticalDistance < verticalThreshold) {
            return null;
        }

        return String.format(
                Locale.ROOT,
                "Teleport check triggered (horizontal=%.2f/%.2f, vertical=%.2f/%.2f). Macro stopped.",
                horizontalDistance,
                horizontalThreshold,
                verticalDistance,
                verticalThreshold
        );
    }

    private static String checkRotation(AbstractMacro activeMacro, MinecraftClient mc) {
        float expectedYaw = activeMacro.getExpectedYaw();
        float expectedPitch = activeMacro.getExpectedPitch();

        float yawDelta = Math.abs(MathHelper.wrapDegrees(mc.player.getYaw() - expectedYaw));
        float pitchDelta = Math.abs(mc.player.getPitch() - expectedPitch);
        float yawThreshold = (float) lerp(18.0, 6.0, AvariceConfig.INSTANCE.rotationCheckSensitivity);
        float pitchThreshold = (float) lerp(16.0, 4.0, AvariceConfig.INSTANCE.rotationCheckSensitivity);

        if (yawDelta < yawThreshold && pitchDelta < pitchThreshold) {
            return null;
        }

        return String.format(
                Locale.ROOT,
                "Rotation check triggered (yaw=%.1f/%.1f, pitch=%.1f/%.1f). Macro stopped.",
                yawDelta,
                yawThreshold,
                pitchDelta,
                pitchThreshold
        );
    }

    private static void captureSnapshot(MinecraftClient mc) {
        lastX = mc.player.getX();
        lastY = mc.player.getY();
        lastZ = mc.player.getZ();
    }

    private static double lerp(double lowSensitivityValue, double highSensitivityValue, double sensitivity) {
        return lowSensitivityValue + (highSensitivityValue - lowSensitivityValue) * sensitivity;
    }
}
