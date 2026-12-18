package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.lwjgl.glfw.GLFW;

/**
 * Scrollable Tooltips module: smoothly scrolls tall item tooltips vertically via
 * mouse wheel or Up/Down arrow keys, automatically resetting to 0 when pointing
 * at a different item/slot or closing the screen.
 */
public final class ScrollableTooltipsModule extends Module {

    private static final long TOOLTIP_ACTIVE_WINDOW_MS = 250L;
    private static final int TOP_MARGIN_PX = 6;
    private static final int BOTTOM_MARGIN_PX = 6;

    private final NumberSetting scrollStep;
    private final BooleanSetting smoothScroll;

    private double targetScrollY = 0.0;
    private double currentScrollY = 0.0;
    private int lastTooltipKey = 0;
    private long lastRenderMs = 0L;
    private long lastAnimNano = 0L;
    private boolean lastOverflowed = false;
    private int lastMinScrollY = 0;

    public ScrollableTooltipsModule() {
        super(
                "scrollable_tooltips",
                "fireclient.module.scrollable_tooltips.name",
                "fireclient.module.scrollable_tooltips.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.SCROLLABLE_TOOLTIPS,
                Keybind.none(),
                true
        );

        this.scrollStep = addSetting(new NumberSetting(
                "scroll_step",
                "fireclient.setting.scrollable_tooltips.scroll_step",
                18.0,
                8.0,
                40.0,
                2.0,
                true,
                "px"
        ));
        this.smoothScroll = addSetting(new BooleanSetting(
                "smooth_scroll",
                "fireclient.setting.scrollable_tooltips.smooth_scroll",
                true
        ));
    }

    @Override
    public void onDisable() {
        resetScroll();
    }

    public void resetScroll() {
        this.targetScrollY = 0.0;
        this.currentScrollY = 0.0;
        this.lastTooltipKey = 0;
        this.lastOverflowed = false;
        this.lastMinScrollY = 0;
        this.lastAnimNano = 0L;
    }

    public boolean isTooltipScrollActive() {
        return isEnabled()
                && lastOverflowed
                && (System.currentTimeMillis() - lastRenderMs) <= TOOLTIP_ACTIVE_WINDOW_MS;
    }

    /**
     * Handles mouse wheel scrolling while a tall tooltip is rendered.
     * Returns true if the scroll event was consumed by the tooltip.
     */
    public boolean onScreenScroll(double verticalDelta) {
        if (!isTooltipScrollActive() || verticalDelta == 0.0) {
            return false;
        }
        double step = scrollStep.getValue();
        targetScrollY = clampScroll(targetScrollY + verticalDelta * step);
        if (!smoothScroll.isEnabled()) {
            currentScrollY = targetScrollY;
        }
        return true;
    }

    /**
     * Handles Up/Down arrow key scrolling while a tall tooltip is rendered.
     * Returns true if the key event was consumed by the tooltip.
     */
    public boolean onScreenKeyPress(int keyCode) {
        if (!isTooltipScrollActive()) {
            return false;
        }
        double step = scrollStep.getValue();
        if (keyCode == GLFW.GLFW_KEY_UP) {
            targetScrollY = clampScroll(targetScrollY + step);
            if (!smoothScroll.isEnabled()) {
                currentScrollY = targetScrollY;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            targetScrollY = clampScroll(targetScrollY - step);
            if (!smoothScroll.isEnabled()) {
                currentScrollY = targetScrollY;
            }
            return true;
        }
        return false;
    }

    /**
     * Adjusts the positioned tooltip coordinate when the tooltip height exceeds the screen height.
     */
    public Vector2ic adjustTooltipPosition(
            Vector2ic basePos,
            int screenHeight,
            int tooltipHeight,
            int tooltipKey
    ) {
        if (!isEnabled() || basePos == null) {
            return basePos;
        }

        long nowMs = System.currentTimeMillis();
        if (tooltipKey != lastTooltipKey || (nowMs - lastRenderMs) > TOOLTIP_ACTIVE_WINDOW_MS) {
            targetScrollY = 0.0;
            currentScrollY = 0.0;
            lastTooltipKey = tooltipKey;
            lastAnimNano = System.nanoTime();
        }
        lastRenderMs = nowMs;

        int availableHeight = screenHeight - TOP_MARGIN_PX - BOTTOM_MARGIN_PX;
        if (tooltipHeight <= availableHeight) {
            lastOverflowed = false;
            lastMinScrollY = 0;
            targetScrollY = 0.0;
            currentScrollY = 0.0;
            return basePos;
        }

        lastOverflowed = true;
        lastMinScrollY = availableHeight - tooltipHeight; // Negative value
        targetScrollY = clampScroll(targetScrollY);

        long nowNano = System.nanoTime();
        if (smoothScroll.isEnabled()) {
            double dt = lastAnimNano > 0L ? Math.min(0.1, (nowNano - lastAnimNano) / 1_000_000_000.0) : 0.016;
            double factor = Math.min(1.0, dt * 18.0);
            currentScrollY += (targetScrollY - currentScrollY) * factor;
            if (Math.abs(targetScrollY - currentScrollY) < 0.25) {
                currentScrollY = targetScrollY;
            }
        } else {
            currentScrollY = targetScrollY;
        }
        lastAnimNano = nowNano;
        currentScrollY = clampScroll(currentScrollY);

        int shiftedY = TOP_MARGIN_PX + (int) Math.round(currentScrollY);
        return new Vector2i(basePos.x(), shiftedY);
    }

    private double clampScroll(double value) {
        if (value > 0.0) {
            return 0.0;
        }
        if (value < lastMinScrollY) {
            return lastMinScrollY;
        }
        return value;
    }
}
