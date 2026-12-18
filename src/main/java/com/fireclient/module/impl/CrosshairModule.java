package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Custom PvP Crosshair module rendered via pure 2D DrawContext geometry.
 * Preserves the vanilla attack indicator when active and supports live preview rendering.
 */
public final class CrosshairModule extends Module {

    public static final String STYLE_CROSS = "cross";
    public static final String STYLE_DOT = "dot";
    public static final String STYLE_CIRCLE = "circle";
    public static final String STYLE_T_SHAPE = "t_shape";
    public static final String STYLE_CROSS_DOT = "cross_dot";

    private final ModeSetting style;
    private final NumberSetting size;
    private final NumberSetting thickness;
    private final NumberSetting gap;
    private final BooleanSetting outline;
    private final ColorSetting color;
    private final BooleanSetting targetHighlight;
    private final ColorSetting targetColor;
    private final BooleanSetting showInThirdPerson;

    public CrosshairModule() {
        super(
                "crosshair",
                "fireclient.module.crosshair.name",
                "fireclient.module.crosshair.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.CROSSHAIR,
                Keybind.none(),
                false
        );

        this.style = addSetting(new ModeSetting(
                "style",
                "fireclient.setting.crosshair.style",
                "fireclient.setting.crosshair.style",
                STYLE_CROSS,
                STYLE_CROSS,
                STYLE_DOT,
                STYLE_CIRCLE,
                STYLE_T_SHAPE,
                STYLE_CROSS_DOT
        ));
        this.size = addSetting(new NumberSetting(
                "size",
                "fireclient.setting.crosshair.size",
                6,
                1,
                20,
                1,
                true
        ));
        this.thickness = addSetting(new NumberSetting(
                "thickness",
                "fireclient.setting.crosshair.thickness",
                2,
                1,
                5,
                1,
                true
        ));
        this.gap = addSetting(new NumberSetting(
                "gap",
                "fireclient.setting.crosshair.gap",
                3,
                0,
                15,
                1,
                true
        ));
        this.outline = addSetting(new BooleanSetting(
                "outline",
                "fireclient.setting.crosshair.outline",
                true
        ));
        this.color = addSetting(new ColorSetting(
                "color",
                "fireclient.setting.crosshair.color",
                255, 255, 255, 255
        ));
        this.targetHighlight = addSetting(new BooleanSetting(
                "target_highlight",
                "fireclient.setting.crosshair.target_highlight",
                true
        ));
        this.targetColor = addSetting(new ColorSetting(
                "target_color",
                "fireclient.setting.crosshair.target_color",
                255, 68, 20, 255
        ));
        this.showInThirdPerson = addSetting(new BooleanSetting(
                "show_third_person",
                "fireclient.setting.crosshair.third_person",
                false
        ));
    }

    public boolean isShowInThirdPerson() {
        return showInThirdPerson.isEnabled();
    }

    public int getNormalColorArgb() {
        return color.getArgb();
    }

    public int getTargetColorArgb() {
        return targetColor.getArgb();
    }

    public void renderCrosshair(DrawContext context) {
        if (context == null || !isEnabled()) {
            return;
        }
        int cx = context.getScaledWindowWidth() / 2;
        int cy = context.getScaledWindowHeight() / 2;
        boolean aimingAtLiving = isAimingAtLivingEntity();
        int argb = (targetHighlight.isEnabled() && aimingAtLiving) ? targetColor.getArgb() : color.getArgb();
        renderAt(context, cx, cy, argb);
    }

