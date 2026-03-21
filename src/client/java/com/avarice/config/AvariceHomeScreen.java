package com.avarice.config;

import com.avarice.util.VersionUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AvariceHomeScreen extends Screen {

    private static class Star {
        float x;
        float y;
        float size;
        float speed;
        float opacity;

        Star(float x, float y, float size, float speed, float opacity) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.speed = speed;
            this.opacity = opacity;
        }
    }

    private final List<Star> stars = new ArrayList<>();
    private static final int STAR_COUNT = 80;
    private static final Random RNG = new Random();

    private long openTime;

    public AvariceHomeScreen() {
        super(Text.literal("Avarice"));
    }

    @Override
    protected void init() {
        openTime = System.currentTimeMillis();

        stars.clear();
        for (int i = 0; i < STAR_COUNT; i++) {
            stars.add(new Star(
                    RNG.nextFloat() * width,
                    RNG.nextFloat() * height,
                    0.5f + RNG.nextFloat() * 1.5f,
                    0.1f + RNG.nextFloat() * 0.3f,
                    0.3f + RNG.nextFloat() * 0.7f
            ));
        }

        int cx = width / 2;
        int by = height - 40;

        addDrawableChild(ButtonWidget.builder(
                        Text.literal("Open Config"),
                        btn -> MinecraftClient.getInstance().setScreen(AvariceConfigScreen.create(this)))
                .dimensions(cx - 90, by - 26, 180, 20)
                .build());

        addDrawableChild(ButtonWidget.builder(
                        Text.literal("Close"),
                        btn -> close())
                .dimensions(cx - 40, by, 80, 16)
                .build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float t = (now - openTime) / 1000f;

        int w = width;
        int h = height;

        float wave = (float) (Math.sin(t * 0.3) * 0.5 + 0.5);
        int topColor = lerpColor(0xFF0A0A0A, 0xFF1A1200, wave);
        int botColor = lerpColor(0xFF0D0D0D, 0xFF2A1E00, wave);
        ctx.fillGradient(0, 0, w, h, topColor, botColor);

        ctx.fillGradient(0, 0, w / 4, h, 0x30FFB800, 0x00FFB800);
        ctx.fillGradient(w * 3 / 4, 0, w, h, 0x00FFB800, 0x30FFB800);

        for (Star star : stars) {
            star.y -= star.speed * delta;
            if (star.y < -2) {
                star.y = h + 2;
            }

            float twinkle = (float) (Math.sin(t * 2.1 + star.x * 0.1) * 0.3 + 0.7);
            int alpha = (int) (star.opacity * twinkle * 255);
            int color = (alpha << 24) | 0xFFD700;

            int sx = (int) star.x;
            int sy = (int) star.y;
            int size = Math.max(1, (int) star.size);
            ctx.fill(sx, sy, sx + size, sy + size, color);
        }

        int midY = h / 2;
        ctx.fillGradient(w / 4, midY - 55, w / 2, midY - 54, 0x00FFB800, 0xAAFFB800);
        ctx.fillGradient(w / 2, midY - 55, w * 3 / 4, midY - 54, 0xAAFFB800, 0x00FFB800);

        float pulse = (float) (Math.sin(t * 1.8) * 0.15 + 0.85);
        int titleAlpha = (int) (pulse * 255);

        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("A V A R I C E"),
                w / 2 + 2, midY - 44, 0x40000000);

        int goldColor = (titleAlpha << 24) | 0xFFB800;
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("A V A R I C E"),
                w / 2, midY - 46, goldColor);

        int subAlpha = (int) (Math.min(1.0, t * 0.8) * 160);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("client | hypixel skyblock"),
                w / 2, midY - 32, (subAlpha << 24) | 0xAAAAAA);

        ctx.fillGradient(w / 4, midY - 22, w / 2, midY - 21, 0x00FFB800, 0x66FFB800);
        ctx.fillGradient(w / 2, midY - 22, w * 3 / 4, midY - 21, 0x66FFB800, 0x00FFB800);

        ctx.drawTextWithShadow(textRenderer,
                Text.literal("v" + VersionUtils.getModVersion() + " | 1.21.10"),
                6, h - 12, 0x444444);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(null);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int aa = (a >> 24) & 0xFF;
        int br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        int ba = (b >> 24) & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int blue = (int) (ab + (bb - ab) * t);
        int alpha = (int) (aa + (ba - aa) * t);
        return (alpha << 24) | (r << 16) | (g << 8) | blue;
    }
}
