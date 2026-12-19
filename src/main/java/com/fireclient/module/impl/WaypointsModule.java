package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.ui.WaypointsScreen;
import com.fireclient.waypoints.WaypointStorage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Waypoints & Automatic Death Point module (Survival).
 * Persists waypoints per Server/World and Dimension in config/fireclient/waypoints.json,
 * auto-records death locations with timestamp, and renders subtle vertical beacons +
 * see-through distance labels. Strictly NO player or entity radar.
 */
public final class WaypointsModule extends Module {

    private static final DateTimeFormatter DEATH_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final double LABEL_PROJECT_DISTANCE = 42.0;

    private final WaypointStorage storage = new WaypointStorage();
    private final BooleanSetting autoDeathPoint;
    private final BooleanSetting showBeacon;
    private final NumberSetting maxDistance;
    private final NumberSetting labelScale;

    private boolean eventsRegistered = false;
    private boolean wasDeadLastTick = false;

    public WaypointsModule() {
        super(
                "waypoints",
                "fireclient.module.waypoints.name",
                "fireclient.module.waypoints.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.WAYPOINTS,
                Keybind.none(),
                true
        );

        this.autoDeathPoint = addSetting(new BooleanSetting(
                "auto_death_point",
                "fireclient.setting.waypoints.auto_death_point",
                true
        ));
        this.showBeacon = addSetting(new BooleanSetting(
                "show_beacon",
                "fireclient.setting.waypoints.show_beacon",
                true
        ));
        this.maxDistance = addSetting(new NumberSetting(
                "max_distance",
                "fireclient.setting.waypoints.max_distance",
                2000.0,
                100.0,
                10000.0,
                100.0,
                true,
                "m"
        ));
        this.labelScale = addSetting(new NumberSetting(
                "label_scale",
                "fireclient.setting.waypoints.label_scale",
                1.0,
                0.6,
                2.0,
                0.1,
                false,
                "x"
        ));
    }

    public WaypointStorage getStorage() {
        return storage;
    }

