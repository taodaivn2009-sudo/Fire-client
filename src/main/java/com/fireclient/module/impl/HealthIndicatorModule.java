package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ModeSetting;

import java.util.List;
import java.util.Locale;

/**
 * Health Indicator combat module: displays numeric health (e.g., "18.5 ❤", green -> yellow -> red,
 * plus gold absorption hearts) above or below LivingEntity nametags.
 * All entity health values are transferred cleanly via LivingEntityRenderState in updateRenderState().
 */
public final class HealthIndicatorModule extends Module {

    public static final String POS_BELOW = "below";
    public static final String POS_ABOVE = "above";

    private final BooleanSetting showMobs;
    private final ModeSetting position;
    private final BooleanSetting showBackground;

    public HealthIndicatorModule() {
        super(
                "health_indicator",
                "fireclient.module.health_indicator.name",
                "fireclient.module.health_indicator.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.HEALTH_INDICATOR,
                Keybind.none(),
                false
        );

        this.showMobs = addSetting(new BooleanSetting(
                "show_mobs",
                "fireclient.setting.health_indicator.show_mobs",
                false
        ));
        this.position = addSetting(new ModeSetting(
                "position",
                "fireclient.setting.health_indicator.position",
                POS_BELOW,
                List.of(POS_BELOW, POS_ABOVE),
                "fireclient.setting.health_indicator.pos"
        ));
        this.showBackground = addSetting(new BooleanSetting(
                "show_background",
                "fireclient.setting.health_indicator.show_background",
                true
        ));
    }

    public boolean isShowMobs() {
        return showMobs.isEnabled();
    }

    public boolean isPositionAbove() {
        return POS_ABOVE.equalsIgnoreCase(position.getValue());
    }

    public boolean isShowBackground() {
        return showBackground.isEnabled();
    }

    public String formatHealthText(float health) {
        float clamped = Math.max(0.0f, health);
        return String.format(Locale.ROOT, "%.1f \u2764", clamped);
    }

    public String formatAbsorptionText(float absorption) {
        return String.format(Locale.ROOT, " +%.1f \u2764", Math.max(0.0f, absorption));
    }

    /**
     * Color-codes remaining health ratio: green (>=60%), yellow (30%-59%), red (<30%).
     */
    public int resolveHealthColorArgb(float health, float maxHealth) {
        float safeMax = Math.max(1.0f, maxHealth);
        float ratio = Math.max(0.0f, Math.min(1.0f, health / safeMax));
        if (ratio >= 0.60f) {
            return 0xFF55FF55;
        }
        if (ratio >= 0.30f) {
            return 0xFFFFFF55;
        }
        return 0xFFFF5555;
    }

    public int getAbsorptionColorArgb() {
        return 0xFFFFCC33;
    }
}
