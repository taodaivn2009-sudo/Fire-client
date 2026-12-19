package com.fireclient.module;

import com.fireclient.input.Keybind;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Extensible base class for draggable on-screen HUD widgets.
 * Supports assigning a primary Mod Menu category (Combat, Survival, HUD, etc.) while
 * automatically registering into FireHudEditorScreen for drag-drop & scaling.
 */
public abstract class HudModule extends Module {

    private final double defaultHudX;
    private final double defaultHudY;

    private double hudX;
    private double hudY;

    protected final BooleanSetting showBackground;
    protected final NumberSetting hudScale;

    protected HudModule(
            String id,
            String nameKey,
            String descriptionKey,
            ModuleIcon icon,
            Keybind defaultKeybind,
            boolean defaultEnabled,
            double defaultHudX,
            double defaultHudY
    ) {
        this(id, nameKey, descriptionKey, ModuleCategory.HUD, icon, defaultKeybind, defaultEnabled, defaultHudX, defaultHudY);
    }

    protected HudModule(
            String id,
            String nameKey,
            String descriptionKey,
            ModuleCategory category,
            ModuleIcon icon,
            Keybind defaultKeybind,
            boolean defaultEnabled,
            double defaultHudX,
            double defaultHudY
    ) {
        super(id, nameKey, descriptionKey, category != null ? category : ModuleCategory.HUD, icon, defaultKeybind, defaultEnabled);
        this.defaultHudX = clampRatio(defaultHudX);
        this.defaultHudY = clampRatio(defaultHudY);
        this.hudX = this.defaultHudX;
        this.hudY = this.defaultHudY;

        this.showBackground = addSetting(new BooleanSetting(
                "show_background",
                "fireclient.setting.hud.background",
                true
        ));
        this.hudScale = addSetting(new NumberSetting(
                "hud_scale",
                "fireclient.setting.hud.scale",
                1.0,
                0.6,
                2.0,
                0.1,
                false,
                "x"
        ));
    }

    private static double clampRatio(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return 0.05;
        }
        return Math.max(0.0, Math.min(1.0, v));
    }

    public double getHudXRatio() {
        return hudX;
    }

    public double getHudYRatio() {
        return hudY;
    }

    public float getHudScale() {
        return hudScale.getFloatValue();
    }

    public void adjustHudScale(double delta) {
        hudScale.setValue(hudScale.getValue() + delta);
    }

    public boolean isShowBackground() {
        return showBackground.isEnabled();
    }

    public void setHudPositionSilent(double xRatio, double yRatio) {
        this.hudX = clampRatio(xRatio);
        this.hudY = clampRatio(yRatio);
    }

    public void setHudPixelPosition(int pixelX, int pixelY, int screenWidth, int screenHeight, int boxW, int boxH) {
        int maxX = Math.max(1, screenWidth - Math.max(1, boxW));
        int maxY = Math.max(1, screenHeight - Math.max(1, boxH));
        int clampedX = Math.max(0, Math.min(maxX, pixelX));
        int clampedY = Math.max(0, Math.min(maxY, pixelY));
        this.hudX = (double) clampedX / maxX;
        this.hudY = (double) clampedY / maxY;
    }

    public int getHudPixelX(int screenWidth, int boxW) {
        int maxX = Math.max(0, screenWidth - Math.max(1, boxW));
        return (int) Math.round(hudX * maxX);
    }

    public int getHudPixelY(int screenHeight, int boxH) {
        int maxY = Math.max(0, screenHeight - Math.max(1, boxH));
        return (int) Math.round(hudY * maxY);
    }

    public void resetHudPosition() {
        this.hudX = defaultHudX;
        this.hudY = defaultHudY;
        this.hudScale.reset();
        saveNow();
    }

    public int getScaledWidth(MinecraftClient client) {
        return Math.max(24, Math.round(getBaseWidth(client) * getHudScale()));
    }

    public int getScaledHeight(MinecraftClient client) {
        return Math.max(14, Math.round(getBaseHeight(client) * getHudScale()));
    }

    public abstract int getBaseWidth(MinecraftClient client);

    public abstract int getBaseHeight(MinecraftClient client);

    public final void renderHud(DrawContext context, MinecraftClient client, boolean editing) {
        if (context == null || client == null) {
            return;
        }
        int sw = context.getScaledWindowWidth();
        int sh = context.getScaledWindowHeight();
        int scaledW = getScaledWidth(client);
        int scaledH = getScaledHeight(client);
        int x = getHudPixelX(sw, scaledW);
        int y = getHudPixelY(sh, scaledH);
        float scale = getHudScale();

        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        renderContent(context, client, editing);
        context.getMatrices().pop();
    }

    /**
     * Resolves a HUD text color taking {@code ThemeManager.isSyncHudAccent()} into account.
     */
    protected final int resolveHudTextColor(com.fireclient.setting.ColorSetting setting) {
        return com.fireclient.ui.FireTheme.resolveHudTextColor(setting != null ? setting.getArgb() : 0xFFFFFFFF);
    }

    /**
     * Resolves an explicit ARGB HUD text color taking {@code ThemeManager.isSyncHudAccent()} into account.
     */
    protected final int resolveHudTextColor(int configuredArgb) {
        return com.fireclient.ui.FireTheme.resolveHudTextColor(configuredArgb);
    }

    /**
     * Renders HUD content at local origin (0, 0) using unscaled base dimensions.
     */
    protected abstract void renderContent(DrawContext context, MinecraftClient client, boolean editing);
}
