package com.fireclient.ui;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Cohesive Lunar-inspired obsidian glass + fire-accent palette and lightweight
 * 2D DrawContext rendering helpers (zero heavy shaders, zero external textures).
 */
public final class FireTheme {

    public static final int BG_BACKDROP = 0x9007070A;
    public static final int BG_PANEL = 0xE0121216;
    public static final int BG_HEADER = 0xEC0E0E12;
    public static final int BG_CARD = 0xE618181F;
    public static final int BG_CARD_HOVER = 0xF221212B;
    public static final int BG_CONTROL = 0xEE14141A;
    public static final int BG_CONTROL_HOVER = 0xF51E1E28;

    public static final int BORDER = 0xFF2A2A32;
    public static final int BORDER_SUBTLE = 0xFF212129;

    public static final int TEXT_PRIMARY = 0xFFFFFFFF;
    public static final int TEXT_SECONDARY = 0xFFA0A0AA;
    public static final int TEXT_MUTED = 0xFF72727E;

    public static final int FIRE_START = 0xFFFF5500;
    public static final int FIRE_END = 0xFFFF2A00;
    public static final int FIRE_SOFT_BG = 0x30FF5500;
    public static final int FIRE_ACTIVE_BG = 0xD8FF4500;

    private FireTheme() {
    }

    public static void drawPanel(DrawContext context, int x, int y, int width, int height, int fillColor, int borderColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        context.fill(x, y, x + width, y + height, fillColor);
        context.drawBorder(x, y, width, height, borderColor);
    }

    public static void drawFireAccentBar(DrawContext context, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int steps = Math.max(1, Math.min(width, 24));
        for (int i = 0; i < steps; i++) {
            int sx = x + (width * i) / steps;
            int ex = x + (width * (i + 1)) / steps;
            float t = steps == 1 ? 0.0f : (float) i / (steps - 1);
            context.fill(sx, y, ex, y + height, lerpColor(FIRE_START, FIRE_END, t));
        }
    }

    public static int lerpColor(int argbA, int argbB, float t) {
        float clamped = Math.max(0.0f, Math.min(1.0f, t));
        int a1 = (argbA >>> 24) & 0xFF;
        int r1 = (argbA >>> 16) & 0xFF;
        int g1 = (argbA >>> 8) & 0xFF;
        int b1 = argbA & 0xFF;

        int a2 = (argbB >>> 24) & 0xFF;
        int r2 = (argbB >>> 16) & 0xFF;
        int g2 = (argbB >>> 8) & 0xFF;
        int b2 = argbB & 0xFF;

        int a = Math.round(a1 + (a2 - a1) * clamped);
        int r = Math.round(r1 + (r2 - r1) * clamped);
        int g = Math.round(g1 + (g2 - g1) * clamped);
        int b = Math.round(b1 + (b2 - b1) * clamped);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int withAlpha(int argb, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return (clamped << 24) | (argb & 0x00FFFFFF);
    }

    /**
     * Ultra-lightweight 2D animated dark obsidian + rising ember particle background.
     */
    public static final class EmberBackground {
        private static final int PARTICLE_COUNT = 38;

        private final float[] px = new float[PARTICLE_COUNT];
        private final float[] py = new float[PARTICLE_COUNT];
        private final float[] speedY = new float[PARTICLE_COUNT];
        private final float[] driftX = new float[PARTICLE_COUNT];
        private final float[] phase = new float[PARTICLE_COUNT];
        private final int[] size = new int[PARTICLE_COUNT];
        private final float[] baseAlpha = new float[PARTICLE_COUNT];
        private final float[] colorMix = new float[PARTICLE_COUNT];

        private boolean initialized = false;
        private long lastNanos = 0L;
        private float elapsed = 0.0f;

        private void ensureInitialized(int width, int height) {
            if (initialized) {
                return;
            }
            Random random = new Random(0xF1AE2025L);
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                px[i] = random.nextFloat() * Math.max(1, width);
                py[i] = random.nextFloat() * Math.max(1, height);
                speedY[i] = 14.0f + random.nextFloat() * 26.0f;
                driftX[i] = (random.nextFloat() - 0.5f) * 14.0f;
                phase[i] = random.nextFloat() * 6.28318f;
                size[i] = random.nextFloat() > 0.72f ? 2 : 1;
                baseAlpha[i] = 0.25f + random.nextFloat() * 0.55f;
                colorMix[i] = random.nextFloat();
            }
            initialized = true;
            lastNanos = System.nanoTime();
        }

        public void render(DrawContext context, int width, int height) {
            ensureInitialized(width, height);

            long now = System.nanoTime();
            float dt = lastNanos == 0L ? 0.016f : Math.min(0.05f, (now - lastNanos) / 1_000_000_000.0f);
            lastNanos = now;
            elapsed += dt;

            // Deep obsidian vertical backdrop gradient
            context.fillGradient(0, 0, width, height, 0xFF0A0A0E, 0xFF140C0B);

            // Subtle warm ember glow rising from the bottom horizon
            int glowTop = (int) (height * 0.58f);
            context.fillGradient(0, glowTop, width, height, 0x00FF3B00, 0x2AFF3B00);

            // Subtle dark vignette at the top for banner contrast
            context.fillGradient(0, 0, width, Math.max(1, height / 4), 0x80060609, 0x00060609);

            // Rising 2D ember particles
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                py[i] -= speedY[i] * dt;
                px[i] += (driftX[i] + (float) Math.sin(elapsed * 1.4f + phase[i]) * 8.0f) * dt;

                if (py[i] < -4.0f) {
                    py[i] = height + 4.0f;
                    px[i] = (px[i] + width * 0.37f) % Math.max(1, width);
                }
                if (px[i] < -4.0f) {
                    px[i] = width + 2.0f;
                } else if (px[i] > width + 4.0f) {
                    px[i] = -2.0f;
                }

                float heightFactor = Math.max(0.0f, Math.min(1.0f, py[i] / Math.max(1.0f, height)));
                float flicker = 0.75f + 0.25f * (float) Math.sin(elapsed * 4.0f + phase[i]);
                int alpha = Math.round(255.0f * baseAlpha[i] * heightFactor * flicker);
                if (alpha <= 6) {
                    continue;
                }

                int emberRgb = lerpColor(0xFFFF7A1A, FIRE_END, colorMix[i]);
                int color = withAlpha(emberRgb, alpha);
                int ix = Math.round(px[i]);
                int iy = Math.round(py[i]);
                int s = size[i];
                context.fill(ix, iy, ix + s, iy + s, color);
            }
        }
    }
}
