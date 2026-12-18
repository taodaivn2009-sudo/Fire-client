package com.fireclient.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * Reusable Lunar-style FireClient button widget with smooth hover transitions,
 * fire-accent border/underline glow, and crisp centered text.
 */
public final class FireButton extends ClickableWidget {

    private final Runnable onPress;
    private final boolean accent;
    private float hoverProgress = 0.0f;

    public FireButton(int x, int y, int width, int height, Text message, Runnable onPress) {
        this(x, y, width, height, message, false, onPress);
    }

    public FireButton(int x, int y, int width, int height, Text message, boolean accent, Runnable onPress) {
        super(x, y, width, height, message);
        this.accent = accent;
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

        int baseBg = accent ? 0xE6221410 : FireTheme.BG_CARD;
        int hoverBg = accent ? 0xF5381A10 : FireTheme.BG_CARD_HOVER;
        int fillColor = FireTheme.lerpColor(baseBg, hoverBg, hoverProgress);

        int baseBorder = accent ? FireTheme.FIRE_START : FireTheme.BORDER;
        int hoverBorder = accent ? 0xFFFF7A33 : FireTheme.FIRE_START;
        int borderColor = FireTheme.lerpColor(baseBorder, hoverBorder, hoverProgress);

        FireTheme.drawPanel(context, x, y, w, h, fillColor, borderColor);

        // Fire-accent bottom underline glow on hover (or subtly lit on accent buttons)
        float underlineAlpha = accent ? (0.65f + 0.35f * hoverProgress) : hoverProgress;
        if (underlineAlpha > 0.02f) {
            int barWidth = accent
                    ? w - 2
                    : Math.max(2, Math.round((w - 2) * (0.35f + 0.65f * hoverProgress)));
            int barX = x + (w - barWidth) / 2;
            int barColor = FireTheme.withAlpha(
                    FireTheme.lerpColor(FireTheme.FIRE_START, FireTheme.FIRE_END, 0.45f),
                    Math.round(255 * underlineAlpha)
            );
            context.fill(barX, y + h - 2, barX + barWidth, y + h - 1, barColor);
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            TextRenderer textRenderer = client.textRenderer;
            int textColor = this.active
                    ? FireTheme.lerpColor(accent ? 0xFFFFE7DB : 0xFFE6E6EE, FireTheme.TEXT_PRIMARY, hoverProgress)
                    : FireTheme.TEXT_MUTED;
            int textY = y + (h - textRenderer.fontHeight) / 2;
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
