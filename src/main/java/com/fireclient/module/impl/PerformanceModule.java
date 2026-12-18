package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Lightweight, client-side Performance (FPS Boost) module for Minecraft 1.21.4.
 * Designed to be 100% compatible with Sodium, Lithium, and ImmediatelyFast by strictly
 * using spawn-time particle culling, visual toggles, and InactivityFpsLimiter hooks
 * without touching low-level chunk/OpenGL rendering pipelines.
 */
public final class PerformanceModule extends Module {

    private final BooleanSetting disableAllParticles;
    private final BooleanSetting particleDistanceLimit;
    private final NumberSetting particleMaxDistance;
    private final BooleanSetting hideBlockBreakParticles;

    private final BooleanSetting hideEntityShadows;
    private final BooleanSetting hideEnchantGlint;
    private final BooleanSetting hideWeather;

    private final BooleanSetting limitUnfocusedFps;
    private final NumberSetting unfocusedFpsCap;

    public PerformanceModule() {
        super(
                "performance",
                "fireclient.module.performance.name",
                "fireclient.module.performance.desc",
                ModuleCategory.MISC,
                ModuleIcon.PERFORMANCE,
                Keybind.none(),
                true
        );

        // A. Particle Control
        this.disableAllParticles = addSetting(new BooleanSetting(
                "disable_all_particles",
                "fireclient.setting.performance.disable_all_particles",
                false
        ));
        this.particleDistanceLimit = addSetting(new BooleanSetting(
                "particle_distance_limit",
                "fireclient.setting.performance.particle_distance_limit",
                false
        ));
        this.particleMaxDistance = addSetting(new NumberSetting(
                "particle_max_distance",
                "fireclient.setting.performance.particle_max_distance",
                8.0,
                64.0,
                24.0,
                1.0,
                " blocks"
        ));
        this.hideBlockBreakParticles = addSetting(new BooleanSetting(
                "hide_block_break_particles",
                "fireclient.setting.performance.hide_block_break_particles",
                false
        ));

        // B. Entity Shadows
        this.hideEntityShadows = addSetting(new BooleanSetting(
                "hide_entity_shadows",
                "fireclient.setting.performance.hide_entity_shadows",
                false
        ));

        // C. Enchantment Glint
        this.hideEnchantGlint = addSetting(new BooleanSetting(
                "hide_enchant_glint",
                "fireclient.setting.performance.hide_enchant_glint",
                false
        ));

        // D. Weather (Rain & Snow)
        this.hideWeather = addSetting(new BooleanSetting(
                "hide_weather",
                "fireclient.setting.performance.hide_weather",
                false
        ));

        // E. Unfocused FPS Limit
        this.limitUnfocusedFps = addSetting(new BooleanSetting(
                "limit_unfocused_fps",
                "fireclient.setting.performance.limit_unfocused_fps",
                true
        ));
        this.unfocusedFpsCap = addSetting(new NumberSetting(
                "unfocused_fps_cap",
                "fireclient.setting.performance.unfocused_fps_cap",
                10.0,
                60.0,
                20.0,
                5.0,
                " FPS"
        ));
    }

    public boolean shouldCancelParticleSpawn(double x, double y, double z) {
        if (!isEnabled()) {
            return false;
        }
        if (disableAllParticles.isEnabled()) {
            return true;
        }
        if (particleDistanceLimit.isEnabled()) {
            return exceedsParticleDistance(x, y, z);
        }
        return false;
    }

    public boolean shouldCancelBlockBreakParticle(BlockPos pos) {
        if (!isEnabled()) {
            return false;
        }
        if (disableAllParticles.isEnabled() || hideBlockBreakParticles.isEnabled()) {
            return true;
        }
        if (pos != null && particleDistanceLimit.isEnabled()) {
            return exceedsParticleDistance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }
        return false;
    }

    private boolean exceedsParticleDistance(double x, double y, double z) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return false;
        }
        Vec3d origin = null;
        if (client.gameRenderer != null) {
            Camera camera = client.gameRenderer.getCamera();
            if (camera != null) {
                origin = camera.getPos();
            }
        }
        if (origin == null && client.player != null) {
            origin = client.player.getPos();
        }
        if (origin == null) {
            return false;
        }
        double maxDist = particleMaxDistance.getValue();
        return origin.squaredDistanceTo(x, y, z) > (maxDist * maxDist);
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

    public boolean shouldLimitUnfocusedFps() {
        return isEnabled() && limitUnfocusedFps.isEnabled();
    }

    public int getUnfocusedFpsCap() {
        return Math.max(10, Math.min(60, unfocusedFpsCap.getIntValue()));
    }
}
