package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Particle Optimizer module: provides Low / Medium / High / Custom presets plus
 * spawn-time distance culling and block-break particle filtering (100% Sodium/Iris safe).
 */
public final class ParticleOptimizerModule extends Module {

    public static final String LEVEL_HIGH = "high";
    public static final String LEVEL_MEDIUM = "medium";
    public static final String LEVEL_LOW = "low";
    public static final String LEVEL_CUSTOM = "custom";

    private final ModeSetting level;
    private final BooleanSetting disableAllParticles;
    private final BooleanSetting particleDistanceLimit;
    private final NumberSetting particleMaxDistance;
    private final BooleanSetting hideBlockBreakParticles;

    private int spawnCounter = 0;

    public ParticleOptimizerModule() {
        super(
                "particle_optimizer",
                "fireclient.module.particle_optimizer.name",
                "fireclient.module.particle_optimizer.desc",
                ModuleCategory.PERFORMANCE,
                ModuleIcon.PARTICLES,
                Keybind.none(),
                true
        );

        this.level = addSetting(new ModeSetting(
                "level",
                "fireclient.setting.particles.level",
                "fireclient.setting.particles.level",
                LEVEL_MEDIUM,
                LEVEL_HIGH,
                LEVEL_MEDIUM,
                LEVEL_LOW,
                LEVEL_CUSTOM
        ));
        this.disableAllParticles = addSetting(new BooleanSetting(
                "disable_all_particles",
                "fireclient.setting.performance.disable_all_particles",
                false
        ));
        this.particleDistanceLimit = addSetting(new BooleanSetting(
                "particle_distance_limit",
                "fireclient.setting.performance.particle_distance_limit",
                true
        ));
        this.particleMaxDistance = addSetting(new NumberSetting(
                "particle_max_distance",
                "fireclient.setting.performance.particle_max_distance",
                24.0,
                8.0,
                64.0,
                1.0,
                true,
                " blocks"
        ));
        this.hideBlockBreakParticles = addSetting(new BooleanSetting(
                "hide_block_break_particles",
                "fireclient.setting.performance.hide_block_break_particles",
                false
        ));
    }

    public boolean shouldCancelParticleSpawn(double x, double y, double z) {
        if (!isEnabled()) {
            return false;
        }
        String preset = level.getValue();
        if (LEVEL_HIGH.equals(preset)) {
            return false;
        }
        if (LEVEL_MEDIUM.equals(preset)) {
            return exceedsDistance(x, y, z, 36.0);
        }
        if (LEVEL_LOW.equals(preset)) {
            if (exceedsDistance(x, y, z, 16.0)) {
                return true;
            }
            spawnCounter = (spawnCounter + 1) & 3;
            return spawnCounter != 0;
        }
        // Custom mode
        if (disableAllParticles.isEnabled()) {
            return true;
        }
        if (particleDistanceLimit.isEnabled()) {
            return exceedsDistance(x, y, z, particleMaxDistance.getValue());
        }
        return false;
    }

    public boolean shouldCancelBlockBreakParticle(BlockPos pos) {
        if (!isEnabled()) {
            return false;
        }
        String preset = level.getValue();
        if (LEVEL_HIGH.equals(preset)) {
            return false;
        }
        if (LEVEL_LOW.equals(preset)) {
            return true;
        }
        if (LEVEL_MEDIUM.equals(preset)) {
            return pos != null && exceedsDistance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 24.0);
        }
        if (disableAllParticles.isEnabled() || hideBlockBreakParticles.isEnabled()) {
            return true;
        }
        if (pos != null && particleDistanceLimit.isEnabled()) {
            return exceedsDistance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, particleMaxDistance.getValue());
        }
        return false;
    }

    private boolean exceedsDistance(double x, double y, double z, double maxDist) {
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
        return origin.squaredDistanceTo(x, y, z) > (maxDist * maxDist);
    }
}
