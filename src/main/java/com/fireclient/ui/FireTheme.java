package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.theme.ThemeManager;
import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Dynamic Feather-inspired design tokens and pure 2D DrawContext vector iconography.
 * Reads live Dark/Light mode, custom primary accent color, panel opacity, and corner style
 * from ThemeManager while retaining static fallback constants for compatibility.
 */
public final class FireTheme {

    // Legacy static fallbacks
    public static final int BG_BACKDROP = 0x8006080D;
    public static final int BG_TOPBAR = 0xD80A0C12;
    public static final int BG_PANEL = 0xEA0E1015;
    public static final int BG_CARD = 0xE614171F;
    public static final int BG_CARD_HOVER = 0xF51E2433;
    public static final int BG_CONTROL = 0xF0171B24;
    public static final int BG_CONTROL_HOVER = 0xF5222836;
    public static final int BG_INPUT = 0xF212151D;

    public static final int BORDER = 0xFF252A36;
    public static final int BORDER_SUBTLE = 0xFF1D222D;
    public static final int BORDER_HOVER = 0xFF3E475C;

    public static final int TEXT_PRIMARY = 0xFFFFFFFF;
    public static final int TEXT_SECONDARY = 0xFF9BA3B4;
    public static final int TEXT_MUTED = 0xFF656D80;

    public static final int CRIMSON = 0xFFD92B3A;
    public static final int CRIMSON_BRIGHT = 0xFFE83B48;
    public static final int CRIMSON_DARK = 0xFF9E1F2A;
    public static final int CRIMSON_SOFT_BG = 0x38D92B3A;

    public static final int ENABLED_BG = 0xFF1E8242;
    public static final int ENABLED_HOVER = 0xFF259B4F;
    public static final int ENABLED_BORDER = 0xFF2DB862;
    public static final int DISABLED_BG = 0xFF212530;
    public static final int DISABLED_HOVER = 0xFF2B303E;

    public static final int HUD_BG = 0x9910131A;
    public static final int HUD_BORDER = 0x802E3546;
    public static final int HUD_EDIT_FILL = 0x66161B26;
    public static final int HUD_EDIT_BORDER = 0xCC5A6782;
    public static final int HUD_GEAR_CYAN = 0xFF22B8CF;
    public static final int HUD_REMOVE_RED = 0xFFE0313F;

    private FireTheme() {
    }

    private static ThemeManager tm() {
        FireClient fc = FireClient.getInstance();
        return fc != null ? fc.getThemeManager() : null;
    }

    public static boolean isDark() {
        ThemeManager t = tm();
        return t == null || t.isDarkMode();
    }

