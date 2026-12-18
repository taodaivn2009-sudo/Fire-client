package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/**
 * Strictly visual-only PvP Hitbox Combat module for Minecraft 1.21.4.
 * Rendered via Fabric WorldRenderEvents.AFTER_ENTITIES so it works reliably with
 * vanilla, Sodium, and Iris independently of F3+B.
 * Turns red when aiming at an entity within attack reach (strictly visual-only).
 */
public final class HitboxModule extends Module {

    public static final String TARGET_PLAYERS = "players";
    public static final String TARGET_ALL = "all";

    private final ModeSetting target;
    private final ColorSetting hitboxColor;
    private final BooleanSetting aimHighlight;
    private final ColorSetting aimColor;
    private final BooleanSetting hideEyeAndLookLines;
    private final BooleanSetting damageHighlight;
    private final ColorSetting damageColor;

    public HitboxModule() {
        super(
                "hitbox",
                "fireclient.module.hitbox.name",
                "fireclient.module.hitbox.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.HITBOX,
                Keybind.none(),
                false
        );

        this.target = addSetting(new ModeSetting(
                "target",
                "fireclient.setting.hitbox.target",
                "fireclient.setting.hitbox.target",
                TARGET_ALL,
                TARGET_ALL,
                TARGET_PLAYERS
        ));
        this.hitboxColor = addSetting(new ColorSetting(
                "hitbox_color",
                "fireclient.setting.hitbox.color",
                255, 255, 255, 230
        ));
        this.aimHighlight = addSetting(new BooleanSetting(
                "aim_highlight",
                "fireclient.setting.hitbox.aim_highlight",
                true
        ));
        this.aimColor = addSetting(new ColorSetting(
                "aim_color",
                "fireclient.setting.hitbox.aim_color",
                255, 34, 34, 255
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

    public boolean shouldRenderFor(MinecraftClient client, Entity entity) {
        if (!isEnabled() || client == null || client.options == null || entity == null) {
            return false;
        }
        if (entity.isInvisible() || entity.isSpectator() || !entity.isAlive()) {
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
     * Returns true when the player is looking directly at this entity AND within real attack reach.
     * Uses Minecraft's own crosshairTarget/targetedEntity raycast (never alters reach or hits).
     */
    public boolean isAimedAndHittable(MinecraftClient client, Entity entity) {
        if (client == null || client.player == null || entity == null || entity == client.player) {
            return false;
        }
        if (!entity.isAttackable() || !entity.isAlive()) {
            return false;
        }
        if (client.targetedEntity == entity) {
            return true;
        }
        HitResult crosshair = client.crosshairTarget;
        return crosshair instanceof EntityHitResult ehr && ehr.getEntity() == entity;
    }

    /**
     * Renders visual-only entity hitboxes in world space during WorldRenderEvents.AFTER_ENTITIES.
     */
    public void renderWorldHitboxes(WorldRenderContext context) {
        if (!isEnabled() || context == null) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = context.world();
        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        if (client == null || world == null || matrices == null || consumers == null || context.camera() == null) {
            return;
        }

        Vec3d camPos = context.camera().getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);
        VertexConsumer vertices = consumers.getBuffer(RenderLayer.getLines());

        for (Entity entity : world.getEntities()) {
            if (!shouldRenderFor(client, entity)) {
                continue;
            }

            boolean isAimed = aimHighlight.isEnabled() && isAimedAndHittable(client, entity);
            boolean isHurt = damageHighlight.isEnabled()
                    && entity instanceof LivingEntity living
                    && living.hurtTime > 0;

            ColorSetting activeColor = isAimed ? aimColor : (isHurt ? damageColor : hitboxColor);

            float r = activeColor.getRedFloat();
            float g = activeColor.getGreenFloat();
            float b = activeColor.getBlueFloat();
            float a = activeColor.getAlphaFloat();
            if (a <= 0.01f) {
                continue;
            }

            double lerpX = MathHelper.lerp(tickDelta, entity.lastRenderX, entity.getX());
            double lerpY = MathHelper.lerp(tickDelta, entity.lastRenderY, entity.getY());
            double lerpZ = MathHelper.lerp(tickDelta, entity.lastRenderZ, entity.getZ());

            Box localBox = entity.getBoundingBox().offset(-entity.getX(), -entity.getY(), -entity.getZ());

            matrices.push();
            try {
                matrices.translate(lerpX - camPos.x, lerpY - camPos.y, lerpZ - camPos.z);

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
}
