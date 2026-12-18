package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.resource.ResourceReload;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders the custom FireClient splash screen on Minecraft 1.21.4 safely at TAIL of
 * SplashOverlay#render without ever cancelling vanilla's resource reload, exception
 * handling, F3+T reload, or overlay dismissal lifecycle.
 *
 * Uses pure 2D DrawContext rectangles (RenderLayer.getGuiOverlay()) and a built-in
 * 5x7 geometric bitmap wordmark/digit renderer so FIRECLIENT, 1.21.4, and XX% appear
 * crisply from 0% before FontManager finishes loading, and never stalls on desktop or
 * mobile (PojavLauncher/GL4ES/Sodium/ImmediatelyFast).
 */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {

    @Unique
    private static final int FIRECLIENT_BG_RGB = 0x121216;
    @Unique
    private static final int FIRECLIENT_TRACK_RGB = 0x2A2A32;
    @Unique
    private static final int FIRECLIENT_TRACK_BORDER_RGB = 0x3A3A46;
    @Unique
    private static final int FIRECLIENT_FLAME_START_RGB = 0xFF5500;
    @Unique
    private static final int FIRECLIENT_FLAME_END_RGB = 0xFF2A00;
    @Unique
    private static final int FIRECLIENT_TEXT_WHITE_RGB = 0xFFFFFF;
    @Unique
    private static final int FIRECLIENT_TEXT_MUTED_RGB = 0xA6A8B8;
    @Unique
    private static final int FIRECLIENT_SHADOW_RGB = 0x07070A;

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    @Final
    private ResourceReload reload;

    @Shadow
    @Final
    private boolean reloading;

    @Shadow
    private float progress;

    @Shadow
    private long reloadCompleteTime;

    @Shadow
    private long reloadStartTime;

    @Inject(method = "render", at = @At("TAIL"))
    private void fireclient$renderCustomSplashOverlay(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!fireclient$isCustomSplashEnabled()) {
            return;
        }
        if (this.client == null || this.reload == null || context == null) {
            return;
        }
        // Vanilla has already dismissed the overlay at fadeOut >= 2.0F
        if (this.client.getOverlay() == null) {
            return;
        }

        try {
            int width = context.getScaledWindowWidth();
            int height = context.getScaledWindowHeight();
            if (width <= 0 || height <= 0) {
                return;
            }

            long now = Util.getMeasuringTimeMs();
            float fadeOutProgress = this.reloadCompleteTime > -1L ? (float) (now - this.reloadCompleteTime) / 1000.0F : -1.0F;
            float fadeInProgress = this.reloadStartTime > -1L ? (float) (now - this.reloadStartTime) / 500.0F : -1.0F;

            if (fadeOutProgress >= 2.0F) {
                return;
            }

            int bgAlpha;
            float contentAlpha;

            if (fadeOutProgress >= 1.0F) {
                float fade = 1.0F - MathHelper.clamp(fadeOutProgress - 1.0F, 0.0F, 1.0F);
                bgAlpha = MathHelper.ceil(fade * 255.0F);
                contentAlpha = fade;
            } else if (this.reloading) {
                bgAlpha = MathHelper.ceil(MathHelper.clamp((double) fadeInProgress, 0.15, 1.0) * 255.0);
                contentAlpha = MathHelper.clamp(fadeInProgress, 0.0F, 1.0F);
            } else {
                bgAlpha = 255;
                contentAlpha = 1.0F;
            }

            if (bgAlpha > 0) {
                context.fill(
                        RenderLayer.getGuiOverlay(),
                        0,
                        0,
                        width,
                        height,
                        fireclient$withAlpha(FIRECLIENT_BG_RGB, bgAlpha)
                );
            }

            int uiAlpha = MathHelper.clamp(MathHelper.ceil(contentAlpha * 255.0F), 0, 255);
            if (uiAlpha > 0) {
                fireclient$renderBrandAndProgress(context, width, height, uiAlpha, fadeOutProgress);
            }
        } catch (Throwable ignored) {
            // Never interrupt or freeze Minecraft's resource loading loop
        }
    }

    @Unique
    private void fireclient$renderBrandAndProgress(DrawContext context, int width, int height, int uiAlpha, float fadeOutProgress) {
        int centerX = width / 2;
        int centerY = height / 2;

        // Top subtle flame trim (#FF5500 -> #FF2A00)
        fireclient$drawHorizontalGradient(context, 0, 0, width, 2, FIRECLIENT_FLAME_START_RGB, FIRECLIENT_FLAME_END_RGB, uiAlpha);

        // Bold enlarged FIRECLIENT wordmark rendered purely via 2D rectangles (visible from 0% before fonts load)
        int logoPixel = width < 320 ? 2 : 3;
        int logoH = 7 * logoPixel;
        int logoY = centerY - 34 - logoH / 2;
        String brand = "FIRECLIENT";
        int logoW = fireclient$measurePixelText(brand, logoPixel, logoPixel);
        int logoX = centerX - logoW / 2;

        // Subtle drop shadow + crisp white bold FIRE + subtle warm accent on CLIENT
        fireclient$drawPixelText(context, brand, logoX + logoPixel / 2 + 1, logoY + logoPixel / 2 + 1,
                logoPixel, logoPixel, fireclient$withAlpha(FIRECLIENT_SHADOW_RGB, Math.min(uiAlpha, 180)));
        fireclient$drawPixelText(context, "FIRE", logoX, logoY,
                logoPixel, logoPixel, fireclient$withAlpha(FIRECLIENT_TEXT_WHITE_RGB, uiAlpha));
        int fireW = fireclient$measurePixelText("FIRE", logoPixel, logoPixel) + logoPixel;
        fireclient$drawPixelText(context, "CLIENT", logoX + fireW, logoY,
                logoPixel, logoPixel, fireclient$withAlpha(0xE8EAF2, uiAlpha));

        // Flame gradient accent bar (#FF5500 -> #FF2A00) beneath the logo
        int accentW = Math.min(190, Math.max(108, logoW + 12));
        int accentX = centerX - accentW / 2;
        int accentY = logoY + logoH + 7;
        fireclient$drawHorizontalGradient(
                context,
                accentX,
                accentY,
                accentX + accentW,
                accentY + 3,
                FIRECLIENT_FLAME_START_RGB,
                FIRECLIENT_FLAME_END_RGB,
                uiAlpha
        );

        // Small 1.21.4 version tag using pure 2D bitmap digits
        int tagPixel = width < 320 ? 1 : 2;
        int tagY = accentY + 9;
        String versionTag = FireClient.MC_VERSION;
        int tagW = fireclient$measurePixelText(versionTag, tagPixel, tagPixel);
        fireclient$drawPixelText(
                context,
                versionTag,
                centerX - tagW / 2,
                tagY,
                tagPixel,
                tagPixel,
                fireclient$withAlpha(FIRECLIENT_TEXT_MUTED_RGB, uiAlpha)
        );

        // Progress bar track (#2A2A32) & flame fill (#FF5500 -> #FF2A00)
        int barW = Math.min(260, Math.max(130, width / 2));
        int barH = 6;
        int barX = centerX - barW / 2;
        int barY = tagY + 7 * tagPixel + 18;

        int borderColor = fireclient$withAlpha(FIRECLIENT_TRACK_BORDER_RGB, uiAlpha);
        context.fill(RenderLayer.getGuiOverlay(), barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, borderColor);
        context.fill(RenderLayer.getGuiOverlay(), barX, barY, barX + barW, barY + barH,
                fireclient$withAlpha(FIRECLIENT_TRACK_RGB, uiAlpha));

        float clampedProgress = MathHelper.clamp(this.progress, 0.0F, 1.0F);
        int fillW = Math.round(barW * clampedProgress);
        if (fillW > 0) {
            fireclient$drawHorizontalGradient(
                    context,
                    barX,
                    barY,
                    barX + fillW,
                    barY + barH,
                    FIRECLIENT_FLAME_START_RGB,
                    FIRECLIENT_FLAME_END_RGB,
                    uiAlpha
            );
        }

        // Percentage (%) below progress bar rendered purely via 2D bitmap digits (always visible from 0% -> 100%)
        int pct = MathHelper.clamp(Math.round(clampedProgress * 100.0F), 0, 100);
        String pctStr = pct + "%";
        int pctPixel = width < 320 ? 1 : 2;
        int pctW = fireclient$measurePixelText(pctStr, pctPixel, pctPixel);
        int pctY = barY + barH + 9;
        fireclient$drawPixelText(
                context,
                pctStr,
                centerX - pctW / 2,
                pctY,
                pctPixel,
                pctPixel,
                fireclient$withAlpha(FIRECLIENT_FLAME_START_RGB, uiAlpha)
        );

        // Optional localized status subtitle ONLY once fonts are already loaded (F3+T reload or after initial reload completes)
        boolean fontsReady = this.reloading || this.reload.isComplete() || fadeOutProgress >= 0.0F;
        TextRenderer textRenderer = this.client.textRenderer;
        if (fontsReady && textRenderer != null && uiAlpha >= 8) {
            String statusText;
            if (fadeOutProgress >= 0.0F || pct >= 100) {
                statusText = fireclient$tr("fireclient.splash.finishing", "Starting FireClient...");
            } else if (this.reloading) {
                statusText = fireclient$tr("fireclient.splash.reloading", "Reloading resource packs...");
            } else {
                statusText = fireclient$tr("fireclient.splash.loading", "Loading resources...");
            }
            int statusW = textRenderer.getWidth(statusText);
            int statusY = pctY + 7 * pctPixel + 7;
            if (statusY + textRenderer.fontHeight < height - 6) {
                context.drawTextWithShadow(
                        textRenderer,
                        statusText,
                        centerX - statusW / 2,
                        statusY,
                        fireclient$withAlpha(FIRECLIENT_TEXT_MUTED_RGB, uiAlpha)
                );
            }
        }
    }

    @Unique
    private static void fireclient$drawHorizontalGradient(
            DrawContext context,
            int x1,
            int y1,
            int x2,
            int y2,
            int startRgb,
            int endRgb,
            int alpha
    ) {
        int totalW = x2 - x1;
        if (totalW <= 0 || y2 <= y1 || alpha <= 0) {
            return;
        }
        int segments = Math.min(totalW, 24);
        int sr = (startRgb >> 16) & 0xFF;
        int sg = (startRgb >> 8) & 0xFF;
        int sb = startRgb & 0xFF;
        int er = (endRgb >> 16) & 0xFF;
        int eg = (endRgb >> 8) & 0xFF;
        int eb = endRgb & 0xFF;

        for (int i = 0; i < segments; i++) {
            int segX1 = x1 + (i * totalW) / segments;
            int segX2 = x1 + ((i + 1) * totalW) / segments;
            if (segX2 <= segX1) {
                continue;
            }
            float t = segments == 1 ? 0.0F : (float) i / (float) (segments - 1);
            int r = Math.round(sr + (er - sr) * t);
            int g = Math.round(sg + (eg - sg) * t);
            int b = Math.round(sb + (eb - sb) * t);
            int argb = ((alpha & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
            context.fill(RenderLayer.getGuiOverlay(), segX1, y1, segX2, y2, argb);
        }
    }

    @Unique
    private static int fireclient$measurePixelText(String text, int pixelSize, int spacing) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < text.length(); i++) {
            int cols = fireclient$glyphWidth(text.charAt(i));
            total += cols * pixelSize;
            if (i < text.length() - 1) {
                total += spacing;
            }
        }
        return total;
    }

    @Unique
    private static void fireclient$drawPixelText(
            DrawContext context,
            String text,
            int x,
            int y,
            int pixelSize,
            int spacing,
            int argb
    ) {
        int curX = x;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            byte[] rows = fireclient$glyphBitmap(ch);
            int cols = fireclient$glyphWidth(ch);
            if (rows != null) {
                for (int r = 0; r < rows.length; r++) {
                    int rowBits = rows[r] & 0xFF;
                    for (int c = 0; c < cols; c++) {
                        if ((rowBits & (1 << (cols - 1 - c))) != 0) {
                            int px = curX + c * pixelSize;
                            int py = y + r * pixelSize;
                            context.fill(RenderLayer.getGuiOverlay(), px, py, px + pixelSize, py + pixelSize, argb);
                        }
                    }
                }
            }
            curX += cols * pixelSize + spacing;
        }
    }

    @Unique
    private static int fireclient$glyphWidth(char ch) {
        return switch (ch) {
            case '.' -> 2;
            case 'I', '1' -> 4;
            default -> 5;
        };
    }

    @Unique
    private static byte[] fireclient$glyphBitmap(char ch) {
        return switch (ch) {
            case 'F' -> new byte[]{0b11111, 0b10000, 0b10000, 0b11110, 0b10000, 0b10000, 0b10000};
            case 'I' -> new byte[]{0b1111, 0b0110, 0b0110, 0b0110, 0b0110, 0b0110, 0b1111};
            case 'R' -> new byte[]{0b11110, 0b10001, 0b10001, 0b11110, 0b10100, 0b10010, 0b10001};
            case 'E' -> new byte[]{0b11111, 0b10000, 0b10000, 0b11110, 0b10000, 0b10000, 0b11111};
            case 'C' -> new byte[]{0b01111, 0b10000, 0b10000, 0b10000, 0b10000, 0b10000, 0b01111};
            case 'L' -> new byte[]{0b10000, 0b10000, 0b10000, 0b10000, 0b10000, 0b10000, 0b11111};
            case 'N' -> new byte[]{0b10001, 0b11001, 0b10101, 0b10011, 0b10001, 0b10001, 0b10001};
            case 'T' -> new byte[]{0b11111, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100};
            case '0' -> new byte[]{0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110};
            case '1' -> new byte[]{0b0110, 0b1110, 0b0110, 0b0110, 0b0110, 0b0110, 0b1111};
            case '2' -> new byte[]{0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111};
            case '3' -> new byte[]{0b11110, 0b00001, 0b00001, 0b01110, 0b00001, 0b00001, 0b11110};
            case '4' -> new byte[]{0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010};
            case '5' -> new byte[]{0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110};
            case '6' -> new byte[]{0b01110, 0b10000, 0b11110, 0b10001, 0b10001, 0b10001, 0b01110};
            case '7' -> new byte[]{0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000};
            case '8' -> new byte[]{0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110};
            case '9' -> new byte[]{0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00001, 0b01110};
            case '.' -> new byte[]{0b00, 0b00, 0b00, 0b00, 0b00, 0b11, 0b11};
            case '%' -> new byte[]{0b11001, 0b11010, 0b00100, 0b00100, 0b01011, 0b10011, 0b00000};
            default -> null;
        };
    }

    @Unique
    private static int fireclient$withAlpha(int rgb, int alpha) {
        return ((MathHelper.clamp(alpha, 0, 255) & 0xFF) << 24) | (rgb & 0x00FFFFFF);
    }

    @Unique
    private static boolean fireclient$isCustomSplashEnabled() {
        FireClient fc = FireClient.getInstance();
        if (fc == null) {
            return true;
        }
        return fc.isCustomSplashScreenEnabled();
    }

    @Unique
    private static String fireclient$tr(String key, String fallback) {
        FireClient fc = FireClient.getInstance();
        if (fc == null) {
            return fallback;
        }
        LanguageManager lang = fc.getLanguageManager();
        if (lang == null) {
            return fallback;
        }
        String translated = lang.tr(key);
        return (translated == null || translated.equals(key)) ? fallback : translated;
    }
}
