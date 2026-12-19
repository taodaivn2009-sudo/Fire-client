package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.MenuBlurModule;
import com.fireclient.ui.AutoLoginScreen;
import com.fireclient.ui.AutoTextScreen;
import com.fireclient.ui.CrosshairEditorScreen;
import com.fireclient.ui.FireClientScreen;
import com.fireclient.ui.FireHudEditorScreen;
import com.fireclient.ui.FireTheme;
import com.fireclient.ui.FireTitleScreen;
import com.fireclient.ui.WaypointsScreen;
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
 * screen backgrounds into FireClient's Infernal Obsidian aesthetic, and applies Minecraft 1.21.4's
 * built-in Menu Blur + configurable GUI backdrop darkness for inventories, chests, and menus.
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

    @Shadow
    protected abstract void applyBlur();

    @Unique
    private static @Nullable MenuBlurModule fireclient$getMenuBlur() {
        if (!LicenseManager.isAuthorized()) {
            return null;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return null;
        }
        MenuBlurModule mod = fc.getModuleManager().getModule(MenuBlurModule.class);
        return (mod != null && mod.isEnabled()) ? mod : null;
    }

    @Inject(method = "renderInGameBackground", at = @At("HEAD"), cancellable = true)
    private void fireclient$applyMenuBlurToInGameScreens(DrawContext context, CallbackInfo ci) {
        if (context == null || this.client == null || this.client.world == null) {
            return;
        }
        MenuBlurModule menuBlur = fireclient$getMenuBlur();
        if (menuBlur == null) {
            return;
        }
        // HandledScreen (inventory, chest, furnace, etc.) overrides renderBackground and only calls
        // renderInGameBackground(), so applying native blur here executes strictly once per frame.
        if ((Object) this instanceof HandledScreen<?> && menuBlur.isBlurEnabled()) {
            this.applyBlur();
        }
        context.fillGradient(0, 0, this.width, this.height, menuBlur.getOverlayTopArgb(), menuBlur.getOverlayBottomArgb());
        ci.cancel();
    }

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
                || self instanceof WaypointsScreen
                || self instanceof AutoTextScreen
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
                context.fill(0, 0, this.width, this.height, FireTheme.withAlpha(FireTheme.bgPanel(), 0x48));
            }
            FireTheme.drawHorizontalGradient(context, 0, 0, this.width, 2,
                    FireTheme.withAlpha(FireTheme.accent(), 0xAA), FireTheme.withAlpha(FireTheme.accentBright(), 0xAA));
            FireTheme.drawHorizontalGradient(context, 0, this.height - 2, this.width, 2,
                    FireTheme.withAlpha(FireTheme.accentBright(), 0xAA), FireTheme.withAlpha(FireTheme.accent(), 0xAA));
        } else {
            MenuBlurModule menuBlur = fireclient$getMenuBlur();
            if (menuBlur != null) {
                if (menuBlur.isBlurEnabled()) {
                    this.applyBlur();
                }
                context.fillGradient(0, 0, this.width, this.height, menuBlur.getOverlayTopArgb(), menuBlur.getOverlayBottomArgb());
            } else {
                // In-world Options / Pause menu translucent themed veil
                int veilTop = FireTheme.withAlpha(FireTheme.bgPanel(), 0xA6);
                int veilBot = FireTheme.withAlpha(FireTheme.bgCard(), 0xBC);
                context.fillGradient(0, 0, this.width, this.height, veilTop, veilBot);
                context.fillGradient(0, this.height / 2, this.width, this.height,
                        FireTheme.withAlpha(FireTheme.accent(), 0x00), FireTheme.withAlpha(FireTheme.accent(), 0x24));
            }
        }
        ci.cancel();
    }
}
