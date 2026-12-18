package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight, Sodium/Iris-compatible Entity Culling module.
 * Skips rendering entities completely occluded behind solid blocks using cached visual raycasts
 * without modifying entity data, ticking, or hitboxes.
 */
public final class EntityCullingModule extends Module {

    private static final long CACHE_TTL_MS = 85L;

    private final NumberSetting minCullDistance;
    private final NumberSetting maxCheckDistance;
    private final BooleanSetting skipPlayers;
    private final BooleanSetting skipNamedAndBosses;

    private final Map<Integer, VisibilityCacheEntry> visibilityCache = new HashMap<>();
    private long lastPruneTimeMs = 0L;

    public EntityCullingModule() {
        super(
                "entity_culling",
                "fireclient.module.entity_culling.name",
                "fireclient.module.entity_culling.desc",
                ModuleCategory.PERFORMANCE,
                ModuleIcon.ENTITY_CULLING,
                Keybind.none(),
                true
        );

        this.minCullDistance = addSetting(new NumberSetting(
                "min_cull_distance",
                "fireclient.setting.entity_culling.min_distance",
                10.0,
                4.0,
                24.0,
                1.0,
                true,
                " blocks"
        ));
        this.maxCheckDistance = addSetting(new NumberSetting(
                "max_check_distance",
                "fireclient.setting.entity_culling.max_distance",
                64.0,
                24.0,
                128.0,
                4.0,
                true,
                " blocks"
        ));
        this.skipPlayers = addSetting(new BooleanSetting(
                "skip_players",
                "fireclient.setting.entity_culling.skip_players",
                true
        ));
        this.skipNamedAndBosses = addSetting(new BooleanSetting(
                "skip_named_bosses",
                "fireclient.setting.entity_culling.skip_named",
                true
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerDisconnectListener(mc -> visibilityCache.clear());
        }
    }

    @Override
    public void onDisable() {
        visibilityCache.clear();
    }

    @Override
    public void onTick(MinecraftClient client) {
        long now = System.currentTimeMillis();
        if (now - lastPruneTimeMs > 2500L) {
            lastPruneTimeMs = now;
            visibilityCache.entrySet().removeIf(e -> (now - e.getValue().timestampMs) > 1500L);
        }
    }

    /**
     * Returns true if the entity is safely occluded behind solid geometry and can skip rendering.
     */
    public boolean shouldCullEntity(Entity entity) {
        if (!isEnabled() || entity == null) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null || client.gameRenderer == null) {
            return false;
        }
        if (entity == client.player || entity == client.getCameraEntity() || entity == client.targetedEntity) {
            return false;
        }
        if (entity.isGlowing() || entity.hasPassenger(client.player) || client.player.hasPassenger(entity)) {
            return false;
        }
        if (skipPlayers.isEnabled() && entity instanceof PlayerEntity) {
            return false;
        }
        if (skipNamedAndBosses.isEnabled()
                && (entity.hasCustomName() || entity instanceof EnderDragonEntity || entity instanceof WitherEntity)) {
            return false;
        }

        Camera camera = client.gameRenderer.getCamera();
        if (camera == null) {
            return false;
        }
        Vec3d camPos = camera.getPos();
        Vec3d entityCenter = entity.getBoundingBox().getCenter();
        double distSq = camPos.squaredDistanceTo(entityCenter);

        double minD = minCullDistance.getValue();
        double maxD = maxCheckDistance.getValue();
        if (distSq < (minD * minD) || distSq > (maxD * maxD)) {
            return false;
        }

        long now = System.currentTimeMillis();
        VisibilityCacheEntry cached = visibilityCache.get(entity.getId());
        if (cached != null && (now - cached.timestampMs) < CACHE_TTL_MS) {
            return cached.occluded;
        }

        boolean visible = isEntityVisibleFromCamera(client, camPos, entity);
        boolean occluded = !visible;
        visibilityCache.put(entity.getId(), new VisibilityCacheEntry(occluded, now));
        return occluded;
    }

    private boolean isEntityVisibleFromCamera(MinecraftClient client, Vec3d camPos, Entity entity) {
        Entity cameraEntity = client.getCameraEntity() != null ? client.getCameraEntity() : client.player;
        Box box = entity.getBoundingBox();

        // Probe center + top + bottom + two opposite corners so partially peeking entities are NEVER culled
        Vec3d[] probes = new Vec3d[]{
                box.getCenter(),
                new Vec3d(box.getCenter().x, box.maxY - 0.05, box.getCenter().z),
                new Vec3d(box.minX + 0.05, box.getCenter().y, box.minZ + 0.05),
                new Vec3d(box.maxX - 0.05, box.getCenter().y, box.maxZ - 0.05),
                new Vec3d(box.minX + 0.05, box.maxY - 0.05, box.maxZ - 0.05)
        };

        for (Vec3d probe : probes) {
            BlockHitResult hit = client.world.raycast(new RaycastContext(
                    camPos,
                    probe,
                    RaycastContext.ShapeType.VISUAL,
                    RaycastContext.FluidHandling.NONE,
                    cameraEntity
            ));
            if (hit == null || hit.getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private record VisibilityCacheEntry(boolean occluded, long timestampMs) {
    }
}
