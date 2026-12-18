package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.HitboxModule;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses duplicate vanilla F3+B entity hitboxes while FireClient's HitboxModule
 * is rendering custom hitboxes via WorldRenderEvents.AFTER_ENTITIES.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(
            method = "renderHitbox(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/entity/Entity;FFFF)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private static void fireclient$suppressVanillaHitboxWhenCustomActive(
            MatrixStack matrices,
            VertexConsumer vertices,
            Entity entity,
            float tickDelta,
            float red,
            float green,
            float blue,
            CallbackInfo ci
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        HitboxModule hitbox = fc.getModuleManager().getModule(HitboxModule.class);
        if (hitbox != null && hitbox.isEnabled()) {
            ci.cancel();
        }
    }
}
