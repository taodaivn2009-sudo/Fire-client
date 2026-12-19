package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;

import java.util.ArrayList;
import java.util.List;

/**
 * Light Level Overlay (Survival): draws red/yellow X marks on hostile-mob spawnable surfaces
 * via WorldRenderEvents.AFTER_TRANSLUCENT.
 *
 * FPS optimization: scans a horizontal radius (8-20, hard-capped at 24) and +-4 vertical blocks
 * into a lightweight cache refreshed only every 10 ticks (0.5s), never per-frame.
 */
public final class LightLevelOverlayModule extends Module {

    private static final int HARD_MAX_RADIUS = 24;
    private static final int VERTICAL_RANGE = 4;
    private static final int REFRESH_INTERVAL_TICKS = 10;

    private record SpawnSpot(int x, int y, int z, boolean redAlways) {
    }

    private final NumberSetting radius;
    private final BooleanSetting showNightYellow;
    private final NumberSetting lineOpacity;

    private final List<SpawnSpot> cachedSpots = new ArrayList<>();
    private int tickCounter = 0;

    public LightLevelOverlayModule() {
        super(
                "light_level_overlay",
                "fireclient.module.light_level_overlay.name",
                "fireclient.module.light_level_overlay.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.LIGHT_LEVEL,
                Keybind.none(),
                false
        );

        this.radius = addSetting(new NumberSetting(
                "radius",
                "fireclient.setting.light_level_overlay.radius",
                12.0,
                8.0,
                20.0,
                1.0,
                true,
                " blk"
        ));
        this.showNightYellow = addSetting(new BooleanSetting(
                "show_night_yellow",
                "fireclient.setting.light_level_overlay.show_night_yellow",
                true
        ));
        this.lineOpacity = addSetting(new NumberSetting(
                "line_opacity",
                "fireclient.setting.light_level_overlay.line_opacity",
                85.0,
                25.0,
                100.0,
                5.0,
                true,
                "%"
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerDisconnectListener(mc -> clearCache());
        }
    }

    @Override
    public void onEnable() {
        tickCounter = REFRESH_INTERVAL_TICKS;
    }

    @Override
    public void onDisable() {
        clearCache();
    }

    private void clearCache() {
        cachedSpots.clear();
        tickCounter = 0;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled() || client == null || client.world == null || client.player == null) {
            if (!cachedSpots.isEmpty()) {
                cachedSpots.clear();
            }
            return;
        }
        tickCounter++;
        if (tickCounter < REFRESH_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        rebuildCache(client.world, client.player.getBlockPos());
    }

    private void rebuildCache(ClientWorld world, BlockPos center) {
        cachedSpots.clear();
        int r = Math.max(8, Math.min(HARD_MAX_RADIUS, radius.getIntValue()));
        int rSq = r * r;
        boolean includeYellow = showNightYellow.isEnabled();

        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable below = new BlockPos.Mutable();
        BlockPos.Mutable above = new BlockPos.Mutable();

        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > rSq) {
                    continue;
                }
                int bx = cx + dx;
                int bz = cz + dz;
                for (int dy = -VERTICAL_RANGE; dy <= VERTICAL_RANGE; dy++) {
                    int by = cy + dy;
                    pos.set(bx, by, bz);
                    below.set(bx, by - 1, bz);

                    BlockState floor = world.getBlockState(below);
                    if (!isSpawnableFloor(world, below, floor)) {
                        continue;
                    }

                    BlockState feet = world.getBlockState(pos);
                    if (!feet.getFluidState().isEmpty() || !feet.getCollisionShape(world, pos).isEmpty()) {
                        continue;
                    }

                    above.set(bx, by + 1, bz);
                    BlockState head = world.getBlockState(above);
                    if (!head.getFluidState().isEmpty() || !head.getCollisionShape(world, above).isEmpty()) {
                        continue;
                    }

                    int blockLight = world.getLightLevel(LightType.BLOCK, pos);
                    if (blockLight > 0) {
                        continue;
                    }
                    int skyLight = world.getLightLevel(LightType.SKY, pos);
                    if (skyLight == 0) {
                        cachedSpots.add(new SpawnSpot(bx, by, bz, true));
                    } else if (includeYellow) {
                        cachedSpots.add(new SpawnSpot(bx, by, bz, false));
                    }
                }
            }
        }
    }

    private static boolean isSpawnableFloor(ClientWorld world, BlockPos floorPos, BlockState floor) {
        if (floor.isAir() || !floor.getFluidState().isEmpty()) {
            return false;
        }
        if (floor.isOf(Blocks.BEDROCK) || floor.isOf(Blocks.BARRIER) || floor.isOf(Blocks.ICE)) {
            return false;
        }
        return floor.isSideSolidFullSquare(world, floorPos, Direction.UP);
    }

    /**
     * Draws cached red/yellow X markers via RenderLayer.getLines() on AFTER_TRANSLUCENT.
     * Sodium 0.6.13 & MobileGlues safe.
     */
    public void renderWorldOverlay(WorldRenderContext worldContext) {
        if (!isEnabled() || cachedSpots.isEmpty() || worldContext == null) {
            return;
        }
        MatrixStack matrices = worldContext.matrixStack();
        VertexConsumerProvider consumers = worldContext.consumers();
        if (matrices == null || consumers == null || worldContext.camera() == null) {
            return;
        }

        Vec3d cam = worldContext.camera().getPos();
        VertexConsumer lines = consumers.getBuffer(RenderLayer.getLines());
        MatrixStack.Entry entry = matrices.peek();
        float alpha = Math.max(0.15f, Math.min(1.0f, lineOpacity.getFloatValue() / 100.0f));

        for (SpawnSpot spot : cachedSpots) {
            float x0 = (float) (spot.x() - cam.x) + 0.14f;
            float x1 = (float) (spot.x() - cam.x) + 0.86f;
            float y = (float) (spot.y() - cam.y) + 0.025f;
            float z0 = (float) (spot.z() - cam.z) + 0.14f;
            float z1 = (float) (spot.z() - cam.z) + 0.86f;

            float r = spot.redAlways() ? 1.0f : 1.0f;
            float g = spot.redAlways() ? 0.22f : 0.86f;
            float b = spot.redAlways() ? 0.22f : 0.18f;

            // Diagonal 1: (x0, z0) -> (x1, z1)
            lines.vertex(entry, x0, y, z0).color(r, g, b, alpha).normal(entry, 0.707f, 0.0f, 0.707f);
            lines.vertex(entry, x1, y, z1).color(r, g, b, alpha).normal(entry, 0.707f, 0.0f, 0.707f);

            // Diagonal 2: (x1, z0) -> (x0, z1)
            lines.vertex(entry, x1, y, z0).color(r, g, b, alpha).normal(entry, -0.707f, 0.0f, 0.707f);
            lines.vertex(entry, x0, y, z1).color(r, g, b, alpha).normal(entry, -0.707f, 0.0f, 0.707f);
        }
    }
}
