package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.FullbrightModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Overrides gamma read inside LightmapTextureManager#update(float) up to 15.0f when Fullbright
 * is enabled, WITHOUT ever mutating GameOptions or writing gamma > 1.0 to options.txt.
 */
@Mixin(LightmapTextureManager.class)
public abstract class LightmapTextureManagerMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Redirect(
            method = "update(F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"
            )
    )
    private Object fireclient$overrideLightmapGamma(SimpleOption<?> option) {
        if (option != null
                && this.client != null
                && this.client.options != null
                && option == this.client.options.getGamma()
                && LicenseManager.isAuthorized()) {
            FireClient fc = FireClient.getInstance();
            if (fc != null && fc.getModuleManager() != null) {
                FullbrightModule fullbright = fc.getModuleManager().getModule(FullbrightModule.class);
                if (fullbright != null && fullbright.isEnabled()) {
                    return Double.valueOf(fullbright.getEffectiveGamma());
                }
            }
        }
        return option != null ? option.getValue() : null;
    }
}
