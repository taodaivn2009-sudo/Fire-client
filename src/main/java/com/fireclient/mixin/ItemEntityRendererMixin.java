package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ItemPhysicsModule;
import com.fireclient.render.ItemPhysicsStateAccess;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.RotationAxis;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lightweight Item Physics Mixin for Minecraft 1.21.4:
 * - Extracts onGround, deterministic resting yaw, and airborne tumble pitch inside updateRenderState().
 * - Applies flat ground rest & smooth air rotation inside render() purely from ItemEntityRenderState.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    @Unique
    private @Nullable ItemEntityRenderState fireclient$activeState = null;

    @Inject(
            method = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void fireclient$extractItemPhysicsState(
            ItemEntity entity,
            ItemEntityRenderState state,
            float tickDelta,
            CallbackInfo ci
    ) {
        if (entity == null || !(state instanceof ItemPhysicsStateAccess access)) {
            return;
        }
        float spinSpeed = 1.0f;
        FireClient fc = FireClient.getInstance();
        if (fc != null && fc.getModuleManager() != null) {
            ItemPhysicsModule mod = fc.getModuleManager().getModule(ItemPhysicsModule.class);
            if (mod != null) {
                spinSpeed = mod.getAirSpinSpeed();
            }
        }
        boolean onGround = entity.isOnGround();
        float restYaw = (entity.uniqueOffset * 57.29578f) % 360.0f;
        float airPitch = ((entity.getItemAge() + tickDelta) * 14.0f * spinSpeed) % 360.0f;
        access.fireclient$setItemPhysics(onGround, restYaw, airPitch);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD")
    )
    private void fireclient$captureRenderState(
            ItemEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        this.fireclient$activeState = state;
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("RETURN")
    )
    private void fireclient$releaseRenderState(
            ItemEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        this.fireclient$activeState = null;
    }

    @Redirect(
            method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V"
            )
    )
    private void fireclient$overrideItemTranslate(MatrixStack matrices, float x, float y, float z) {
        ItemPhysicsModule module = getEnabledModule();
        if (module != null && this.fireclient$activeState instanceof ItemPhysicsStateAccess access) {
            if (access.fireclient$isOnGround() && module.isFlatOnGround()) {
                matrices.translate(0.0f, 0.035f, 0.0f);
                return;
            }
            matrices.translate(0.0f, 0.12f, 0.0f);
            return;
        }
        matrices.translate(x, y, z);
    }

    @Redirect(
            method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionf;)V"
            )
    )
    private void fireclient$overrideItemRotate(MatrixStack matrices, Quaternionf quaternion) {
        ItemPhysicsModule module = getEnabledModule();
        if (module != null && this.fireclient$activeState instanceof ItemPhysicsStateAccess access) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(access.fireclient$getRestYawDegrees()));
            if (access.fireclient$isOnGround() && module.isFlatOnGround()) {
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
            } else {
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(access.fireclient$getAirPitchDegrees()));
            }
            return;
        }
        matrices.multiply(quaternion);
    }

    @Unique
    private static @Nullable ItemPhysicsModule getEnabledModule() {
        if (!LicenseManager.isAuthorized()) {
            return null;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return null;
        }
        ItemPhysicsModule module = fc.getModuleManager().getModule(ItemPhysicsModule.class);
        return (module != null && module.isEnabled()) ? module : null;
    }
}
