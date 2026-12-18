package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.DynamicFpsModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks Minecraft 1.21.4's InactivityFpsLimiter#update() to apply DynamicFpsModule's
 * unfocused & minimized frame rate caps cleanly, restoring full FPS when focused.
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
        DynamicFpsModule dynamicFps = fc.getModuleManager().getModule(DynamicFpsModule.class);
        if (dynamicFps != null && dynamicFps.shouldLimitFps(client)) {
            cir.setReturnValue(dynamicFps.resolveTargetFps(client));
        }
    }
}