    private boolean isAimingAtLivingEntity() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.crosshairTarget == null) {
            return false;
        }
        HitResult hit = client.crosshairTarget;
        if (hit.getType() == HitResult.Type.ENTITY && hit instanceof EntityHitResult entityHit) {
            return entityHit.getEntity() instanceof LivingEntity living && living.isAlive();
        }
        return false;
    }

    /**
     * Renders the configured crosshair centered at (cx, cy). Reused by both in-game HUD
     * and the real-time preview inside the Crosshair settings screen.
     */
    public void renderAt(DrawContext context, int cx, int cy, int argb) {
        if (context == null) {
            return;
        }
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha == 0) {
            return;
        }

        int sz = size.getIntValue();
        int th = thickness.getIntValue();
        int gp = gap.getIntValue();
        boolean drawOutline = outline.isEnabled();
        int outlineColor = (alpha << 24);

        int halfLow = th / 2;
        int halfHigh = th - halfLow;

        String activeStyle = style.getValue();
        if (STYLE_DOT.equals(activeStyle)) {
            int dotSize = Math.max(th, Math.min(sz, 10));
            int dLow = dotSize / 2;
            int dHigh = dotSize - dLow;
            fillRectWithOptionalOutline(context, cx - dLow, cy - dLow, cx + dHigh, cy + dHigh, argb, outlineColor, drawOutline);
            return;
        }

        if (STYLE_CIRCLE.equals(activeStyle)) {
            drawCircle(context, cx, cy, Math.max(2, sz), th, argb, outlineColor, drawOutline);
            return;
        }

        // Cross, T-Shape, or Cross + Dot
        // Left arm
        fillRectWithOptionalOutline(context, cx - gp - sz, cy - halfLow, cx - gp, cy + halfHigh, argb, outlineColor, drawOutline);
        // Right arm
        fillRectWithOptionalOutline(context, cx + gp, cy - halfLow, cx + gp + sz, cy + halfHigh, argb, outlineColor, drawOutline);
        // Bottom arm
        fillRectWithOptionalOutline(context, cx - halfLow, cy + gp, cx + halfHigh, cy + gp + sz, argb, outlineColor, drawOutline);
        // Top arm (omitted for T-Shape)
        if (!STYLE_T_SHAPE.equals(activeStyle)) {
            fillRectWithOptionalOutline(context, cx - halfLow, cy - gp - sz, cx + halfHigh, cy - gp, argb, outlineColor, drawOutline);
        }
        // Center dot for Cross + Dot
        if (STYLE_CROSS_DOT.equals(activeStyle)) {
            fillRectWithOptionalOutline(context, cx - halfLow, cy - halfLow, cx + halfHigh, cy + halfHigh, argb, outlineColor, drawOutline);
        }
    }

    private void fillRectWithOptionalOutline(
            DrawContext context,
            int x1,
            int y1,
            int x2,
            int y2,
            int fillColor,
            int outlineColor,
            boolean drawOutline
    ) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        if (drawOutline) {
            context.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, outlineColor);
        }
        context.fill(x1, y1, x2, y2, fillColor);
    }

    private void drawCircle(
            DrawContext context,
            int cx,
            int cy,
            int radius,
            int th,
            int fillColor,
            int outlineColor,
            boolean drawOutline
    ) {
        double inner = Math.max(0.0, radius - th / 2.0);
        double outer = radius + th / 2.0;
        int bound = (int) Math.ceil(outer) + (drawOutline ? 2 : 1);

        if (drawOutline) {
            double outInner = Math.max(0.0, inner - 1.0);
            double outOuter = outer + 1.0;
            for (int dy = -bound; dy <= bound; dy++) {
                for (int dx = -bound; dx <= bound; dx++) {
                    double dist = Math.hypot(dx + 0.5, dy + 0.5);
                    if (dist >= outInner && dist <= outOuter && (dist < inner || dist > outer)) {
                        context.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, outlineColor);
                    }
                }
            }
        }

        for (int dy = -bound; dy <= bound; dy++) {
            for (int dx = -bound; dx <= bound; dx++) {
                double dist = Math.hypot(dx + 0.5, dy + 0.5);
                if (dist >= inner && dist <= outer) {
                    context.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, fillColor);
                }
            }
        }
    }
}
