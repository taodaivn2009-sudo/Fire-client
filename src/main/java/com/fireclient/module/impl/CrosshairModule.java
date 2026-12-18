package com.fireclient.module.impl;

import com.fireclient.FireClient;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Custom PvP Crosshair module rendered via pure 2D DrawContext geometry.
 * Supports built-in geometric presets AND a Lunar-style 15x15 Custom Drawn pixel grid
 * with 4-way symmetry, outline, scale, color, opacity, and live target highlight.
 */
public final class CrosshairModule extends Module {

    public static final int GRID_SIZE = 15;
    public static final int GRID_CENTER = GRID_SIZE / 2; // (7, 7)

    public static final String STYLE_CROSS = "cross";
    public static final String STYLE_DOT = "dot";
    public static final String STYLE_CIRCLE = "circle";
    public static final String STYLE_T_SHAPE = "t_shape";
    public static final String STYLE_CROSS_DOT = "cross_dot";
    public static final String STYLE_CUSTOM = "custom";

    private final ModeSetting style;
    private final NumberSetting size;
    private final NumberSetting thickness;
    private final NumberSetting gap;
    private final NumberSetting customScale;
    private final BooleanSetting symmetry;
    private final BooleanSetting outline;
    private final ColorSetting color;
    private final BooleanSetting targetHighlight;
    private final ColorSetting targetColor;
    private final BooleanSetting showInThirdPerson;

