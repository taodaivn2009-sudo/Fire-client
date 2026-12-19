package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restyles all vanilla Minecraft SliderWidgets (FOV, Render Distance, Sound Volume, Mouse Sensitivity, etc.)
 * into FireClient's chamfered Infernal Obsidian & Molten Flame slider style.
 */
@Mixin(SliderWidget.class)
public abstract class SliderWidgetMixin extends ClickableWidget {

    @Shadow
    protected double value;

    protected SliderWidgetMixin(int x, int y, int width, int height, Text message) {
        super(x, y, width, height, message);
    }

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void fireclient$renderInfernalSlider(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || !fc.isStyledVanillaMenusEnabled()) {
            return;
        }

        boolean hovered = this.isHovered() || this.isFocused();
        FireTheme.drawInfernalSlider(
                context,
                this.getX(),
                this.getY(),
                this.getWidth(),
                this.getHeight(),
                this.value,
                hovered,
                !this.active
        );

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.textRenderer != null) {
            int baseRgb = this.active
                    ? ((hovered ? 0x00FFFFFF : FireTheme.textPrimary()) & 0x00FFFFFF)
                    : (FireTheme.textMuted() & 0x00FFFFFF);
            int alphaByte = MathHelper.clamp(MathHelper.ceil(this.alpha * 255.0f), 4, 255);
            this.drawScrollableText(context, mc.textRenderer, 2, (alphaByte << 24) | baseRgb);
        }
        ci.cancel();
    }
}
