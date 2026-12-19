package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;

/**
 * Menu Blur visual module leveraging Minecraft 1.21.4's built-in GUI blur pipeline
 * (zero custom post-processing shaders — fully safe on MobileGlues/Mali-G68 and Sodium 0.6.13).
 * Controls blur enablement, built-in blur radius (1-10), and GUI backdrop darkness opacity.
 */
public final class MenuBlurModule extends Module {

    private final BooleanSetting blurEnabled;
    private final NumberSetting blurStrength;
    private final NumberSetting overlayDarkness;

    public MenuBlurModule() {
        super(
                "menu_blur",
                "fireclient.module.menu_blur.name",
                "fireclient.module.menu_blur.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.MENU_BLUR,
                Keybind.none(),
                false
        );

        this.blurEnabled = addSetting(new BooleanSetting(
                "blur_enabled",
                "fireclient.setting.menu_blur.blur_enabled",
                true
        ));
        this.blurStrength = addSetting(new NumberSetting(
                "blur_strength",
                "fireclient.setting.menu_blur.blur_strength",
                5.0,
                1.0,
                10.0,
                1.0,
                true,
                ""
        ));
        this.overlayDarkness = addSetting(new NumberSetting(
                "overlay_darkness",
                "fireclient.setting.menu_blur.overlay_darkness",
                55.0,
                0.0,
                90.0,
                5.0,
                true,
                "%"
        ));
    }

    public boolean isBlurEnabled() {
        return blurEnabled.isEnabled();
    }

    public int getBlurStrength() {
        return Math.max(1, Math.min(10, blurStrength.getIntValue()));
    }

    public int getOverlayTopArgb() {
        int alpha = Math.max(0, Math.min(230, Math.round((overlayDarkness.getFloatValue() / 100.0f) * 255.0f)));
        return (alpha << 24) | 0x0C0608;
    }

    public int getOverlayBottomArgb() {
        int alpha = Math.max(0, Math.min(245, Math.round((overlayDarkness.getFloatValue() / 100.0f) * 255.0f) + 12));
        return (alpha << 24) | 0x12080A;
    }
}
