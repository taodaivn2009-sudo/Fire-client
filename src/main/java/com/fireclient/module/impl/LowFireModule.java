package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.NumberSetting;

/**
 * Low Fire PvP module: lowers the first-person burning fire overlay by a configurable
 * vertical offset (0.0 to 0.5, default 0.30) to keep center vision unobstructed.
 */
public final class LowFireModule extends Module {

    private final NumberSetting offset;

    public LowFireModule() {
        super(
                "low_fire",
                "fireclient.module.low_fire.name",
                "fireclient.module.low_fire.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.LOW_FIRE,
                Keybind.none(),
                false
        );

        this.offset = addSetting(new NumberSetting(
                "offset",
                "fireclient.setting.low_fire.offset",
                0.30,
                0.0,
                0.50,
                0.02,
                false
        ));
    }

    public float getOffset() {
        return offset.getFloatValue();
    }
}
