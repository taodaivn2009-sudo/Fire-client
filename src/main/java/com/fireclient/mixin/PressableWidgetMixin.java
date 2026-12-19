package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.LockButtonWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restyles vanilla Minecraft buttons (ButtonWidget, CyclingButtonWidget, Options buttons,
 * Pause Menu, World/Server buttons) into FireClient's chamfered Infernal Obsidian & Gold-Orange style.
 */
@Mixin(PressableWidget.class)
public abstract class PressableWidgetMixin extends ClickableWidget {

    @Unique
    private float fireclient$hoverProgress = 0.0f;

    protected PressableWidgetMixin(int x, int y, int width, int height, Text message) {
        super(x, y, width, height, message);
    }

    @Shadow
    public abstract void drawMessage(DrawContext context, TextRenderer textRenderer, int color);

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void fireclient$renderInfernalButton(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        FireClient fc = FireClient.getInstance();
        if (fc == null || !fc.isStyledVanillaMenusEnabled()) {
            return;
        }
        Object self = this;
        if (self instanceof CheckboxWidget || self instanceof LockButtonWidget || self instanceof TexturedButtonWidget) {
            return;
        }

        float target = (this.isHovered() || this.isFocused()) && this.active ? 1.0f : 0.0f;
        float step = Math.min(1.0f, Math.max(0.10f, delta * 0.35f));
        this.fireclient$hoverProgress += (target - this.fireclient$hoverProgress) * step;

        FireTheme.drawInfernalButton(
                context,
                this.getX(),
                this.getY(),
                this.getWidth(),
                this.getHeight(),
                this.fireclient$hoverProgress,
                false,
                false,
                !this.active
        );

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.textRenderer != null) {
            int baseRgb = this.active
                    ? FireTheme.lerpColor(FireTheme.textPrimary(), 0xFFFFFFFF, this.fireclient$hoverProgress) & 0x00FFFFFF
                    : FireTheme.textMuted() & 0x00FFFFFF;
            int alphaByte = MathHelper.clamp(MathHelper.ceil(this.alpha * 255.0f), 4, 255);
            this.drawMessage(context, mc.textRenderer, (alphaByte << 24) | baseRgb);
        }
        ci.cancel();
    }
}
