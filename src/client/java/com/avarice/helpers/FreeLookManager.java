package com.avarice.helpers;

import com.avarice.config.AvariceConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

public final class FreeLookManager {

    private static boolean active = false;
    private static float cameraYaw = 0.0f;
    private static float cameraPitch = 0.0f;

    private FreeLookManager() {
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.currentScreen != null || !AvariceConfig.INSTANCE.freeLookEnabled) {
            active = false;
        }
    }

    public static void toggle(MinecraftClient mc) {
        if (mc.player == null || mc.currentScreen != null || !AvariceConfig.INSTANCE.freeLookEnabled) {
            active = false;
            return;
        }

        active = !active;
        if (active) {
            cameraYaw = mc.player.getYaw();
            cameraPitch = mc.player.getPitch();
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static float getCameraYaw() {
        return cameraYaw;
    }

    public static float getCameraPitch() {
        return cameraPitch;
    }

    public static void handleMouseLook(ClientPlayerEntity player, double deltaX, double deltaY) {
        if (!active) {
            player.changeLookDirection(deltaX, deltaY);
            return;
        }

        float oldYaw = player.getYaw();
        float oldPitch = player.getPitch();
        float oldHeadYaw = player.getHeadYaw();
        float oldBodyYaw = player.getBodyYaw();

        player.changeLookDirection(deltaX, deltaY);
        cameraYaw = MathHelper.wrapDegrees(player.getYaw());
        cameraPitch = MathHelper.clamp(player.getPitch(), -90.0f, 90.0f);

        player.setYaw(oldYaw);
        player.setPitch(oldPitch);
        player.setHeadYaw(oldHeadYaw);
        player.setBodyYaw(oldBodyYaw);
    }
}
