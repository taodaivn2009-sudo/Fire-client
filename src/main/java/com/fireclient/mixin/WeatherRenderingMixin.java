package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.PerformanceModule;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Visual-only rain & snow culling for Minecraft 1.21.4's dedicated WeatherRendering class.
 * Cancels precipitation rendering and rain splash particles/ambient sound cleanly at HEAD
 * without modifying client or server world weather state.
 */
@Mixin(WeatherRendering.class)
public abstract class WeatherRenderingMixin {

    @Inject(
            method = "renderPrecipitation(Lnet/minecraft/world/World;Lnet/minecraft/client/render/VertexConsumerProvider;IFLnet/minecraft/util/math/Vec3d;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fireclient$hideWeatherPrecipitation(
            World world,
            VertexConsumerProvider vertexConsumers,
            int ticks,
            float delta,
            Vec3d pos,
            CallbackInfo ci
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        PerformanceModule perf = fc.getModuleManager().getModule(PerformanceModule.class);
        if (perf != null && perf.shouldHideWeather()) {
            ci.cancel();
        }
    }

    @Inject(
            method = "addParticlesAndSound(Lnet/minecraft/client/world/ClientWorld;Lnet/minecraft/client/render/Camera;ILnet/minecraft/particle/ParticlesMode;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fireclient$hideWeatherParticlesAndSound(
            ClientWorld world,
            Camera camera,
            int ticks,
            ParticlesMode particlesMode,
            CallbackInfo ci
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        PerformanceModule perf = fc.getModuleManager().getModule(PerformanceModule.class);
        if (perf != null && perf.shouldHideWeather()) {
            ci.cancel();
        }
    }
}
