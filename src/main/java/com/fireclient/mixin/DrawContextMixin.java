package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ScrollableTooltipsModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.TooltipPositioner;
import net.minecraft.screen.slot.Slot;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Intercepts TooltipPositioner#getPosition inside Minecraft 1.21.4's DrawContext#drawTooltip
 * to smoothly shift tall tooltips vertically when ScrollableTooltipsModule is enabled.
 */
@Mixin(DrawContext.class)
public abstract class DrawContextMixin {

    @Redirect(
            method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;IILnet/minecraft/client/gui/tooltip/TooltipPositioner;Lnet/minecraft/util/Identifier;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/tooltip/TooltipPositioner;getPosition(IIIIII)Lorg/joml/Vector2ic;"
            )
    )
    private Vector2ic fireclient$applyScrollableTooltipOffset(
            TooltipPositioner positioner,
            int screenWidth,
            int screenHeight,
            int x,
            int y,
            int width,
            int height
    ) {
        Vector2ic basePos = positioner.getPosition(screenWidth, screenHeight, x, y, width, height);
        if (!LicenseManager.isAuthorized()) {
            return basePos;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return basePos;
        }
        ScrollableTooltipsModule scrollable = fc.getModuleManager().getModule(ScrollableTooltipsModule.class);
        if (scrollable == null || !scrollable.isEnabled()) {
            return basePos;
        }

        int tooltipKey = 17;
        tooltipKey = 31 * tooltipKey + width;
        tooltipKey = 31 * tooltipKey + height;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.currentScreen != null) {
            tooltipKey = 31 * tooltipKey + System.identityHashCode(client.currentScreen);
            if (client.currentScreen instanceof HandledScreen<?> handled) {
                Slot focused = ((HandledScreenAccessor) handled).fireclient$getFocusedSlot();
                if (focused != null) {
                    tooltipKey = 31 * tooltipKey + focused.id;
                    tooltipKey = 31 * tooltipKey + System.identityHashCode(focused.getStack());
                }
            }
        }

        return scrollable.adjustTooltipPosition(basePos, screenHeight, height, tooltipKey);
    }
}
