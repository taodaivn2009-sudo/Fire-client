package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.ui.AutoLoginScreen;
import com.fireclient.ui.CrosshairEditorScreen;
import com.fireclient.ui.FireClientScreen;
import com.fireclient.ui.FireHudEditorScreen;
import com.fireclient.ui.FireTheme;
import com.fireclient.ui.FireTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restyles vanilla Minecraft Options, Video Settings, Controls, Pause, World Select, and Multiplayer
 * screen backgrounds into FireClient's Infernal Obsidian & Custom Background aesthetic while
 * leaving in-game container/inventory screens untouched.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {

    @Unique
    private static final FireTheme.EmberBackground FIRECLIENT_SHARED_EMBER_BG = new FireTheme.EmberBackground();

    @Shadow
    @Nullable
    protected MinecraftClient client;

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void fireclient$renderInfernalScreenBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || !fc.isStyledVanillaMenusEnabled()) {
            return;
        }
        Object self = this;
        if (self instanceof FireTitleScreen
                || self instanceof FireClientScreen
                || self instanceof FireHudEditorScreen
                || self instanceof CrosshairEditorScreen
                || self instanceof AutoLoginScreen
                || self instanceof HandledScreen<?>) {
            return;
        }

        if (this.client == null || this.client.world == null) {
            boolean renderedCustom = false;
            if (fc.getBackgroundManager() != null) {
                renderedCustom = fc.getBackgroundManager().renderCustomBackground(context, this.width, this.height, 0.28f);
            }
            if (!renderedCustom) {
                FIRECLIENT_SHARED_EMBER_BG.render(context, this.width, this.height);
                context.fill(0, 0, this.width, this.height, 0x480A0203);
            }
            // Subtle molten gold-orange top & bottom trim lines
            FireTheme.drawHorizontalGradient(context, 0, 0, this.width, 2, 0xAAFF4500, 0xAAFFB830);
            FireTheme.drawHorizontalGradient(context, 0, this.height - 2, this.width, 2, 0xAAFFB830, 0xAAFF4500);
        } else {
            // In-world Options / Pause menu translucent volcanic obsidian veil
            context.fillGradient(0, 0, this.width, this.height, 0xA6100405, 0xBC1C0706);
            context.fillGradient(0, this.height / 2, this.width, this.height, 0x00FF4D08, 0x26FF4D08);
        }
        ci.cancel();
    }
}
