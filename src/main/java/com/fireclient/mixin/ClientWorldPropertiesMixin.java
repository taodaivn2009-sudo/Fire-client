package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.TimeWeatherModule;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-side time of day override for TimeWeatherModule (sends zero packets).
 */
@Mixin(ClientWorld.Properties.class)
public abstract class ClientWorldPropertiesMixin {

    @Inject(method = "getTimeOfDay", at = @At("RETURN"), cancellable = true)
    private void fireclient$overrideTimeOfDay(CallbackInfoReturnable<Long> cir) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        TimeWeatherModule timeWeather = fc.getModuleManager().getModule(TimeWeatherModule.class);
        if (timeWeather != null && timeWeather.shouldOverrideTime()) {
            cir.setReturnValue(timeWeather.getOverrideTimeOfDay());
        }
    }
}
