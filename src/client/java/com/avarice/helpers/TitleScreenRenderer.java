package com.avarice.helpers;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TitleScreenRenderer {

    // -------------------------------------------------------
    // Star
    // -------------------------------------------------------

    public static class Star {
        public float x, y, speed, opacity, size;

        Star(float x, float y, float speed, float opacity, float size) {
            this.x = x; this.y = y;
            this.speed = speed; this.opacity = opacity; this.size = size;
        }
    }

    // -------------------------------------------------------
    // State
    // -------------------------------------------------------

    private static final List<Star> stars       = new ArrayList<>();
    private static final Random     RNG         = new Random();
    private static final int        COUNT       = 90;
    private static       boolean    initialized = false;
    private static       long       firstRender = 0;

    // -------------------------------------------------------
    // Entry point — called from mixin every render tick
    // -------------------------------------------------------

    public static void render(DrawContext ctx, int W, int H, float delta) {

        if (!initialized) {
            initialized = true;
            firstRender = System.currentTimeMillis();
            stars.clear();
            for (int i = 0; i < COUNT; i++) {
                stars.add(new Star(
                        RNG.nextFloat() * W,
                        RNG.nextFloat() * H,
                        0.04f + RNG.nextFloat() * 0.18f,
                        0.2f  + RNG.nextFloat() * 0.6f,
                        RNG.nextFloat() < 0.25f ? 2f : 1f
                ));
            }
        }

        float t = (System.currentTimeMillis() - firstRender) / 1000f;

        // ── Animated black/gold gradient background ──────────
        float wave   = (float)(Math.sin(t * 0.2) * 0.5 + 0.5);
        int topColor = lerpColor(0xFF060606, 0xFF130F00, wave);
        int midColor = lerpColor(0xFF0A0A0A, 0xFF1A1400, wave);
        int botColor = lerpColor(0xFF040404, 0xFF0E0A00, wave);

        ctx.fillGradient(0,     0,     W, H / 2, topColor, midColor);
        ctx.fillGradient(0, H / 2,     W, H,     midColor, botColor);

        // ── Gold radial glow centred behind logo area ────────
        int cx = W / 2, cy = H / 2;
        drawRadialGlow(ctx, cx, cy - 20, W / 3, 0x18FFB800);
        drawRadialGlow(ctx, cx, cy - 20, W / 5, 0x28FFB800);
        drawRadialGlow(ctx, cx, cy - 20, W / 9, 0x18FFB800);

        // ── Gold edge accents ────────────────────────────────
        ctx.fillGradient(0,   0, 4,   H, 0x66FFB800, 0x11FFB800);
        ctx.fillGradient(W-4, 0, W,   H, 0x11FFB800, 0x66FFB800);
        ctx.fillGradient(0,   0, W,   3, 0x44FFB800, 0x44FFB800);
        ctx.fillGradient(0, H-3, W,   H, 0x22FFB800, 0x22FFB800);

        // ── Drifting stars ───────────────────────────────────
        for (Star s : stars) {
            s.y -= s.speed * delta;
            if (s.y < -2) {
                s.y = H + 2;
                s.x = RNG.nextFloat() * W;
            }
            float twinkle = (float)(Math.sin(t * 2.3 + s.x * 0.07) * 0.3 + 0.7);
            int alpha = Math.min(255, (int)(s.opacity * twinkle * 255));
            int col   = (alpha << 24) | 0xFFD060;
            int sz    = (int) s.size;
            ctx.fill((int)s.x, (int)s.y, (int)s.x + sz, (int)s.y + sz, col);
        }

        // ── Horizontal divider above button area ─────────────
        int divY = H / 2 + 10;
        ctx.fillGradient(W / 6, divY,  W / 2,     divY + 1, 0x00FFB800, 0x44FFB800);
        ctx.fillGradient(W / 2, divY,  W * 5 / 6, divY + 1, 0x44FFB800, 0x00FFB800);
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------

    private static void drawRadialGlow(DrawContext ctx, int cx, int cy,
                                       int radius, int color) {
        int steps = 8;
        int a     = (color >> 24) & 0xFF;
        int rgb   = color & 0x00FFFFFF;
        for (int i = steps; i >= 1; i--) {
            float frac  = (float) i / steps;
            int   r     = (int)(radius * frac);
            int   alpha = Math.min(255, (int)(a * (1f - frac) * 1.4f));
            ctx.fill(cx - r, cy - r, cx + r, cy + r, (alpha << 24) | rgb);
        }
    }

    public static int lerpColor(int a, int b, float t) {
        int ar=(a>>16)&0xFF, ag=(a>>8)&0xFF, ab=a&0xFF, aa=(a>>24)&0xFF;
        int br=(b>>16)&0xFF, bg=(b>>8)&0xFF, bb=b&0xFF, ba=(b>>24)&0xFF;
        return ((int)(aa+(ba-aa)*t)<<24)|((int)(ar+(br-ar)*t)<<16)
                |((int)(ag+(bg-ag)*t)<<8) | (int)(ab+(bb-ab)*t);
    }
}