    private static int applyOpacity(int rgb, float baseScale) {
        ThemeManager t = tm();
        float op = t != null ? t.getPanelOpacity() : 0.92f;
        int a = Math.max(48, Math.min(255, Math.round(255.0f * op * baseScale)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    public static int bgBackdrop() {
        return isDark() ? 0x8006080D : 0x66D5DCE8;
    }

    public static int bgTopbar() {
        return isDark() ? applyOpacity(0x0A0C12, 0.94f) : applyOpacity(0xEEF2F7, 0.96f);
    }

    public static int bgPanel() {
        return isDark() ? applyOpacity(0x0E1015, 1.0f) : applyOpacity(0xF5F7FB, 1.0f);
    }

    public static int bgCard() {
        return isDark() ? applyOpacity(0x14171F, 0.96f) : applyOpacity(0xFFFFFF, 0.96f);
    }

    public static int bgCardHover() {
        return isDark() ? applyOpacity(0x1E2433, 1.0f) : applyOpacity(0xEDF1F8, 1.0f);
    }

    public static int bgControl() {
        return isDark() ? applyOpacity(0x171B24, 0.98f) : applyOpacity(0xE8EDF5, 0.98f);
    }

    public static int bgControlHover() {
        return isDark() ? applyOpacity(0x222836, 1.0f) : applyOpacity(0xDCE4F0, 1.0f);
    }

    public static int bgInput() {
        return isDark() ? applyOpacity(0x12151D, 0.98f) : applyOpacity(0xFFFFFF, 0.98f);
    }

    public static int border() {
        return isDark() ? 0xFF252A36 : 0xFFCBD4E1;
    }

    public static int borderSubtle() {
        return isDark() ? 0xFF1D222D : 0xFFDDE4EE;
    }

    public static int borderHover() {
        return isDark() ? 0xFF3E475C : 0xFF94A3B8;
    }

    public static int textPrimary() {
        return isDark() ? 0xFFFFFFFF : 0xFF111827;
    }

    public static int textSecondary() {
        return isDark() ? 0xFF9BA3B4 : 0xFF475569;
    }

    public static int textMuted() {
        return isDark() ? 0xFF656D80 : 0xFF7B8798;
    }

    public static int accent() {
        ThemeManager t = tm();
        return t != null ? t.getAccentArgb() : CRIMSON;
    }

    public static int accentBright() {
        ThemeManager t = tm();
        return t != null ? t.getAccentBrightArgb() : CRIMSON_BRIGHT;
    }

    public static int accentSoftBg() {
        ThemeManager t = tm();
        return t != null ? t.getAccentSoftBgArgb() : CRIMSON_SOFT_BG;
    }

    public static int disabledBg() {
        return isDark() ? DISABLED_BG : 0xFFE2E8F0;
    }

    public static int disabledHover() {
        return isDark() ? DISABLED_HOVER : 0xFFCBD5E1;
    }

    public static int hudBg() {
        return isDark() ? applyOpacity(0x10131A, 0.68f) : applyOpacity(0xF8FAFC, 0.80f);
    }

    public static int hudBorder() {
        return isDark() ? 0x802E3546 : 0x9994A3B8;
    }

    public static void drawPanel(DrawContext context, int x, int y, int width, int height, int fillColor, int borderColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        ThemeManager t = tm();
        ThemeManager.CornerStyle style = t != null ? t.getCornerStyle() : ThemeManager.CornerStyle.SOFT;

        if (style == ThemeManager.CornerStyle.SOFT && width >= 6 && height >= 6) {
            // Soft beveled 1px corner cutout for clean rounded look on crisp pixel grid
            context.fill(x + 1, y, x + width - 1, y + height, fillColor);
            context.fill(x, y + 1, x + 1, y + height - 1, fillColor);
            context.fill(x + width - 1, y + 1, x + width, y + height - 1, fillColor);

            context.fill(x + 1, y, x + width - 1, y + 1, borderColor);
            context.fill(x + 1, y + height - 1, x + width - 1, y + height, borderColor);
            context.fill(x, y + 1, x + 1, y + height - 1, borderColor);
            context.fill(x + width - 1, y + 1, x + width, y + height - 1, borderColor);
        } else if (style == ThemeManager.CornerStyle.OUTLINE && width >= 4 && height >= 4) {
            context.fill(x, y, x + width, y + height, fillColor);
            context.drawBorder(x, y, width, height, borderColor);
            context.fill(x + 1, y + 1, x + width - 1, y + 2, withAlpha(accent(), 0x55));
        } else {
            context.fill(x, y, x + width, y + height, fillColor);
            context.drawBorder(x, y, width, height, borderColor);
        }
    }

    public static void drawHorizontalGradient(DrawContext context, int x, int y, int width, int height, int leftColor, int rightColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int steps = Math.max(1, Math.min(width, 28));
        for (int i = 0; i < steps; i++) {
            int sx = x + (width * i) / steps;
            int ex = x + (width * (i + 1)) / steps;
            float t = steps == 1 ? 0.0f : (float) i / (steps - 1);
            context.fill(sx, y, ex, y + height, lerpColor(leftColor, rightColor, t));
        }
    }

    public static void drawCrimsonBar(DrawContext context, int x, int y, int width, int height) {
        drawHorizontalGradient(context, x, y, width, height, accent(), accentBright());
    }

    public static void drawEmblem(DrawContext context, int cx, int cy, int radius) {
        int r = Math.max(6, radius);
        int primary = textPrimary();
        int accentCol = accentBright();
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                double d = Math.hypot(dx, dy);
                if (d >= r - 1.7 && d <= r + 0.3 && (dx < r * 0.45 || dy > -r * 0.2)) {
                    context.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, primary);
                }
            }
        }
        for (int i = 0; i < r + 2; i++) {
            int y = cy + r / 2 - i;
            int halfW = Math.max(1, (int) Math.round(Math.sin((double) i / (r + 2) * Math.PI) * (r * 0.48)));
            int offsetX = (i - r / 2) / 3;
            int color = i < r / 3 ? accentCol : primary;
            context.fill(cx + offsetX - halfW, y, cx + offsetX + halfW, y + 1, color);
        }
    }