    private final boolean[][] customGrid = new boolean[GRID_SIZE][GRID_SIZE];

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
                STYLE_CROSS_DOT,
                STYLE_CUSTOM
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
        this.customScale = addSetting(new NumberSetting(
                "custom_scale",
                "fireclient.setting.crosshair.custom_scale",
                1,
                1,
                4,
                1,
                true
        ));
        this.symmetry = addSetting(new BooleanSetting(
                "symmetry",
                "fireclient.setting.crosshair.symmetry",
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

        // Hide geometric arm settings when in Custom Drawn mode, and show custom scale/symmetry when Custom Drawn
        this.size.visibleWhen(() -> !isCustomDrawnMode());
        this.thickness.visibleWhen(() -> !isCustomDrawnMode());
        this.gap.visibleWhen(() -> !isCustomDrawnMode());
        this.customScale.visibleWhen(this::isCustomDrawnMode);
        this.symmetry.visibleWhen(this::isCustomDrawnMode);

        applyDefaultCustomPattern();
    }

    public boolean isCustomDrawnMode() {
        return STYLE_CUSTOM.equals(style.getValue());
    }

    public void setCustomDrawnMode(boolean enableCustom) {
        style.setValue(enableCustom ? STYLE_CUSTOM : STYLE_CROSS);
    }

    public ModeSetting getStyleSetting() {
        return style;
    }

    public NumberSetting getCustomScaleSetting() {
        return customScale;
    }

    public BooleanSetting getSymmetrySetting() {
        return symmetry;
    }

    public BooleanSetting getOutlineSetting() {
        return outline;
    }

    public ColorSetting getColorSetting() {
        return color;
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

    public boolean getCustomPixel(int x, int y) {
        if (x < 0 || x >= GRID_SIZE || y < 0 || y >= GRID_SIZE) {
            return false;
        }
        return customGrid[y][x];
    }

    public void setCustomPixel(int x, int y, boolean filled) {
        if (x < 0 || x >= GRID_SIZE || y < 0 || y >= GRID_SIZE) {
            return;
        }
        customGrid[y][x] = filled;
        saveConfigQuietly();
    }

    /**
     * Paints a pixel at (x, y) and, when 4-way Symmetry is enabled, automatically mirrors
     * across horizontal, vertical, and diagonal quadrants around center (7, 7).
     */
    public void paintCustomPixel(int x, int y, boolean filled) {
        if (x < 0 || x >= GRID_SIZE || y < 0 || y >= GRID_SIZE) {
            return;
        }
        customGrid[y][x] = filled;
        if (symmetry.isEnabled()) {
            int mx = (GRID_SIZE - 1) - x;
            int my = (GRID_SIZE - 1) - y;
            customGrid[y][mx] = filled;
            customGrid[my][x] = filled;
            customGrid[my][mx] = filled;
        }
        saveConfigQuietly();
    }

    public void clearCustomGrid() {
        for (int y = 0; y < GRID_SIZE; y++) {
            for (int x = 0; x < GRID_SIZE; x++) {
                customGrid[y][x] = false;
            }
        }
        saveConfigQuietly();
    }

    public void resetCustomGrid() {
        applyDefaultCustomPattern();
        saveConfigQuietly();
    }

    @Override
    public void resetSettings() {
        applyDefaultCustomPattern();
        super.resetSettings();
    }

    private void applyDefaultCustomPattern() {
        for (int y = 0; y < GRID_SIZE; y++) {
            for (int x = 0; x < GRID_SIZE; x++) {
                customGrid[y][x] = false;
            }
        }
        // Classic crisp Lunar-style 15x15 cross with 1px center gap
        for (int offset = 2; offset <= 5; offset++) {
            customGrid[GRID_CENTER][GRID_CENTER - offset] = true;
            customGrid[GRID_CENTER][GRID_CENTER + offset] = true;
            customGrid[GRID_CENTER - offset][GRID_CENTER] = true;
            customGrid[GRID_CENTER + offset][GRID_CENTER] = true;
        }
        customGrid[GRID_CENTER][GRID_CENTER] = true;
    }

    public List<String> serializeCustomGrid() {
        List<String> rows = new ArrayList<>(GRID_SIZE);
        for (int y = 0; y < GRID_SIZE; y++) {
            StringBuilder sb = new StringBuilder(GRID_SIZE);
            for (int x = 0; x < GRID_SIZE; x++) {
                sb.append(customGrid[y][x] ? '1' : '0');
            }
            rows.add(sb.toString());
        }
        return rows;
    }

    public void loadCustomGridSilent(List<String> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (int y = 0; y < GRID_SIZE; y++) {
            String row = y < rows.size() && rows.get(y) != null ? rows.get(y) : "";
            for (int x = 0; x < GRID_SIZE; x++) {
                boolean active = x < row.length() && (row.charAt(x) == '1' || row.charAt(x) == '#');
                customGrid[y][x] = active;
            }
        }
    }

    private void saveConfigQuietly() {
        FireClient fc = FireClient.getInstance();
        if (fc != null) {
            fc.saveConfig();
        }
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
     * Renders the configured crosshair centered at (cx, cy). Reused by both in-game HUD,
     * Crosshair settings preview, and the 15x15 Custom Crosshair Editor live preview.
     */
    public void renderAt(DrawContext context, int cx, int cy, int argb) {
        if (context == null) {
            return;
        }
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha == 0) {
            return;
        }

        boolean drawOutline = outline.isEnabled();
        int outlineColor = (alpha << 24);
        String activeStyle = style.getValue();

        if (STYLE_CUSTOM.equals(activeStyle)) {
            renderCustomDrawn(context, cx, cy, argb, outlineColor, drawOutline);
            return;
        }

        int sz = size.getIntValue();
        int th = thickness.getIntValue();
        int gp = gap.getIntValue();

        int halfLow = th / 2;
        int halfHigh = th - halfLow;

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
        fillRectWithOptionalOutline(context, cx - gp - sz, cy - halfLow, cx - gp, cy + halfHigh, argb, outlineColor, drawOutline);
        fillRectWithOptionalOutline(context, cx + gp, cy - halfLow, cx + gp + sz, cy + halfHigh, argb, outlineColor, drawOutline);
        fillRectWithOptionalOutline(context, cx - halfLow, cy + gp, cx + halfHigh, cy + gp + sz, argb, outlineColor, drawOutline);
        if (!STYLE_T_SHAPE.equals(activeStyle)) {
            fillRectWithOptionalOutline(context, cx - halfLow, cy - gp - sz, cx + halfHigh, cy - gp, argb, outlineColor, drawOutline);
        }
        if (STYLE_CROSS_DOT.equals(activeStyle)) {
            fillRectWithOptionalOutline(context, cx - halfLow, cy - halfLow, cx + halfHigh, cy + halfHigh, argb, outlineColor, drawOutline);
        }
    }

    /**
     * Renders the 15x15 Custom Drawn pixel grid centered around cell (7, 7) using crisp DrawContext.fill().
     */
    public void renderCustomDrawn(DrawContext context, int cx, int cy, int argb, int outlineColor, boolean drawOutline) {
        int px = Math.max(1, customScale.getIntValue());
        int originX = cx - GRID_CENTER * px - (px / 2);
        int originY = cy - GRID_CENTER * px - (px / 2);

        if (drawOutline) {
            for (int gy = 0; gy < GRID_SIZE; gy++) {
                int py = originY + gy * px;
                for (int gx = 0; gx < GRID_SIZE; gx++) {
                    if (!customGrid[gy][gx]) {
                        continue;
                    }
                    int pxStart = originX + gx * px;
                    context.fill(pxStart - 1, py - 1, pxStart + px + 1, py + px + 1, outlineColor);
                }
            }
        }

        for (int gy = 0; gy < GRID_SIZE; gy++) {
            int py = originY + gy * px;
            for (int gx = 0; gx < GRID_SIZE; gx++) {
                if (!customGrid[gy][gx]) {
                    continue;
                }
                int pxStart = originX + gx * px;
                context.fill(pxStart, py, pxStart + px, py + px, argb);
            }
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
