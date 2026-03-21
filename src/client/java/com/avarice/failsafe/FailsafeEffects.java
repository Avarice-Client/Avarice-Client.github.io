package com.avarice.failsafe;

import com.avarice.config.AvariceConfig;
import com.avarice.helpers.PerformanceManager;
import com.avarice.util.DesktopNotificationHelper;
import com.avarice.util.VersionUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class FailsafeEffects {

    private FailsafeEffects() {
    }

    public static void onFailsafeTriggered(String message) {
        ensureFailsafeAlertsAreAudible();
        playNotifySound();

        if (AvariceConfig.INSTANCE.sendDesktopNotifications) {
            DesktopNotificationHelper.send(VersionUtils.getWindowTitle(), message);
        }
    }

    private static void ensureFailsafeAlertsAreAudible() {
        if (!AvariceConfig.INSTANCE.muteGame) {
            return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        AvariceConfig.INSTANCE.muteGame = false;
        AvariceConfig.INSTANCE.save();
        PerformanceManager.sync(mc);
    }

    private static void playNotifySound() {
        SoundEvent sound = switch (AvariceConfig.INSTANCE.notifySound) {
            case 0 -> SoundEvents.BLOCK_ANVIL_LAND;
            case 1 -> SoundEvents.BLOCK_BELL_USE;
            default -> null;
        };

        if (sound == null) {
            return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getSoundManager() == null) {
            return;
        }

        mc.getSoundManager().play(PositionedSoundInstance.master(sound, 1.0f));
    }
}
