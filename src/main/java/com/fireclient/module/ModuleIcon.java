package com.fireclient.module;

import net.minecraft.client.gui.DrawContext;

/**
 * Pure 2D DrawContext vector icons for FireClient Mod Menu cards.
 * Zero external textures required; new icons can be added here for future modules.
 */
public enum ModuleIcon {
    ZOOM,
    HITBOX,
    CROSSHAIR,
    SPRINT,
    ARMOR,
    POTION,
    FPS,
    PERFORMANCE,
    GENERIC;

    /**
     * Renders a crisp minimalist 2D vector icon centered at (cx, cy).
     */
    public void render(DrawContext context, int cx, int cy, int color) {
        if (context == null) {
            return;
        }
        switch (this) {
            case ZOOM -> drawZoomIcon(context, cx, cy, color);
            case HITBOX -> drawHitboxIcon(context, cx, cy, color);
            case CROSSHAIR -> drawCrosshairIcon(context, cx, cy, color);
            case SPRINT -> drawSprintIcon(context, cx, cy, color);
            case ARMOR -> drawArmorIcon(context, cx, cy, color);
            case POTION -> drawPotionIcon(context, cx, cy, color);
            case FPS -> drawFpsIcon(context, cx, cy, color);
            case PERFORMANCE -> drawPerformanceIcon(context, cx, cy, color);
            case GENERIC -> drawGenericIcon(context, cx, cy, color);
        }
    }

    private void drawZoomIcon(DrawContext ctx, int cx, int cy, int color) {
        // Magnifying glass lens ring
        int r = 7;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                double d = Math.hypot(dx, dy);
                if (d >= r - 1.6 && d <= r + 0.4) {
                    ctx.fill(cx - 2 + dx, cy - 2 + dy, cx - 1 + dx, cy - 1 + dy, color);
                }
            }
        }
        // Plus sign inside lens
        ctx.fill(cx - 5, cy - 2, cx + 2, cy - 1, color);
        ctx.fill(cx - 2, cy - 5, cx - 1, cy + 2, color);
        // Handle
        for (int i = 0; i < 6; i++) {
            ctx.fill(cx + 3 + i, cy + 3 + i, cx + 5 + i, cy + 5 + i, color);
        }
    }

    private void drawHitboxIcon(DrawContext ctx, int cx, int cy, int color) {
        // 3D wireframe cube outline
        ctx.drawBorder(cx - 9, cy - 6, 13, 13, color);
        ctx.drawBorder(cx - 4, cy - 10, 13, 13, color);
        // Connecting edges
        for (int i = 0; i < 4; i++) {
            ctx.fill(cx - 9 + i, cy - 6 - i, cx - 8 + i, cy - 5 - i, color);
            ctx.fill(cx + 3 + i, cy - 6 - i, cx + 4 + i, cy - 5 - i, color);
            ctx.fill(cx + 3 + i, cy + 6 - i, cx + 4 + i, cy + 7 - i, color);
        }
    }

    private void drawCrosshairIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 10, cy - 1, cx - 3, cy + 1, color);
        ctx.fill(cx + 3, cy - 1, cx + 10, cy + 1, color);
        ctx.fill(cx - 1, cy - 10, cx + 1, cy - 3, color);
        ctx.fill(cx - 1, cy + 3, cx + 1, cy + 10, color);
        ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, color);
    }

    private void drawSprintIcon(DrawContext ctx, int cx, int cy, int color) {
        // Double forward chevrons >> (speed/sprint motif)
        for (int i = 0; i < 6; i++) {
            ctx.fill(cx - 9 + i, cy - 6 + i, cx - 7 + i, cy - 4 + i, color);
            ctx.fill(cx - 9 + i, cy + 5 - i, cx - 7 + i, cy + 7 - i, color);

            ctx.fill(cx + 1 + i, cy - 6 + i, cx + 3 + i, cy - 4 + i, color);
            ctx.fill(cx + 1 + i, cy + 5 - i, cx + 3 + i, cy + 7 - i, color);
        }
    }

    private void drawArmorIcon(DrawContext ctx, int cx, int cy, int color) {
        // Stylized chestplate silhouette
        ctx.fill(cx - 9, cy - 7, cx - 4, cy - 2, color);
        ctx.fill(cx + 4, cy - 7, cx + 9, cy - 2, color);
        ctx.fill(cx - 5, cy - 8, cx - 2, cy - 5, color);
        ctx.fill(cx + 2, cy - 8, cx + 5, cy - 5, color);
        ctx.fill(cx - 5, cy - 5, cx + 5, cy + 7, color);
        // Subtle collar cutout
        ctx.fill(cx - 2, cy - 6, cx + 2, cy - 3, 0xCC14171F);
    }

    private void drawPotionIcon(DrawContext ctx, int cx, int cy, int color) {
        // Bottle cork & neck
        ctx.fill(cx - 3, cy - 10, cx + 3, cy - 8, color);
        ctx.fill(cx - 2, cy - 8, cx + 2, cy - 4, color);
        // Flask body
        ctx.fill(cx - 6, cy - 4, cx + 6, cy - 2, color);
        ctx.fill(cx - 7, cy - 2, cx + 7, cy + 6, color);
        ctx.fill(cx - 5, cy + 6, cx + 5, cy + 8, color);
        // Liquid highlight cutout
        ctx.fill(cx - 4, cy - 1, cx - 2, cy + 3, 0x8814171F);
    }

    private void drawFpsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Speedometer / frame monitor frame + bars
        ctx.drawBorder(cx - 10, cy - 7, 20, 14, color);
        ctx.fill(cx - 7, cy + 1, cx - 4, cy + 4, color);
        ctx.fill(cx - 2, cy - 2, cx + 1, cy + 4, color);
        ctx.fill(cx + 3, cy - 5, cx + 6, cy + 4, color);
    }

    private void drawPerformanceIcon(DrawContext ctx, int cx, int cy, int color) {
        // Crisp lightning bolt silhouette (FPS boost motif)
        ctx.fill(cx - 1, cy - 10, cx + 4, cy - 7, color);
        ctx.fill(cx - 3, cy - 7, cx + 2, cy - 4, color);
        ctx.fill(cx - 5, cy - 4, cx + 1, cy - 1, color);
        ctx.fill(cx - 6, cy - 1, cx + 6, cy + 1, color);
        ctx.fill(cx - 1, cy + 1, cx + 4, cy + 4, color);
        ctx.fill(cx - 3, cy + 4, cx + 2, cy + 7, color);
        ctx.fill(cx - 5, cy + 7, cx, cy + 10, color);
    }

    private void drawGenericIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 7, cy - 7, 14, 14, color);
        ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, color);
    }
}
