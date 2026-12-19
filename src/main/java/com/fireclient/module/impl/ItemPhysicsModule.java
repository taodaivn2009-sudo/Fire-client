package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;

/**
 * Lightweight Item Physics visual module:
 * Dropped items resting on the ground (onGround == true) lay flat against the surface instead of
 * floating and bobbing; airborne items tumble gently over time.
 * All per-entity physics data is transferred cleanly via ItemEntityRenderState in updateRenderState().
 */
public final class ItemPhysicsModule extends Module {

    private final BooleanSetting flatOnGround;
    private final NumberSetting airSpinSpeed;

    public ItemPhysicsModule() {
        super(
                "item_physics",
                "fireclient.module.item_physics.name",
                "fireclient.module.item_physics.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.ITEM_PHYSICS,
                Keybind.none(),
                false
        );

        this.flatOnGround = addSetting(new BooleanSetting(
                "flat_on_ground",
                "fireclient.setting.item_physics.flat_on_ground",
                true
        ));
        this.airSpinSpeed = addSetting(new NumberSetting(
                "air_spin_speed",
                "fireclient.setting.item_physics.air_spin_speed",
                1.0,
                0.0,
                3.0,
                0.2,
                false,
                "x"
        ));
    }

    public boolean isFlatOnGround() {
        return flatOnGround.isEnabled();
    }

    public float getAirSpinSpeed() {
        return airSpinSpeed.getFloatValue();
    }
}
