package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.PerformanceModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks Minecraft 1.21.4's InactivityFpsLimiter#update() to apply a configurable
 * low FPS cap whenever the game window is unfocused, saving CPU/GPU power cleanly.
 */
@Mixin(InactivityFpsLimiter.class)
public abstract class InactivityFpsLimiterMixin {

    @Inject(method = "update()I", at = @At("HEAD"), cancellable = true)
    private void fireclient$limitUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.isWindowFocused()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        PerformanceModule perf = fc.getModuleManager().getModule(PerformanceModule.class);
        if (perf != null && perf.shouldLimitUnfocusedFps()) {
            cir.setReturnValue(perf.getUnfocusedFpsCap());
        }
    }
}
