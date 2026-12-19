package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ToggleSneakModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies ToggleSneak state to Minecraft 1.21.4's PlayerInput record inside KeyboardInput#tick().
 *
 * STRICT ANTI-BAN SAFEGUARD (GrimAC / Vulcan):
 * Never forces sneak = true whenever client.currentScreen != null.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {

    @Inject(method = "tick", at = @At("TAIL"))
    private void fireclient$applyToggleSneak(CallbackInfo ci) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.currentScreen != null || client.player == null) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        ToggleSneakModule toggleSneak = fc.getModuleManager().getModule(ToggleSneakModule.class);
        if (toggleSneak != null && toggleSneak.shouldForceSneak(client)) {
            PlayerInput current = this.playerInput;
            if (current != null && !current.sneak()) {
                this.playerInput = new PlayerInput(
                        current.forward(),
                        current.backward(),
                        current.left(),
                        current.right(),
                        current.jump(),
                        true,
                        current.sprint()
                );
            }
        }
    }
}
