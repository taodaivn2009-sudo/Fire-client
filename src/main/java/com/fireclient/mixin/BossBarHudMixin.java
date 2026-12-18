package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ScoreboardBossbarModule;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Customizes BossBarHud rendering for ScoreboardBossbarModule (hide all, hide bar only, or hide text only).
 */
@Mixin(BossBarHud.class)
public abstract class BossBarHudMixin {

    @Unique
    private static ScoreboardBossbarModule fireclient$getModule() {
        if (!LicenseManager.isAuthorized()) {
            return null;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return null;
        }
        return fc.getModuleManager().getModule(ScoreboardBossbarModule.class);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void fireclient$hideAllBossbars(DrawContext context, CallbackInfo ci) {
        ScoreboardBossbarModule mod = fireclient$getModule();
        if (mod != null && mod.shouldHideBossbarAll()) {
            ci.cancel();
        }
    }

    @Inject(
            method = "renderBossBar(Lnet/minecraft/client/gui/DrawContext;IILnet/minecraft/entity/boss/BossBar;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fireclient$hideBossbarBarOnly(DrawContext context, int x, int y, BossBar bossBar, CallbackInfo ci) {
        ScoreboardBossbarModule mod = fireclient$getModule();
        if (mod != null && mod.shouldHideBossbarBar()) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I"
            )
    )
    private int fireclient$hideBossbarTextOnly(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color) {
        ScoreboardBossbarModule mod = fireclient$getModule();
        if (mod != null && mod.shouldHideBossbarText()) {
            return 0;
        }
        return context.drawTextWithShadow(textRenderer, text, x, y, color);
    }
}
