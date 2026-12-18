package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.NametagModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enables rendering the local player's own nametag in Third-Person (F5) when NametagModule is enabled.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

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
}
