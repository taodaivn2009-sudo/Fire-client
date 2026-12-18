package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.SoundChangerModule;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies per-category SoundChanger volume multipliers (0%-100%) to noisy gameplay sounds.
 * Cancels playback completely when muted to 0% to save OpenAL voices, and scales adjusted
 * volume smoothly for intermediate values.
 */
@Mixin(SoundSystem.class)
public abstract class SoundSystemMixin {

    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
    private void fireclient$muteZeroVolumeSounds(SoundInstance sound, CallbackInfo ci) {
        if (sound == null || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        SoundChangerModule module = fc.getModuleManager().getModule(SoundChangerModule.class);
        if (module != null && module.isEnabled()) {
            float mult = module.getVolumeMultiplier(sound);
            if (mult <= 0.001f) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "getAdjustedVolume(Lnet/minecraft/client/sound/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void fireclient$scaleGroupSoundVolume(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        if (sound == null || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        SoundChangerModule module = fc.getModuleManager().getModule(SoundChangerModule.class);
        if (module != null && module.isEnabled()) {
            float mult = module.getVolumeMultiplier(sound);
            if (mult < 0.999f) {
                float base = cir.getReturnValue() != null ? cir.getReturnValue() : 0.0f;
                cir.setReturnValue(Math.max(0.0f, base * mult));
            }
        }
    }
}
