package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.TimeWeatherModule;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-side rain and thunder gradient override for TimeWeatherModule (sends zero packets).
 * Strictly checks instanceof ClientWorld so integrated server worlds are never modified.
 */
@Mixin(World.class)
public abstract class WorldWeatherMixin {

    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void fireclient$overrideRainGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof ClientWorld) || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        TimeWeatherModule timeWeather = fc.getModuleManager().getModule(TimeWeatherModule.class);
        if (timeWeather != null && timeWeather.shouldOverrideWeather()) {
            cir.setReturnValue(timeWeather.getRainGradient());
        }
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void fireclient$overrideThunderGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof ClientWorld) || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        TimeWeatherModule timeWeather = fc.getModuleManager().getModule(TimeWeatherModule.class);
        if (timeWeather != null && timeWeather.shouldOverrideWeather()) {
            cir.setReturnValue(timeWeather.getThunderGradient());
        }
    }
}
