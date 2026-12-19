package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.FreelookModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts local player cursor look movement while Freelook 360° is active so mouse motion
 * orbits only the virtual camera without changing the player's actual yaw/pitch.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "changeLookDirection(DD)V", at = @At("HEAD"), cancellable = true)
    private void fireclient$routeLookDeltaToFreelook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || (Object) this != client.player) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        FreelookModule freelook = fc.getModuleManager().getModule(FreelookModule.class);
        if (freelook != null && freelook.isFreelook360Active()) {
            freelook.handleLookDelta(cursorDeltaX, cursorDeltaY);
            ci.cancel();
        }
    }
}
