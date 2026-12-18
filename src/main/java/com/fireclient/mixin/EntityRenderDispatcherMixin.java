package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.HitboxModule;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks Minecraft 1.21.4 EntityRenderDispatcher to draw visual-only FireClient hitboxes
 * independently of vanilla F3+B, while suppressing duplicate vanilla debug boxes when active.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(
            method = "render(Lnet/minecraft/entity/Entity;DDDFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("TAIL")
    )
    private <E extends Entity> void fireclient$renderCustomHitbox(
            E entity,
            double x,
            double y,
            double z,
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        HitboxModule hitbox = fc.getModuleManager().getModule(HitboxModule.class);
        if (hitbox != null && hitbox.isEnabled()) {
            hitbox.renderCustomHitbox(entity, x, y, z, tickDelta, matrices, vertexConsumers);
        }
    }

    @Inject(
            method = "renderHitbox(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/entity/Entity;FFFF)V",
            at = @At("HEAD"),
            cancellable = true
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