    @Override
    public void onInit(FireClient client) {
        storage.ensureLoaded();
        if (eventsRegistered) {
            return;
        }
        eventsRegistered = true;

        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> this.wasDeadLastTick = false);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> this.wasDeadLastTick = false);
    }

    @Override
    public void onKeyPress() {
        if (!isEnabled()) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.currentScreen == null && mc.world != null) {
            mc.setScreen(new WaypointsScreen(null, this));
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled() || client == null || client.player == null || client.world == null) {
            wasDeadLastTick = false;
            return;
        }

        boolean deadNow = client.player.isDead() || client.player.getHealth() <= 0.0f;
        if (deadNow && !wasDeadLastTick && autoDeathPoint.isEnabled()) {
            BlockPos pos = client.player.getBlockPos();
            String worldKey = WaypointStorage.resolveCurrentWorldKey(client);
            String dim = WaypointStorage.resolveCurrentDimension(client);
            String timeStr = LocalTime.now().format(DEATH_TIME_FORMAT);
            FireClient fc = FireClient.getInstance();
            String prefix = (fc != null && fc.getLanguageManager() != null)
                    ? fc.getLanguageManager().tr("fireclient.waypoints.death_prefix")
                    : "Death";
            storage.addWaypoint(
                    prefix + " (" + timeStr + ")",
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    worldKey,
                    dim,
                    0xFF4545,
                    true
            );
        }
        wasDeadLastTick = deadNow;
    }

    /**
     * Renders visible waypoints for the current World/Server and Dimension on AFTER_TRANSLUCENT.
     * Uses pure VertexRendering + TextRenderer.TextLayerType.SEE_THROUGH (Sodium 0.6.13 & MobileGlues safe).
     */
    public void renderWorldWaypoints(WorldRenderContext worldContext) {
        if (!isEnabled() || worldContext == null) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null || client.textRenderer == null) {
            return;
        }
        MatrixStack matrices = worldContext.matrixStack();
        VertexConsumerProvider consumers = worldContext.consumers();
        Camera camera = worldContext.camera();
        if (matrices == null || consumers == null || camera == null) {
            return;
        }

        String worldKey = WaypointStorage.resolveCurrentWorldKey(client);
        String dim = WaypointStorage.resolveCurrentDimension(client);
        List<WaypointStorage.Waypoint> list = storage.getForContext(worldKey, dim);
        if (list.isEmpty()) {
            return;
        }

        Vec3d camPos = camera.getPos();
        double maxDist = maxDistance.getValue();
        boolean drawBeacons = showBeacon.isEnabled();
        float userScale = labelScale.getFloatValue();
        TextRenderer textRenderer = client.textRenderer;

        // Pass 1: Subtle translucent vertical beacon beams (depth-tested)
        if (drawBeacons) {
            VertexConsumer beamConsumer = consumers.getBuffer(RenderLayer.getDebugFilledBox());
            for (WaypointStorage.Waypoint wp : list) {
                if (!wp.isVisible()) {
                    continue;
                }
                double wx = wp.getX() + 0.5;
                double wy = wp.getY();
                double wz = wp.getZ() + 0.5;
                double dist = camPos.distanceTo(new Vec3d(wx, wy, wz));
                if (dist > maxDist || dist > 256.0) {
                    continue;
                }

                int rgb = wp.getColorRgb();
                float r = ((rgb >> 16) & 0xFF) / 255.0f;
                float g = ((rgb >> 8) & 0xFF) / 255.0f;
                float b = (rgb & 0xFF) / 255.0f;

                double dx = wx - camPos.x;
                double dz = wz - camPos.z;
                double minY = Math.max(-64.0, wy - 2.0) - camPos.y;
                double maxY = Math.min(320.0, wy + 128.0) - camPos.y;
                double halfW = 0.16;

                VertexRendering.drawFilledBox(
                        matrices,
                        beamConsumer,
                        dx - halfW,
                        minY,
                        dz - halfW,
                        dx + halfW,
                        maxY,
                        dz + halfW,
                        r,
                        g,
                        b,
                        0.18f
                );
            }
        }

        // Flush beacon pass before drawing see-through labels
        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw();
        }

        // Pass 2: See-through waypoint labels with distance ("Home [142m]")
        RenderSystem.disableDepthTest();
        try {
            for (WaypointStorage.Waypoint wp : list) {
                if (!wp.isVisible()) {
                    continue;
                }
                double wx = wp.getX() + 0.5;
                double wy = wp.getY() + 2.2;
                double wz = wp.getZ() + 0.5;
                double rx = wx - camPos.x;
                double ry = wy - camPos.y;
                double rz = wz - camPos.z;
                double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
                if (dist > maxDist || dist < 0.5) {
                    continue;
                }

                // Clamp distant labels onto a 42m sphere so they remain crisp and never clip past far plane
                double drawX = rx;
                double drawY = ry;
                double drawZ = rz;
                double effectiveDist = dist;
                if (dist > LABEL_PROJECT_DISTANCE) {
                    double ratio = LABEL_PROJECT_DISTANCE / dist;
                    drawX *= ratio;
                    drawY *= ratio;
                    drawZ *= ratio;
                    effectiveDist = LABEL_PROJECT_DISTANCE;
                }

                float scale = (float) (0.024 * userScale * Math.max(1.0, effectiveDist / 10.0));
                String label = wp.getName() + " [" + Math.round(dist) + "m]";
                int textW = textRenderer.getWidth(label);
                int bgColor = 0xAA100606;
                int textColor = wp.getColorArgb();

                matrices.push();
                matrices.translate(drawX, drawY, drawZ);
                matrices.multiply(camera.getRotation());
                matrices.scale(scale, -scale, scale);

                Matrix4f matrix4f = matrices.peek().getPositionMatrix();
                float textX = -textW * 0.5f;
                textRenderer.draw(
                        label,
                        textX,
                        0.0f,
                        textColor,
                        false,
                        matrix4f,
                        consumers,
                        TextRenderer.TextLayerType.SEE_THROUGH,
                        bgColor,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE
                );
                matrices.pop();
            }

            if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
                immediate.draw();
            }
        } finally {
            RenderSystem.enableDepthTest();
        }
    }
}
