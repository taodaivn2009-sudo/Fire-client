package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.CrosshairModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

/**
 * Hooks Minecraft 1.21.4 InGameHud#renderCrosshair to replace ONLY the vanilla crosshair
 * sprite (CROSSHAIR_TEXTURE) while preserving the vanilla PvP Attack Indicator.
 * Also supports rendering the custom crosshair in Third-Person (F5) when enabled.
 */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    @Shadow
    @Final
    private static Identifier CROSSHAIR_TEXTURE;

    @Redirect(
            method = "renderCrosshair",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V"
            )
    )
    private void fireclient$replaceVanillaCrosshairOnly(
            DrawContext context,
            Function<Identifier, RenderLayer> renderLayers,
            Identifier sprite,
            int x,
            int y,
            int width,
            int height
    ) {
        FireClient fc = FireClient.getInstance();
        if (fc != null && fc.getModuleManager() != null) {
            CrosshairModule crosshair = fc.getModuleManager().getModule(CrosshairModule.class);
            if (crosshair != null && crosshair.isEnabled() && CROSSHAIR_TEXTURE.equals(sprite)) {
                crosshair.renderCrosshair(context);
                return;
            }
        }
        context.drawGuiTexture(renderLayers, sprite, x, y, width, height);
    }

    @Inject(method = "renderCrosshair", at = @At("TAIL"))
    private void fireclient$renderThirdPersonCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options == null || client.options.hudHidden) {
            return;
        }
        if (client.options.getPerspective().isFirstPerson()) {
            return;
        }
        if (client.currentScreen != null || (client.getDebugHud() != null && client.getDebugHud().shouldShowDebugHud())) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        CrosshairModule crosshair = fc.getModuleManager().getModule(CrosshairModule.class);
        if (crosshair != null && crosshair.isEnabled() && crosshair.isShowInThirdPerson()) {
            crosshair.renderCrosshair(context);
        }
    }
}
