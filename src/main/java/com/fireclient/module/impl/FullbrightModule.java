package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.NumberSetting;

/**
 * Fullbright visual module: overrides the gamma read inside LightmapTextureManager#update
 * up to 15.0f without ever writing out-of-range gamma (> 1.0) into options.txt.
 */
public final class FullbrightModule extends Module {

    private final NumberSetting brightnessStrength;

    public FullbrightModule() {
        super(
                "fullbright",
                "fireclient.module.fullbright.name",
                "fireclient.module.fullbright.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.FULLBRIGHT,
                Keybind.none(),
                false
        );

        this.brightnessStrength = addSetting(new NumberSetting(
                "strength",
                "fireclient.setting.fullbright.strength",
                100.0,
                25.0,
                100.0,
                5.0,
                true,
                "%"
        ));
    }

    /**
     * Maps configured strength (25% - 100%) to effective gamma (3.75 - 15.0) strictly in-memory.
     */
    public double getEffectiveGamma() {
        double ratio = Math.max(0.25, Math.min(1.0, brightnessStrength.getValue() / 100.0));
        return 15.0 * ratio;
    }
}
