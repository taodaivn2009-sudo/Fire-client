package com.fireclient.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * Reusable Feather-style FireClient button widget featuring smooth cool-slate hover sheen,
 * vibrant crimson gradient primary CTA mode, and subtle danger/quit mode.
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
        float target = this.isHovered() && this.active ? 1.0f : 0.0f;
        float step = Math.min(1.0f, Math.max(0.08f, delta * 0.35f));
        hoverProgress += (target - hoverProgress) * step;

        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();

        if (style == Style.CRIMSON) {
            int left = FireTheme.lerpColor(FireTheme.CRIMSON, FireTheme.CRIMSON_BRIGHT, hoverProgress);
            int right = FireTheme.lerpColor(FireTheme.CRIMSON_DARK, FireTheme.CRIMSON, hoverProgress);
            FireTheme.drawHorizontalGradient(context, x + 1, y + 1, w - 2, h - 2, left, right);
            context.drawBorder(x, y, w, h, FireTheme.lerpColor(FireTheme.CRIMSON_BRIGHT, 0xFFFF6B76, hoverProgress));
        } else if (style == Style.SUBTLE_DANGER) {
            int fill = FireTheme.lerpColor(0xA8161114, 0xE63B161C, hoverProgress);
            int border = FireTheme.lerpColor(0xFF3A2026, FireTheme.CRIMSON_BRIGHT, hoverProgress);
            FireTheme.drawPanel(context, x, y, w, h, fill, border);
        } else {
            int fill = FireTheme.lerpColor(0xE013161E, 0xF5252D3F, hoverProgress);
            int border = FireTheme.lerpColor(FireTheme.BORDER, 0xFF4B5875, hoverProgress);
            FireTheme.drawPanel(context, x, y, w, h, fill, border);
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            TextRenderer textRenderer = client.textRenderer;
            int baseText = style == Style.SUBTLE_DANGER ? 0xFFE58C95 : 0xFFE8ECF5;
            int textColor = this.active
                    ? FireTheme.lerpColor(baseText, FireTheme.TEXT_PRIMARY, hoverProgress)
                    : FireTheme.TEXT_MUTED;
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
