package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ScrollableTooltipsModule;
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
 * Dispatches keyboard keybinds strictly when no GUI screen is open,
 * and allows Up/Down arrow keys to scroll overflowing item tooltips inside GUI screens.
 */
@Mixin(Keyboard.class)
public abstract class KeyboardMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void fireclient$onKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (this.client == null || this.client.getWindow() == null) {
            return;
        }
        if (window != this.client.getWindow().getHandle()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null) {
            return;
        }

        // Scrollable Tooltips arrow key support inside GUI screens
        if (this.client.currentScreen != null) {
            if ((action == GLFW.GLFW_PRESS || action == GLFW.GLFW_REPEAT)
                    && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN)
                    && LicenseManager.isAuthorized()
                    && fc.getModuleManager() != null) {
                ScrollableTooltipsModule scrollable = fc.getModuleManager().getModule(ScrollableTooltipsModule.class);
                if (scrollable != null && scrollable.onScreenKeyPress(key)) {
                    ci.cancel();
                }
            }
            return;
        }

        if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_RELEASE) {
            return;
        }
        fc.onKeyInput(key, action, modifiers);
    }
}
