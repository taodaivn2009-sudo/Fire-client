package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/**
 * Lightweight FPS Boost module for Minecraft 1.21.4 (100% Sodium, Lithium, and ImmediatelyFast safe).
 * Provides visual effect load reduction (shadows, enchant glint, weather) and optional opt-in
 * render distance management that never alters vanilla settings unless explicitly enabled.
 */
public final class PerformanceModule extends Module {

    private final BooleanSetting hideEntityShadows;
    private final BooleanSetting hideEnchantGlint;
    private final BooleanSetting hideWeather;
    private final BooleanSetting manageRenderDistance;
    private final NumberSetting targetRenderDistance;

    private Integer savedVanillaRenderDistance = null;

    public PerformanceModule() {
        super(
                "performance",
                "fireclient.module.performance.name",
                "fireclient.module.performance.desc",
                ModuleCategory.PERFORMANCE,
                ModuleIcon.PERFORMANCE,
                Keybind.none(),
                true
        );

        this.hideEntityShadows = addSetting(new BooleanSetting(
                "hide_entity_shadows",
                "fireclient.setting.performance.hide_entity_shadows",
                false
        ));
        this.hideEnchantGlint = addSetting(new BooleanSetting(
                "hide_enchant_glint",
                "fireclient.setting.performance.hide_enchant_glint",
                false
        ));
        this.hideWeather = addSetting(new BooleanSetting(
                "hide_weather",
                "fireclient.setting.performance.hide_weather",
                false
        ));
        this.manageRenderDistance = addSetting(new BooleanSetting(
                "manage_render_distance",
                "fireclient.setting.performance.manage_render_distance",
                false
        ));
        this.targetRenderDistance = addSetting(new NumberSetting(
                "target_render_distance",
                "fireclient.setting.performance.target_render_distance",
                12.0,
                2.0,
                32.0,
                1.0,
                true,
                " ch"
        ));
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client == null || client.options == null || client.options.getViewDistance() == null) {
            return;
        }
        if (isEnabled() && manageRenderDistance.isEnabled()) {
            int current = client.options.getViewDistance().getValue();
            if (savedVanillaRenderDistance == null) {
                savedVanillaRenderDistance = current;
            }
            int desired = Math.max(2, Math.min(32, targetRenderDistance.getIntValue()));
            if (current != desired) {
                client.options.getViewDistance().setValue(desired);
            }
        } else if (savedVanillaRenderDistance != null) {
            restoreVanillaRenderDistance(client);
        }
    }

    @Override
    public void onDisable() {
        restoreVanillaRenderDistance(MinecraftClient.getInstance());
    }

    @Override
    public void onShutdown(MinecraftClient client) {
        restoreVanillaRenderDistance(client);
    }

    private void restoreVanillaRenderDistance(MinecraftClient client) {
        if (savedVanillaRenderDistance == null) {
            return;
        }
        if (client != null && client.options != null && client.options.getViewDistance() != null) {
            int restored = Math.max(2, Math.min(32, savedVanillaRenderDistance));
            client.options.getViewDistance().setValue(restored);
        }
        savedVanillaRenderDistance = null;
    }

    public boolean shouldHideEntityShadows() {
        return isEnabled() && hideEntityShadows.isEnabled();
    }

    public boolean shouldHideEnchantGlint() {
        return isEnabled() && hideEnchantGlint.isEnabled();
    }

    public boolean shouldHideWeather() {
        return isEnabled() && hideWeather.isEnabled();
    }
}
