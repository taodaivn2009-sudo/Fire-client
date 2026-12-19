package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/**
 * Draggable horizontal sliding compass bar HUD (Direction HUD).
 * Smoothly tracks player yaw across N, NE, E, SE, S, SW, W, NW with optional degree readout.
 */
public final class DirectionHudModule extends HudModule {

    private static final String[] DIRECTIONS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private static final float[] DIRECTION_YAWS = {0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f};
    private static final float VISIBLE_ARC_DEGREES = 150.0f;

    private final BooleanSetting showDegrees;
    private final NumberSetting barWidth;
    private final ColorSetting textColor;
    private final ColorSetting accentColor;

    public DirectionHudModule() {
        super(
                "direction_hud",
                "fireclient.module.direction_hud.name",
                "fireclient.module.direction_hud.desc",
                ModuleCategory.HUD,
                ModuleIcon.DIRECTION_HUD,
                Keybind.none(),
                false,
                0.5,
                0.015
        );

        this.showDegrees = addSetting(new BooleanSetting(
                "show_degrees",
                "fireclient.setting.direction_hud.show_degrees",
                true
        ));
        this.barWidth = addSetting(new NumberSetting(
                "bar_width",
                "fireclient.setting.direction_hud.bar_width",
                160.0,
                100.0,
                240.0,
                10.0,
                true,
                "px"
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.direction_hud.text_color",
                255, 255, 255, 255
        ));
        this.accentColor = addSetting(new ColorSetting(
                "accent_color",
                "fireclient.setting.direction_hud.accent_color",
                255, 190, 60, 255
        ));
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        return Math.max(100, barWidth.getIntValue());
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        return showDegrees.isEnabled() ? 30 : 20;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null || client.textRenderer == null) {
            return;
        }

        int w = getBaseWidth(client);
        int h = getBaseHeight(client);
        int barH = 19;

        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }

        float rawYaw = 180.0f;
        if (client.player != null) {
            float tickDelta = client.getRenderTickCounter() != null
                    ? client.getRenderTickCounter().getTickDelta(true)
                    : 1.0f;
            rawYaw = MathHelper.lerp(tickDelta, client.player.prevYaw, client.player.getYaw());
        }

        float normalizedYaw = ((rawYaw % 360.0f) + 360.0f) % 360.0f;
        float centerX = w * 0.5f;
        float halfInnerW = Math.max(16.0f, w * 0.5f - 6.0f);
        float pxPerDeg = (halfInnerW * 2.0f) / VISIBLE_ARC_DEGREES;

        int accentArgb = resolveHudTextColor(accentColor);
        int baseTextArgb = resolveHudTextColor(textColor);

        // Subtle baseline & center marker caret
        context.fill(5, barH - 2, w - 5, barH - 1, applyAlpha(baseTextArgb, 0.22f));
        int cx = Math.round(centerX);
        context.fill(cx - 2, 1, cx + 3, 2, accentArgb);
        context.fill(cx - 1, 2, cx + 2, 3, accentArgb);
        context.fill(cx, 3, cx + 1, 4, accentArgb);

        // Minor 15-degree tick marks
        for (int deg = 0; deg < 360; deg += 15) {
            if (deg % 45 == 0) {
                continue;
            }
            float delta = MathHelper.wrapDegrees(deg - normalizedYaw);
            float xPos = centerX + delta * pxPerDeg;
            float distRatio = Math.abs(xPos - centerX) / halfInnerW;
            if (distRatio > 0.96f) {
                continue;
            }
            float edgeFade = MathHelper.clamp((1.0f - distRatio) * 3.5f, 0.0f, 1.0f);
            int ix = Math.round(xPos);
            int tickCol = applyAlpha(baseTextArgb, 0.45f * edgeFade);
            context.fill(ix, barH - 5, ix + 1, barH - 2, tickCol);
        }

        // Cardinal & intercardinal labels (N, NE, E, SE, S, SW, W, NW)
        for (int i = 0; i < DIRECTIONS.length; i++) {
            float delta = MathHelper.wrapDegrees(DIRECTION_YAWS[i] - normalizedYaw);
            float xPos = centerX + delta * pxPerDeg;
            float distRatio = Math.abs(xPos - centerX) / halfInnerW;
            if (distRatio > 0.92f) {
                continue;
            }
            float edgeFade = MathHelper.clamp((1.0f - distRatio) * 3.2f, 0.0f, 1.0f);
            int alpha = Math.round(edgeFade * 255.0f);
            if (alpha < 20) {
                continue;
            }

            String label = DIRECTIONS[i];
            boolean cardinal = label.length() == 1;
            int labelW = client.textRenderer.getWidth(label);
            int drawX = Math.round(xPos - labelW * 0.5f);
            if (drawX < 3 || drawX + labelW > w - 3) {
                continue;
            }

            int col = cardinal
                    ? applyAlpha(accentArgb, edgeFade)
                    : applyAlpha(baseTextArgb, 0.85f * edgeFade);
            context.drawTextWithShadow(client.textRenderer, label, drawX, 6, col);

            int tickX = Math.round(xPos);
            context.fill(tickX, barH - 4, tickX + 1, barH - 1, col);
        }

        // Optional numeric compass bearing (0° = N, 90° = E, 180° = S, 270° = W)
        if (showDegrees.isEnabled()) {
            int bearing = Math.round((normalizedYaw + 180.0f) % 360.0f) % 360;
            String degText = bearing + "\u00B0";
            context.drawCenteredTextWithShadow(
                    client.textRenderer,
                    degText,
                    cx,
                    barH + 1,
                    baseTextArgb
            );
        }
    }

    private static int applyAlpha(int argb, float factor) {
        int origA = (argb >>> 24) & 0xFF;
        int scaledA = MathHelper.clamp(Math.round(origA * factor), 0, 255);
        return (scaledA << 24) | (argb & 0x00FFFFFF);
    }
}
