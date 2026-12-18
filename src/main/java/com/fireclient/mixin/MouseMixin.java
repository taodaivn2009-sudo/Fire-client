package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ScrollableTooltipsModule;
import com.fireclient.module.impl.ZoomModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Handles Mouse 4/5 & button keybinds (strictly when currentScreen == null),
 * scroll-wheel zoom adjustment, proportional sensitivity scaling while zoomed,
 * and vertical mouse-wheel scrolling for tall item tooltips in GUI screens.
 */
@Mixin(Mouse.class)
public abstract class MouseMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    private double cursorDeltaX;

    @Shadow
    private double cursorDeltaY;

    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void fireclient$onMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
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
            fc.onMouseButtonInput(button, action);
        }
    }

    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void fireclient$onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (this.client == null || this.client.getWindow() == null) {
            return;
        }
        if (window != this.client.getWindow().getHandle() || vertical == 0.0) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }

        // Scrollable Tooltips when a GUI screen is open
        if (this.client.currentScreen != null) {
            if (LicenseManager.isAuthorized()) {
                ScrollableTooltipsModule scrollable = fc.getModuleManager().getModule(ScrollableTooltipsModule.class);
                if (scrollable != null && scrollable.onScreenScroll(vertical)) {
                    ci.cancel();
                }
            }
            return;
        }

        if (this.client.player == null || this.client.world == null) {
            return;
        }
        ZoomModule zoom = fc.getModuleManager().getModule(ZoomModule.class);
        if (zoom != null && zoom.isZoomActive() && zoom.isScrollZoomEnabled()) {
            zoom.onScroll(vertical);
            ci.cancel();
        }
    }

    @Inject(method = "updateMouse", at = @At("HEAD"))
    private void fireclient$scaleSensitivityForZoom(double timeDelta, CallbackInfo ci) {
        if (this.client == null || this.client.currentScreen != null || this.client.player == null) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        ZoomModule zoom = fc.getModuleManager().getModule(ZoomModule.class);
        if (zoom != null) {
            double scale = zoom.getSensitivityScale();
            if (scale < 0.999) {
                this.cursorDeltaX *= scale;
                this.cursorDeltaY *= scale;
            }
        }
    }
}
