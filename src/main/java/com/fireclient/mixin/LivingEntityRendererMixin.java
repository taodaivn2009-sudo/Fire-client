package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.HealthIndicatorModule;
import com.fireclient.module.impl.NametagModule;
import com.fireclient.render.HealthRenderStateAccess;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks Minecraft 1.21.4 LivingEntityRenderer for:
 * 1. NametagModule (showing the local player's own nametag in F5).
 * 2. HealthIndicatorModule (extracting health/maxHealth/absorption in updateRenderState
 *    into LivingEntityRenderState and rendering strictly from state in render()).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>>
        extends EntityRenderer<T, S> {

    protected LivingEntityRendererMixin(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void fireclient$showOwnNametagInF5(
            LivingEntity entity,
            double squaredDistanceToCamera,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (entity == null || !LicenseManager.isAuthorized()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options == null || entity != client.player) {
            return;
        }
        if (client.options.getPerspective().isFirstPerson() || !MinecraftClient.isHudEnabled()) {
            return;
        }
        if (entity.isInvisible() || entity.hasPassengers()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        NametagModule nametag = fc.getModuleManager().getModule(NametagModule.class);
        if (nametag != null && nametag.shouldShowOwnNametag()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void fireclient$extractHealthRenderState(T entity, S state, float tickDelta, CallbackInfo ci) {
        if (!(state instanceof HealthRenderStateAccess access)) {
            return;
        }
        if (entity == null || !LicenseManager.isAuthorized() || !MinecraftClient.isHudEnabled()) {
            access.fireclient$setHealthData(false, 0.0f, 20.0f, 0.0f);
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            access.fireclient$setHealthData(false, 0.0f, 20.0f, 0.0f);
            return;
        }
        HealthIndicatorModule module = fc.getModuleManager().getModule(HealthIndicatorModule.class);
        if (module == null || !module.isEnabled()) {
            access.fireclient$setHealthData(false, 0.0f, 20.0f, 0.0f);
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && entity == client.player) {
            access.fireclient$setHealthData(false, 0.0f, 20.0f, 0.0f);
            return;
        }
        if (entity instanceof ArmorStandEntity || !entity.isAlive() || entity.isInvisible()) {
            access.fireclient$setHealthData(false, 0.0f, 20.0f, 0.0f);
            return;
        }
        if (!(entity instanceof PlayerEntity) && !module.isShowMobs()) {
            access.fireclient$setHealthData(false, 0.0f, 20.0f, 0.0f);
            return;
        }

        access.fireclient$setHealthData(
                true,
                Math.max(0.0f, entity.getHealth()),
                Math.max(1.0f, entity.getMaxHealth()),
                Math.max(0.0f, entity.getAbsorptionAmount())
        );
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("TAIL")
    )
    private void fireclient$renderHealthIndicator(
            S state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        if (state == null || matrices == null || vertexConsumers == null || !LicenseManager.isAuthorized()) {
            return;
        }
        if (!(state instanceof HealthRenderStateAccess access) || !access.fireclient$hasHealthData()) {
            return;
        }
        if (state.squaredDistanceToCamera > 4096.0 || state.invisible) {
            return;
        }

        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        HealthIndicatorModule module = fc.getModuleManager().getModule(HealthIndicatorModule.class);
        if (module == null || !module.isEnabled()) {
            return;
        }

        TextRenderer textRenderer = this.getTextRenderer();
        if (textRenderer == null || this.dispatcher == null) {
            return;
        }

        float health = access.fireclient$getHealth();
        float maxHealth = access.fireclient$getMaxHealth();
        float absorption = access.fireclient$getAbsorption();

        String healthText = module.formatHealthText(health);
        boolean hasAbsorption = absorption >= 0.05f;
        String absorptionText = hasAbsorption ? module.formatAbsorptionText(absorption) : "";

        int healthW = textRenderer.getWidth(healthText);
        int absorbW = hasAbsorption ? textRenderer.getWidth(absorptionText) : 0;
        int totalW = healthW + absorbW;

        int healthColor = module.resolveHealthColorArgb(health, maxHealth);
        int absorbColor = module.getAbsorptionColorArgb();
        boolean showBg = module.isShowBackground();
        int bgColor = showBg ? 0x66000000 : 0;

        Vec3d labelPos = state.nameLabelPos;
        double anchorX = labelPos != null ? labelPos.x : 0.0;
        double anchorY = labelPos != null ? (labelPos.y + 0.5) : (state.height + 0.5);
        double anchorZ = labelPos != null ? labelPos.z : 0.0;

        float yOffset = 0.0f;
        if (state.displayName != null) {
            yOffset = module.isPositionAbove() ? -11.0f : 10.0f;
        }

        matrices.push();
        matrices.translate(anchorX, anchorY, anchorZ);
        matrices.multiply(this.dispatcher.getRotation());
        matrices.scale(0.025f, -0.025f, 0.025f);

        Matrix4f matrix4f = matrices.peek().getPositionMatrix();
        float startX = -totalW * 0.5f;

        textRenderer.draw(
                healthText,
                startX,
                yOffset,
                healthColor,
                !showBg,
                matrix4f,
                vertexConsumers,
                TextRenderer.TextLayerType.NORMAL,
                bgColor,
                LightmapTextureManager.MAX_LIGHT_COORDINATE
        );
        if (hasAbsorption) {
            textRenderer.draw(
                    absorptionText,
                    startX + healthW,
                    yOffset,
                    absorbColor,
                    !showBg,
                    matrix4f,
                    vertexConsumers,
                    TextRenderer.TextLayerType.NORMAL,
                    bgColor,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE
            );
        }

        matrices.pop();
    }
}
