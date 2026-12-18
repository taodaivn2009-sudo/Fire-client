package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.EntityCullingModule;
import com.fireclient.module.impl.HitboxModule;
import com.fireclient.module.impl.PerformanceModule;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks Minecraft 1.21.4 EntityRenderDispatcher safely (ZERO @Overwrite, Sodium/Iris compatible):
 * 1. Suppresses duplicate vanilla F3+B hitboxes while HitboxModule is active.
 * 2. Cancels entity shadow rendering cleanly when PerformanceModule's Hide Entity Shadows is enabled.
 * 3. Skips rendering occluded entities when EntityCullingModule is enabled.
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

    @Inject(
            method = "renderShadow(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/render/entity/state/EntityRenderState;FFLnet/minecraft/world/WorldView;F)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private static void fireclient$cancelEntityShadow(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            EntityRenderState renderState,
            float opacity,
            float tickDelta,
            WorldView world,
            float radius,
            CallbackInfo ci
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        PerformanceModule perf = fc.getModuleManager().getModule(PerformanceModule.class);
        if (perf != null && perf.shouldHideEntityShadows()) {
            ci.cancel();
        }
    }

    @Inject(
            method = "shouldRender(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/Frustum;DDD)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void fireclient$cullOccludedEntity(
            Entity entity,
            Frustum frustum,
            double x,
            double y,
            double z,
            CallbackInfoReturnable<Boolean> cir
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        EntityCullingModule culling = fc.getModuleManager().getModule(EntityCullingModule.class);
        if (culling != null && culling.shouldCullEntity(entity)) {
            cir.setReturnValue(false);
        }
    }
}
