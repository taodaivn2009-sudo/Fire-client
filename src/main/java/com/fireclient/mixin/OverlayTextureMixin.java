package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.HitColorModule;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Customizes Minecraft 1.21.4's 16x16 entity damage OverlayTexture rows (y = 0..7)
 * when HitColorModule is enabled.
 *
 * Sodium 0.6.13 & MobileGlues (OpenGL ES) safe: caches the last uploaded ARGB value
 * and ONLY updates pixels + calls texture.upload() when the color/alpha or module state changes.
 */
@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin {

    @Shadow
    @Final
    private NativeImageBackedTexture texture;

    @Unique
    private int fireclient$lastAppliedArgb = HitColorModule.VANILLA_HURT_OVERLAY_ARGB;

    @Inject(method = "setupOverlayColor", at = @At("HEAD"))
    private void fireclient$syncHitColorOverlay(CallbackInfo ci) {
        int desiredArgb = HitColorModule.VANILLA_HURT_OVERLAY_ARGB;

        if (LicenseManager.isAuthorized()) {
            FireClient fc = FireClient.getInstance();
            if (fc != null && fc.getModuleManager() != null) {
                HitColorModule hitColor = fc.getModuleManager().getModule(HitColorModule.class);
                if (hitColor != null && hitColor.isEnabled()) {
                    desiredArgb = hitColor.getOverlayTextureArgb();
                }
            }
        }

        if (desiredArgb == this.fireclient$lastAppliedArgb) {
            return;
        }
        if (this.texture == null) {
            return;
        }
        NativeImage image = this.texture.getImage();
        if (image == null) {
            return;
        }

        // Rows y = 0..7 are Minecraft's hurt/damage overlay half; rows y = 8..15 are creeper/TNT white flash
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) {
                image.setColorArgb(x, y, desiredArgb);
            }
        }
        this.texture.upload();
        this.fireclient$lastAppliedArgb = desiredArgb;
    }
}
