package com.avarice.macro;

import com.avarice.helpers.PerformanceManager;
import net.minecraft.client.MinecraftClient;

public abstract class AbstractMacro {

    protected final MinecraftClient mc = MinecraftClient.getInstance();
    private boolean running = false;

    public final void start() {
        if (running) return;
        running = true;
        PerformanceManager.sync(mc);
        onStart();
    }

    public final void stop() {
        if (!running) return;
        running = false;
        PerformanceManager.sync(mc);
        onStop();
    }

    public final void tick() {
        if (!running) return;
        PerformanceManager.sync(mc);
        onTick();
    }

    public boolean isRunning() {
        return running;
    }

    public boolean supportsRotationFailsafe() {
        return false;
    }

    public float getExpectedYaw() {
        return 0.0f;
    }

    public float getExpectedPitch() {
        return 0.0f;
    }

    public boolean shouldIgnoreTeleportFailsafe() {
        return false;
    }

    public boolean shouldIgnoreRotationFailsafe() {
        return false;
    }

    protected abstract void onStart();
    protected abstract void onTick();
    protected abstract void onStop();
}
