package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.ColorSetting;

/**
 * Hit Color PvP module: customizes the RGB color and opacity (alpha) of Minecraft's
 * entity damage overlay texture.
 *
 * Sodium 0.6.13 & MobileGlues safe: OverlayTextureMixin compares getOverlayTextureArgb()
 * against the last uploaded value and ONLY re-uploads the 16x16 NativeImageBackedTexture
 * when the color/alpha changes or the module toggles/revokes.
 */
public final class HitColorModule extends Module {

    /**
     * Minecraft 1.21.4 vanilla hurt overlay ARGB value (-1291911168 = 0xB2FF0000).
     * Note: entity shader mixes via mix(overlayColor.rgb, base.rgb, overlayColor.a),
     * so overlayColor.a = 0xB2 (178/255 ~= 0.70) yields ~30% visible red tint.
     */
    public static final int VANILLA_HURT_OVERLAY_ARGB = 0xB2FF0000;

    private final ColorSetting color;

    public HitColorModule() {
        super(
                "hit_color",
                "fireclient.module.hit_color.name",
                "fireclient.module.hit_color.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.HIT_COLOR,
                Keybind.none(),
                false
        );

        // Default: vibrant crimson-orange hit flash at ~35% visible opacity (alpha 90/255)
        this.color = addSetting(new ColorSetting(
                "color",
                "fireclient.setting.hit_color.color",
                255, 64, 32, 90
        ));
    }

    /**
     * Converts user RGBA (where alpha 0 = invisible, 255 = solid color) into Minecraft's
     * OverlayTexture ARGB format (where shader alpha = 255 - userAlpha).
     */
    public int getOverlayTextureArgb() {
        if (!isEnabled()) {
            return VANILLA_HURT_OVERLAY_ARGB;
        }
        int shaderAlpha = 255 - color.getAlpha();
        return ((shaderAlpha & 0xFF) << 24)
                | ((color.getRed() & 0xFF) << 16)
                | ((color.getGreen() & 0xFF) << 8)
                | (color.getBlue() & 0xFF);
    }
}
