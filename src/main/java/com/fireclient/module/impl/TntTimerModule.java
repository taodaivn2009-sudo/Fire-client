package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;

import java.util.Locale;

/**
 * TNT Timer PvP module: displays the live countdown (fuse / 20.0f rounded to 2 decimal places)
 * above primed TNT entities with dynamic green -> yellow -> red color transitions.
 *
 * Uses Minecraft 1.21.4 TntEntityRenderState#fuse inside TntEntityRendererMixin
 * (never retains a TntEntity reference during the render pass).
 */
public final class TntTimerModule extends Module {

    private final BooleanSetting showBackground;

    public TntTimerModule() {
        super(
                "tnt_timer",
                "fireclient.module.tnt_timer.name",
                "fireclient.module.tnt_timer.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.TNT_TIMER,
                Keybind.none(),
                false
        );

        this.showBackground = addSetting(new BooleanSetting(
                "show_background",
                "fireclient.setting.tnt_timer.background",
                true
        ));
    }

    public boolean isShowBackground() {
        return showBackground.isEnabled();
    }

    public String formatSeconds(float fuseTicks) {
        float seconds = Math.max(0.0f, fuseTicks / 20.0f);
        return String.format(Locale.ROOT, "%.2f", seconds);
    }

    public int resolveColorArgb(float fuseTicks) {
        float seconds = Math.max(0.0f, fuseTicks / 20.0f);
        if (seconds > 2.5f) {
            return 0xFF55FF55; // Safe green
        }
        if (seconds > 1.0f) {
            return 0xFFFFFF55; // Warning yellow
        }
        return 0xFFFF5555; // Imminent red
    }
}
