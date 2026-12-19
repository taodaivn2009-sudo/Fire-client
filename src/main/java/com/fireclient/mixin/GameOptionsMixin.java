package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.MenuBlurModule;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overrides Minecraft 1.21.4's built-in menu blurriness value in-memory when MenuBlurModule
 * is enabled, without altering options.txt or creating any custom shaders.
 */
@Mixin(GameOptions.class)
public abstract class GameOptionsMixin {

    @Inject(method = "getMenuBackgroundBlurrinessValue", at = @At("HEAD"), cancellable = true)
    private void fireclient$overrideMenuBlurStrength(CallbackInfoReturnable<Integer> cir) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        MenuBlurModule menuBlur = fc.getModuleManager().getModule(MenuBlurModule.class);
        if (menuBlur != null && menuBlur.isEnabled()) {
            cir.setReturnValue(menuBlur.isBlurEnabled() ? menuBlur.getBlurStrength() : 0);
        }
    }
}
