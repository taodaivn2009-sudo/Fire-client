package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.ui.FireTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Replaces vanilla TitleScreen with FireTitleScreen whenever Custom Title Screen is enabled.
 */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen fireclient$replaceTitleScreen(Screen screen) {
        if (screen instanceof TitleScreen) {
            FireClient fc = FireClient.getInstance();
            if (fc != null && fc.isCustomTitleScreenEnabled()) {
                return new FireTitleScreen();
            }
        }
        return screen;
    }
}
