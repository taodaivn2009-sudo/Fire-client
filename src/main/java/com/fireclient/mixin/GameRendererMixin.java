package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.ZoomModule;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks Minecraft 1.21.4 GameRenderer#getFov (returns float) to apply smooth Zoom FOV scaling.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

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
}
