package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.ParticleOptimizerModule;
import net.minecraft.block.BlockState;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sodium/Iris-compatible spawn-time particle culling for Minecraft 1.21.4.
 * Wired to ParticleOptimizerModule so Low/Medium/High/Custom levels take effect cleanly.
 */
@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {

    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fireclient$cullParticleSpawn(
            ParticleEffect parameters,
            double x,
            double y,
            double z,
            double velocityX,
            double velocityY,
            double velocityZ,
            CallbackInfoReturnable<Particle> cir
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        ParticleOptimizerModule optimizer = fc.getModuleManager().getModule(ParticleOptimizerModule.class);
        if (optimizer != null && optimizer.shouldCancelParticleSpawn(x, y, z)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "addBlockBreakParticles(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fireclient$cullBlockBreakParticles(BlockPos pos, BlockState state, CallbackInfo ci) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        ParticleOptimizerModule optimizer = fc.getModuleManager().getModule(ParticleOptimizerModule.class);
        if (optimizer != null && optimizer.shouldCancelBlockBreakParticle(pos)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "addBlockBreakingParticles(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/Direction;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fireclient$cullBlockBreakingParticles(BlockPos pos, Direction direction, CallbackInfo ci) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        ParticleOptimizerModule optimizer = fc.getModuleManager().getModule(ParticleOptimizerModule.class);
        if (optimizer != null && optimizer.shouldCancelBlockBreakParticle(pos)) {
            ci.cancel();
        }
    }
}
