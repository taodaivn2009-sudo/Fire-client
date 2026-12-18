package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.NumberSetting;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

/**
 * Block Overlay module: replaces vanilla's black block selection outline via Fabric's
 * WorldRenderEvents.BLOCK_OUTLINE with customizable RGBA outline, optional RGB chroma mode,
 * and optional translucent face fill.
 *
 * Sodium 0.6.13 & MobileGlues safe: pure VertexRendering + RenderLayer calls, zero AWT or raw GL.
 */
public final class BlockOverlayModule extends Module {

    private final ColorSetting outlineColor;
    private final BooleanSetting rgbMode;
    private final NumberSetting rgbSpeed;
    private final BooleanSetting fillEnabled;
    private final NumberSetting fillOpacity;

    public BlockOverlayModule() {
        super(
                "block_overlay",
                "fireclient.module.block_overlay.name",
                "fireclient.module.block_overlay.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.BLOCK_OVERLAY,
                Keybind.none(),
                false
        );

        this.outlineColor = addSetting(new ColorSetting(
                "outline_color",
                "fireclient.setting.block_overlay.outline_color",
                255, 110, 30, 230
        ));
        this.rgbMode = addSetting(new BooleanSetting(
                "rgb_mode",
                "fireclient.setting.block_overlay.rgb_mode",
                false
        ));
        this.rgbSpeed = addSetting(new NumberSetting(
                "rgb_speed",
                "fireclient.setting.block_overlay.rgb_speed",
                1.0,
                0.2,
                5.0,
                0.2,
                false,
                "x"
        ));
        this.fillEnabled = addSetting(new BooleanSetting(
                "fill_enabled",
                "fireclient.setting.block_overlay.fill_enabled",
                true
        ));
        this.fillOpacity = addSetting(new NumberSetting(
                "fill_opacity",
                "fireclient.setting.block_overlay.fill_opacity",
                22.0,
                0.0,
                100.0,
                2.0,
                true,
                "%"
        ));
    }

    /**
     * Renders the custom block outline (and optional translucent face fill).
     * Returns false when handled to suppress vanilla's black outline; returns true otherwise.
     */
    public boolean onBlockOutline(
            WorldRenderContext worldContext,
            WorldRenderContext.BlockOutlineContext outlineContext
    ) {
        if (!isEnabled() || worldContext == null || outlineContext == null) {
            return true;
        }
        ClientWorld world = worldContext.world();
        MatrixStack matrices = worldContext.matrixStack();
        VertexConsumerProvider consumers = worldContext.consumers();
        if (world == null || matrices == null || consumers == null || worldContext.camera() == null) {
            return true;
        }

        BlockPos pos = outlineContext.blockPos();
        BlockState state = outlineContext.blockState();
        if (pos == null || state == null || state.isAir()) {
            return true;
        }

        ShapeContext shapeContext = outlineContext.entity() != null
                ? ShapeContext.of(outlineContext.entity())
                : ShapeContext.absent();
        VoxelShape shape = state.getOutlineShape(world, pos, shapeContext);
        if (shape == null || shape.isEmpty()) {
            return true;
        }

        Vec3d camPos = worldContext.camera().getPos();
        double offsetX = pos.getX() - camPos.x;
        double offsetY = pos.getY() - camPos.y;
        double offsetZ = pos.getZ() - camPos.z;

        float r;
        float g;
        float b;
        if (rgbMode.isEnabled()) {
            float hue = (float) (((System.currentTimeMillis() / 3500.0) * rgbSpeed.getValue()) % 1.0);
            float[] rgb = hsvToRgb(hue, 0.90f, 1.0f);
            r = rgb[0];
            g = rgb[1];
            b = rgb[2];
        } else {
            r = outlineColor.getRedFloat();
            g = outlineColor.getGreenFloat();
            b = outlineColor.getBlueFloat();
        }

        float outlineAlpha = outlineColor.getAlphaFloat();
        float fillAlpha = fillEnabled.isEnabled()
                ? Math.max(0.0f, Math.min(1.0f, fillOpacity.getFloatValue() / 100.0f))
                : 0.0f;

        // 1. Optional translucent face fill slightly expanded to prevent Z-fighting
        if (fillAlpha > 0.01f) {
            VertexConsumer fillConsumer = consumers.getBuffer(RenderLayer.getDebugFilledBox());
            final float fr = r;
            final float fg = g;
            final float fb = b;
            final float fa = fillAlpha;
            shape.forEachBox((minX, minY, minZ, maxX, maxY, maxZ) -> VertexRendering.drawFilledBox(
                    matrices,
                    fillConsumer,
                    offsetX + minX - 0.002,
                    offsetY + minY - 0.002,
                    offsetZ + minZ - 0.002,
                    offsetX + maxX + 0.002,
                    offsetY + maxY + 0.002,
                    offsetZ + maxZ + 0.002,
                    fr,
                    fg,
                    fb,
                    fa
            ));
        }

        // 2. Crisp custom outline matching the exact block VoxelShape (slabs, stairs, fences, chests...)
        if (outlineAlpha > 0.01f) {
            int argb = ((Math.round(outlineAlpha * 255.0f) & 0xFF) << 24)
                    | ((Math.round(r * 255.0f) & 0xFF) << 16)
                    | ((Math.round(g * 255.0f) & 0xFF) << 8)
                    | (Math.round(b * 255.0f) & 0xFF);
            VertexConsumer lineConsumer = consumers.getBuffer(RenderLayer.getLines());
            VertexRendering.drawOutline(matrices, lineConsumer, shape, offsetX, offsetY, offsetZ, argb);
        }

        return false;
    }

    private static float[] hsvToRgb(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6.0f;
        int sector = (int) Math.floor(hh);
        float f = hh - sector;
        float p = v * (1.0f - s);
        float q = v * (1.0f - s * f);
        float t = v * (1.0f - s * (1.0f - f));
        return switch (sector % 6) {
            case 0 -> new float[]{v, t, p};
            case 1 -> new float[]{q, v, p};
            case 2 -> new float[]{p, v, t};
            case 3 -> new float[]{p, q, v};
            case 4 -> new float[]{t, p, v};
            default -> new float[]{v, p, q};
        };
    }
}
