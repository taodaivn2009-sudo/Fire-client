package com.fireclient.mixin;

import com.fireclient.FireClient;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dispatches keyboard keybinds strictly when no GUI screen is open.
 */
@Mixin(Keyboard.class)
public abstract class KeyboardMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "onKey", at = @At("HEAD"))
    private void fireclient$onKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (this.client == null || this.client.getWindow() == null) {
            return;
        }
        if (window != this.client.getWindow().getHandle() || this.client.currentScreen != null) {
            return;
        }
        if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_RELEASE) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc != null) {
            fc.onKeyInput(key, action);
        }
    }
}
