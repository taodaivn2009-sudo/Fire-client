package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.MenuBlurModule;
import com.fireclient.module.impl.NoHurtCamModule;
import com.fireclient.module.impl.ZoomModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks Minecraft 1.21.4 GameRenderer#getFov (Zoom) and GameRenderer#tiltViewWhenHurt (No Hurt Cam).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void fireclient$applyZoomFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (!changingFov) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        ZoomModule zoom = fc.getModuleManager().getModule(ZoomModule.class);
        if (zoom != null) {
            Float currentFov = cir.getReturnValue();
            if (currentFov != null) {
                cir.setReturnValue(zoom.applyFov(currentFov));
            }
        }
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void fireclient$scaleHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (matrices == null || this.client == null || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        NoHurtCamModule noHurtCam = fc.getModuleManager().getModule(NoHurtCamModule.class);
        if (noHurtCam == null || !noHurtCam.isEnabled()) {
            return;
        }

        float scale = noHurtCam.getIntensityScale();
        if (scale >= 0.999f) {
            return;
        }

        if (this.client.getCameraEntity() instanceof LivingEntity livingEntity) {
            if (livingEntity.isDead()) {
                float deathTilt = Math.min((float) livingEntity.deathTime + tickDelta, 20.0f);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(40.0f - 8000.0f / (deathTilt + 200.0f)));
            }
            if (scale > 0.001f && livingEntity.maxHurtTime > 0) {
                float hurtProgress = (float) livingEntity.hurtTime - tickDelta;
                if (hurtProgress >= 0.0f) {
                    hurtProgress /= (float) livingEntity.maxHurtTime;
                    hurtProgress = MathHelper.sin(hurtProgress * hurtProgress * hurtProgress * hurtProgress * (float) Math.PI);
                    float tiltYaw = livingEntity.getDamageTiltYaw();
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-tiltYaw));
                    float vanillaStrength = this.client.options != null
                            ? this.client.options.getDamageTiltStrength().getValue().floatValue()
                            : 1.0f;
                    float tiltDegrees = -hurtProgress * 14.0f * vanillaStrength * scale;
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tiltDegrees));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltYaw));
                }
            }
        }
        ci.cancel();
    }

    @Inject(method = "renderBlur", at = @At("HEAD"), cancellable = true)
    private void fireclient$toggleNativeMenuBlur(CallbackInfo ci) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        MenuBlurModule menuBlur = fc.getModuleManager().getModule(MenuBlurModule.class);
        if (menuBlur != null && menuBlur.isEnabled() && !menuBlur.isBlurEnabled()) {
            ci.cancel();
        }
    }
}
