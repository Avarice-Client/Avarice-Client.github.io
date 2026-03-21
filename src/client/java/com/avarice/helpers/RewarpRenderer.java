package com.avarice.helpers;

import com.avarice.config.AvariceConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class RewarpRenderer {

    private RewarpRenderer() {
    }

    public static void init() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(RewarpRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        if (!AvariceConfig.INSTANCE.hasRewarpPoint) return;
        if (context.matrices() == null || context.consumers() == null) return;

        BlockPos rewarpPos = AvariceConfig.INSTANCE.getRewarpBlockPos();
        MatrixStack matrices = context.matrices();
        Vec3d cameraPos = mc.gameRenderer.getCamera().getPos();
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayer.getLines());

        matrices.push();
        matrices.translate(
                rewarpPos.getX() - cameraPos.x,
                rewarpPos.getY() - cameraPos.y,
                rewarpPos.getZ() - cameraPos.z
        );

        drawOutlinedBlockBox(matrices, buffer, 1f, 0.8f, 0.1f, 1f);
        matrices.pop();
    }

    private static void drawOutlinedBlockBox(MatrixStack matrices, VertexConsumer buffer, float red, float green, float blue, float alpha) {
        MatrixStack.Entry entry = matrices.peek();

        addLine(entry, buffer, 0, 0, 0, 1, 0, 0, red, green, blue, alpha);
        addLine(entry, buffer, 1, 0, 0, 1, 0, 1, red, green, blue, alpha);
        addLine(entry, buffer, 1, 0, 1, 0, 0, 1, red, green, blue, alpha);
        addLine(entry, buffer, 0, 0, 1, 0, 0, 0, red, green, blue, alpha);

        addLine(entry, buffer, 0, 1, 0, 1, 1, 0, red, green, blue, alpha);
        addLine(entry, buffer, 1, 1, 0, 1, 1, 1, red, green, blue, alpha);
        addLine(entry, buffer, 1, 1, 1, 0, 1, 1, red, green, blue, alpha);
        addLine(entry, buffer, 0, 1, 1, 0, 1, 0, red, green, blue, alpha);

        addLine(entry, buffer, 0, 0, 0, 0, 1, 0, red, green, blue, alpha);
        addLine(entry, buffer, 1, 0, 0, 1, 1, 0, red, green, blue, alpha);
        addLine(entry, buffer, 1, 0, 1, 1, 1, 1, red, green, blue, alpha);
        addLine(entry, buffer, 0, 0, 1, 0, 1, 1, red, green, blue, alpha);
    }

    private static void addLine(
            MatrixStack.Entry entry,
            VertexConsumer buffer,
            float x1,
            float y1,
            float z1,
            float x2,
            float y2,
            float z2,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        float nx = x2 - x1;
        float ny = y2 - y1;
        float nz = z2 - z1;

        buffer.vertex(entry, x1, y1, z1).color(red, green, blue, alpha).normal(entry, nx, ny, nz);
        buffer.vertex(entry, x2, y2, z2).color(red, green, blue, alpha).normal(entry, nx, ny, nz);
    }
}
