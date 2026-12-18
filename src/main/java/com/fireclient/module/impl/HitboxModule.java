package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/**
 * Strictly visual-only PvP Hitbox Combat module for Minecraft 1.21.4.
 * Never modifies actual entity bounding boxes, collision, hit detection, or reach.
 * Works independently of vanilla F3+B when enabled.
 */
public final class HitboxModule extends Module {

    public static final String TARGET_PLAYERS = "players";
    public static final String TARGET_ALL = "all";

    private final ModeSetting target;
    private final ColorSetting hitboxColor;
    private final BooleanSetting hideEyeAndLookLines;
    private final BooleanSetting damageHighlight;
    private final ColorSetting damageColor;

    public HitboxModule() {
        super(
                "hitbox",
                "fireclient.module.hitbox.name",
                "fireclient.module.hitbox.desc",
                ModuleCategory.PVP,
                ModuleIcon.HITBOX,
                Keybind.none(),
                false
        );

        this.target = addSetting(new ModeSetting(
                "target",
                "fireclient.setting.hitbox.target",
                "fireclient.setting.hitbox.target",
                TARGET_PLAYERS,
                TARGET_PLAYERS,
                TARGET_ALL
        ));
        this.hitboxColor = addSetting(new ColorSetting(
                "hitbox_color",
                "fireclient.setting.hitbox.color",
                255, 255, 255, 230
        ));
        this.hideEyeAndLookLines = addSetting(new BooleanSetting(
                "hide_eye_look",
                "fireclient.setting.hitbox.hide_eye_look",
                true
        ));
        this.damageHighlight = addSetting(new BooleanSetting(
                "damage_highlight",
                "fireclient.setting.hitbox.damage_highlight",
                true
        ));
        this.damageColor = addSetting(new ColorSetting(
                "damage_color",
                "fireclient.setting.hitbox.damage_color",
                255, 42, 0, 255
        ));
    }

    public boolean shouldRenderFor(Entity entity) {
        if (!isEnabled() || entity == null || entity.isInvisible() || entity.isSpectator()) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options == null) {
            return false;
        }
        if (entity == client.player && client.options.getPerspective().isFirstPerson()) {
            return false;
        }
        if (target.is(TARGET_PLAYERS)) {
            return entity instanceof PlayerEntity;
        }
        return true;
    }

    /**
     * Renders visual-only entity hitbox lines using 1.21.4 VertexRendering APIs.
     */
    public void renderCustomHitbox(
            Entity entity,
            double x,
            double y,
            double z,
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers
    ) {
        if (matrices == null || vertexConsumers == null || !shouldRenderFor(entity)) {
            return;
        }

        boolean isHurt = damageHighlight.isEnabled()
                && entity instanceof LivingEntity living
                && living.hurtTime > 0;
        ColorSetting activeColor = isHurt ? damageColor : hitboxColor;

        float r = activeColor.getRedFloat();
        float g = activeColor.getGreenFloat();
        float b = activeColor.getBlueFloat();
        float a = activeColor.getAlphaFloat();
        if (a <= 0.01f) {
            return;
        }

        Box localBox = entity.getBoundingBox().offset(-entity.getX(), -entity.getY(), -entity.getZ());
        VertexConsumer vertices = vertexConsumers.getBuffer(RenderLayer.getLines());

        matrices.push();
        try {
            matrices.translate(x, y, z);

            VertexRendering.drawBox(matrices, vertices, localBox, r, g, b, a);

            if (!hideEyeAndLookLines.isEnabled()) {
                float eyeHeight = entity.getStandingEyeHeight();
                if (entity instanceof LivingEntity) {
                    VertexRendering.drawBox(
                            matrices,
                            vertices,
                            localBox.minX,
                            eyeHeight - 0.01f,
                            localBox.minZ,
                            localBox.maxX,
                            eyeHeight + 0.01f,
                            localBox.maxZ,
                            1.0f,
                            0.0f,
                            0.0f,
                            a
                    );
                }

                Vec3d lookVec = entity.getRotationVec(tickDelta);
                VertexRendering.drawVector(
                        matrices,
                        vertices,
                        new Vector3f(0.0f, eyeHeight, 0.0f),
                        lookVec.multiply(2.0),
                        0xFF0000FF
                );
            }
        } finally {
            matrices.pop();
        }
    }
}
