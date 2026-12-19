package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.FreelookModule;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Overrides Camera rotation inside Camera#update while Freelook 360° is active,
 * allowing the camera to orbit freely without rotating the player's actual yaw/pitch.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Redirect(
            method = "update(Lnet/minecraft/world/BlockView;Lnet/minecraft/entity/Entity;ZZF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"
            )
    )
    private void fireclient$applyFreelookCameraRotation(Camera instance, float yaw, float pitch) {
        if (LicenseManager.isAuthorized()) {
            FireClient fc = FireClient.getInstance();
            if (fc != null && fc.getModuleManager() != null) {
                FreelookModule freelook = fc.getModuleManager().getModule(FreelookModule.class);
                if (freelook != null && freelook.isFreelook360Active()) {
                    this.setRotation(freelook.getCameraYaw(), freelook.getCameraPitch());
                    return;
                }
            }
        }
        this.setRotation(yaw, pitch);
    }
}