    public static void drawGearIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 3, cy - 3, 6, 6, color);
        ctx.fill(cx - 1, cy - 5, cx + 1, cy - 3, color);
        ctx.fill(cx - 1, cy + 3, cx + 1, cy + 5, color);
        ctx.fill(cx - 5, cy - 1, cx - 3, cy + 1, color);
        ctx.fill(cx + 3, cy - 1, cx + 5, cy + 1, color);
    }

    public static void drawPaletteIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 4, 10, 8, color);
        ctx.fill(cx - 3, cy - 2, cx - 1, cy, accentBright());
        ctx.fill(cx + 1, cy - 2, cx + 3, cy, 0xFF22B8CF);
        ctx.fill(cx - 1, cy + 1, cx + 1, cy + 3, 0xFF2DB862);
    }

    public static void drawProfilesIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 5, 8, 8, color);
        ctx.fill(cx - 2, cy - 2, cx + 5, cy + 5, bgCard());
        ctx.drawBorder(cx - 2, cy - 2, 7, 7, color);
    }

    public static void drawHeartIcon(DrawContext ctx, int cx, int cy, int color, boolean filled) {
        if (filled) {
            ctx.fill(cx - 4, cy - 3, cx - 1, cy, color);
            ctx.fill(cx + 1, cy - 3, cx + 4, cy, color);
            ctx.fill(cx - 4, cy - 1, cx + 4, cy + 1, color);
            ctx.fill(cx - 3, cy + 1, cx + 3, cy + 2, color);
            ctx.fill(cx - 2, cy + 2, cx + 2, cy + 3, color);
            ctx.fill(cx - 1, cy + 3, cx + 1, cy + 4, color);
        } else {
            ctx.fill(cx - 4, cy - 3, cx - 1, cy - 2, color);
            ctx.fill(cx + 1, cy - 3, cx + 4, cy - 2, color);
            ctx.fill(cx - 5, cy - 2, cx - 4, cy, color);
            ctx.fill(cx + 4, cy - 2, cx + 5, cy, color);
            ctx.fill(cx - 1, cy - 2, cx + 1, cy - 1, color);
            ctx.fill(cx - 4, cy, cx - 3, cy + 1, color);
            ctx.fill(cx + 3, cy, cx + 4, cy + 1, color);
            ctx.fill(cx - 3, cy + 1, cx - 2, cy + 2, color);
            ctx.fill(cx + 2, cy + 1, cx + 3, cy + 2, color);
            ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
            ctx.fill(cx + 1, cy + 2, cx + 2, cy + 3, color);
            ctx.fill(cx - 1, cy + 3, cx + 1, cy + 4, color);
        }
    }

    public static void drawGridIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 4, cy - 4, cx - 1, cy - 1, color);
        ctx.fill(cx + 1, cy - 4, cx + 4, cy - 1, color);
        ctx.fill(cx - 4, cy + 1, cx - 1, cy + 4, color);
        ctx.fill(cx + 1, cy + 1, cx + 4, cy + 4, color);
    }

    public static void drawHudLayoutIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 4, 10, 8, color);
        ctx.fill(cx - 3, cy - 2, cx, cy, color);
        ctx.fill(cx + 1, cy + 1, cx + 3, cy + 2, color);
    }

    public static void drawResetIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 4, cy - 4, 8, 8, color);
        ctx.fill(cx, cy - 4, cx + 4, cy - 2, bgControl());
        ctx.fill(cx + 1, cy - 5, cx + 4, cy - 2, color);
    }

    public static void drawMinusIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 3, cy - 1, cx + 3, cy + 1, color);
    }

    public static void drawPlayerBadgeIcon(DrawContext ctx, int x, int y, int size) {
        ctx.fill(x, y, x + size, y + size, 0xFF7A563C);
        ctx.fill(x, y, x + size, y + Math.max(2, size / 3), 0xFF3A2416);
        int eyeY = y + size / 2;
        ctx.fill(x + 2, eyeY, x + 4, eyeY + 2, 0xFFFFFFFF);
        ctx.fill(x + size - 4, eyeY, x + size - 2, eyeY + 2, 0xFFFFFFFF);
        ctx.fill(x + 3, eyeY, x + 4, eyeY + 2, 0xFF2E3A7A);
        ctx.fill(x + size - 4, eyeY, x + size - 3, eyeY + 2, 0xFF2E3A7A);
        ctx.drawBorder(x, y, size, size, border());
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
     * Lightweight atmospheric backdrop with subtle rising accent-ember sparks.
     */
    public static final class EmberBackground {
        private static final int PARTICLE_COUNT = 34;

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
                speedY[i] = 12.0f + random.nextFloat() * 22.0f;
                driftX[i] = (random.nextFloat() - 0.5f) * 12.0f;
                phase[i] = random.nextFloat() * 6.28318f;
                size[i] = random.nextFloat() > 0.75f ? 2 : 1;
                baseAlpha[i] = 0.2f + random.nextFloat() * 0.45f;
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

            int accentCol = accent();
            if (isDark()) {
                context.fillGradient(0, 0, width, height, 0xFF0A0C11, 0xFF130D11);
                int glowTop = (int) (height * 0.62f);
                context.fillGradient(0, glowTop, width, height, withAlpha(accentCol, 0x00), withAlpha(accentCol, 0x24));
                context.fillGradient(0, 0, width, Math.max(1, height / 4), 0x88050609, 0x00050609);
            } else {
                context.fillGradient(0, 0, width, height, 0xFFE8EEF6, 0xFFDCE4F2);
                int glowTop = (int) (height * 0.62f);
                context.fillGradient(0, glowTop, width, height, withAlpha(accentCol, 0x00), withAlpha(accentCol, 0x1E));
            }

            for (int i = 0; i < PARTICLE_COUNT; i++) {
                py[i] -= speedY[i] * dt;
                px[i] += (driftX[i] + (float) Math.sin(elapsed * 1.2f + phase[i]) * 7.0f) * dt;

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
                float flicker = 0.72f + 0.28f * (float) Math.sin(elapsed * 3.6f + phase[i]);
                int alpha = Math.round(255.0f * baseAlpha[i] * heightFactor * flicker);
                if (alpha <= 6) {
                    continue;
                }

                int emberRgb = lerpColor(accentBright(), 0xFFFF8A65, colorMix[i]);
                int color = withAlpha(emberRgb, alpha);
                int ix = Math.round(px[i]);
                int iy = Math.round(py[i]);
                int s = size[i];
                context.fill(ix, iy, ix + s, iy + s, color);
            }
        }
    }
}
