package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.LowFireModule;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lowers the first-person burning fire overlay via MatrixStack translation (Minecraft 1.21.4).
 * Sodium 0.6.13 & MobileGlues safe: uses pure MatrixStack transforms without raw GL calls.
 */
@Mixin(InGameOverlayRenderer.class)
public abstract class InGameOverlayRendererMixin {

    @Unique
    private static boolean fireclient$fireMatrixPushed = false;

    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void fireclient$pushLowFire(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        fireclient$fireMatrixPushed = false;
        if (matrices == null || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        LowFireModule lowFire = fc.getModuleManager().getModule(LowFireModule.class);
        if (lowFire != null && lowFire.isEnabled()) {
            float offset = lowFire.getOffset();
            if (offset > 0.0001f) {
                matrices.push();
                matrices.translate(0.0f, -offset, 0.0f);
                fireclient$fireMatrixPushed = true;
            }
        }
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void fireclient$popLowFire(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (fireclient$fireMatrixPushed && matrices != null) {
            matrices.pop();
            fireclient$fireMatrixPushed = false;
        }
    }
}
