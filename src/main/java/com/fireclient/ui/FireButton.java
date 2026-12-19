package com.fireclient.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * FireClient signature Infernal Obsidian button widget featuring chamfered beveled corners,
 * glowing orange-gold border, blazing molten primary/hover fill, and side flame-wing accents.
 */
public final class FireButton extends ClickableWidget {

    public enum Style {
        DEFAULT,
        CRIMSON,
        SUBTLE_DANGER
    }

    private final Runnable onPress;
    private final Style style;
    private float hoverProgress = 0.0f;

    public FireButton(int x, int y, int width, int height, Text message, Runnable onPress) {
        this(x, y, width, height, message, Style.DEFAULT, onPress);
    }

    public FireButton(int x, int y, int width, int height, Text message, boolean accent, Runnable onPress) {
        this(x, y, width, height, message, accent ? Style.CRIMSON : Style.DEFAULT, onPress);
    }

    public FireButton(int x, int y, int width, int height, Text message, Style style, Runnable onPress) {
        super(x, y, width, height, message);
        this.style = style != null ? style : Style.DEFAULT;
        this.onPress = onPress;
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        float target = (this.isHovered() || this.isFocused()) && this.active ? 1.0f : 0.0f;
        float step = Math.min(1.0f, Math.max(0.08f, delta * 0.35f));
        hoverProgress += (target - hoverProgress) * step;

        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();

        FireTheme.drawInfernalButton(
                context,
                x,
                y,
                w,
                h,
                hoverProgress,
                style == Style.CRIMSON,
                style == Style.SUBTLE_DANGER,
                !this.active
        );

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            TextRenderer textRenderer = client.textRenderer;
            int textColor;
            if (!this.active) {
                textColor = FireTheme.textMuted();
            } else if (style == Style.CRIMSON) {
                textColor = FireTheme.textOnAccent();
            } else if (style == Style.SUBTLE_DANGER) {
                textColor = FireTheme.lerpColor(FireTheme.textPrimary(), FireTheme.statusError(), 0.25f * (1.0f - hoverProgress));
            } else {
                textColor = FireTheme.textPrimary();
            }
            int textY = y + (h - textRenderer.fontHeight) / 2 + 1;
            context.drawCenteredTextWithShadow(textRenderer, this.getMessage(), x + w / 2, textY, textColor);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (this.active && onPress != null) {
            onPress.run();
        }
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        this.appendDefaultNarrations(builder);
    }
}
