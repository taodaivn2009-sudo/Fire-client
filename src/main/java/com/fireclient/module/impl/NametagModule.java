package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;

/**
 * Nametag Customizer module (Minecraft 1.21.4 EntityRenderState compliant):
 * - Show own nametag in Third-Person (F5) via LivingEntityRenderer#hasLabel.
 * - Hide dark nametag backdrop via EntityRenderer#renderLabelIfPresent.
 */
public final class NametagModule extends Module {

    private final BooleanSetting showOwnNametag;
    private final BooleanSetting hideBackground;

    public NametagModule() {
        super(
                "nametag",
                "fireclient.module.nametag.name",
                "fireclient.module.nametag.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.NAMETAG,
                Keybind.none(),
                false
        );

        this.showOwnNametag = addSetting(new BooleanSetting(
                "show_own_nametag",
                "fireclient.setting.nametag.show_own",
                true
        ));
        this.hideBackground = addSetting(new BooleanSetting(
                "hide_background",
                "fireclient.setting.nametag.hide_background",
                false
        ));
    }

    public boolean shouldShowOwnNametag() {
        return isEnabled() && showOwnNametag.isEnabled();
    }

    public boolean shouldHideBackground() {
        return isEnabled() && hideBackground.isEnabled();
    }
}
