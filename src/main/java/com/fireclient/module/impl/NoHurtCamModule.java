package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.NumberSetting;

/**
 * No Hurt Cam PvP module: scales Minecraft's GameRenderer#tiltViewWhenHurt camera shake
 * from 0% (completely disabled, default) up to 100% (vanilla).
 */
public final class NoHurtCamModule extends Module {

    private final NumberSetting intensity;

    public NoHurtCamModule() {
        super(
                "no_hurt_cam",
                "fireclient.module.no_hurt_cam.name",
                "fireclient.module.no_hurt_cam.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.NO_HURT_CAM,
                Keybind.none(),
                false
        );

        this.intensity = addSetting(new NumberSetting(
                "intensity",
                "fireclient.setting.no_hurt_cam.intensity",
                0.0,
                0.0,
                100.0,
                5.0,
                true,
                "%"
        ));
    }

    public float getIntensityScale() {
        return Math.max(0.0f, Math.min(1.0f, intensity.getFloatValue() / 100.0f));
    }
}
