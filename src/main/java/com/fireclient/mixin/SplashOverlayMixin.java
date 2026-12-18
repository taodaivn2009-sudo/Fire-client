package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Replaces the default Mojang red SplashOverlay with a lightweight 2D DrawContext
 * FireClient loading screen on Minecraft 1.21.4 while preserving the exact vanilla
 * ResourceReload completion, exception handling, F3+T reload, and fade lifecycle.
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

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    @Final
    private ResourceReload reload;

    @Shadow
    @Final
    private Consumer<Optional<Throwable>> exceptionHandler;

    @Shadow
    @Final
    private boolean reloading;

    @Shadow
    private float progress;

    @Shadow
    private long reloadCompleteTime;

    @Shadow
    private long reloadStartTime;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void fireclient$renderCustomSplash(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!fireclient$isCustomSplashEnabled()) {
            return;
        }
        if (this.client == null || this.reload == null || context == null) {
            return;
        }

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        long now = Util.getMeasuringTimeMs();
        if (this.reloading && this.reloadStartTime == -1L) {
            this.reloadStartTime = now;
        }

        float fadeOutProgress = this.reloadCompleteTime > -1L ? (float) (now - this.reloadCompleteTime) / 1000.0F : -1.0F;
        float fadeInProgress = this.reloadStartTime > -1L ? (float) (now - this.reloadStartTime) / 500.0F : -1.0F;

        int bgAlpha;
        float contentAlpha;

        if (fadeOutProgress >= 1.0F) {
            if (this.client.currentScreen != null) {
                this.client.currentScreen.render(context, 0, 0, delta);
                context.draw();
            }
            float fade = 1.0F - MathHelper.clamp(fadeOutProgress - 1.0F, 0.0F, 1.0F);
            bgAlpha = MathHelper.ceil(fade * 255.0F);
            contentAlpha = fade;
        } else if (this.reloading) {
            if (this.client.currentScreen != null && fadeInProgress < 1.0F) {
                this.client.currentScreen.render(context, mouseX, mouseY, delta);
                context.draw();
            }
            bgAlpha = MathHelper.ceil(MathHelper.clamp((double) fadeInProgress, 0.15, 1.0) * 255.0);
            contentAlpha = MathHelper.clamp(fadeInProgress, 0.0F, 1.0F);
        } else {
            bgAlpha = 255;
            contentAlpha = 1.0F;
        }

        // Smoothly interpolate vanilla reload progress (0.0 -> 1.0)
        float rawProgress = this.reload.getProgress();
        this.progress = MathHelper.clamp(this.progress * 0.95F + rawProgress * 0.050000012F, 0.0F, 1.0F);

        // Dark background (#121216) matching vanilla fade alpha
        if (bgAlpha > 0) {
            context.fill(0, 0, width, height, fireclient$withAlpha(FIRECLIENT_BG_RGB, bgAlpha));
            context.draw();
        }

        int uiAlpha = MathHelper.clamp(MathHelper.ceil(contentAlpha * 255.0F), 0, 255);
        if (uiAlpha > 0) {
            fireclient$renderBrandAndProgress(context, width, height, uiAlpha, fadeOutProgress);
        }

        // Exact vanilla completion & cleanup lifecycle (safe for both initial boot and F3+T reload)
        if (fadeOutProgress >= 2.0F) {
            this.client.setOverlay(null);
        }

        if (this.reloadCompleteTime == -1L && this.reload.isComplete() && (!this.reloading || fadeInProgress >= 2.0F)) {
            try {
                this.reload.throwException();
                if (this.exceptionHandler != null) {
                    this.exceptionHandler.accept(Optional.empty());
                }
            } catch (Throwable throwable) {
                if (this.exceptionHandler != null) {
                    this.exceptionHandler.accept(Optional.of(throwable));
                }
            }

            this.reloadCompleteTime = Util.getMeasuringTimeMs();
            if (this.client.currentScreen != null) {
                this.client.currentScreen.init(this.client, width, height);
            }
        }

        ci.cancel();
    }

    @Unique
    private void fireclient$renderBrandAndProgress(DrawContext context, int width, int height, int uiAlpha, float fadeOutProgress) {
        int centerX = width / 2;
        int centerY = height / 2;
        TextRenderer textRenderer = this.client.textRenderer;

        // Top subtle flame trim
        fireclient$drawHorizontalGradient(context, 0, 0, width, 2, FIRECLIENT_FLAME_START_RGB, FIRECLIENT_FLAME_END_RGB, uiAlpha);

        // Enlarged bold FIRECLIENT wordmark
        int logoBottomY = centerY - 22;
        if (textRenderer != null && uiAlpha >= 6) {
            float logoScale = width < 300 ? 2.0F : 2.6F;
            Text brandText = Text.literal(fireclient$tr("fireclient.brand", "FIRECLIENT")).formatted(Formatting.BOLD);
            int rawLogoW = textRenderer.getWidth(brandText);
            int scaledLogoH = Math.round(textRenderer.fontHeight * logoScale);
            int logoY = centerY - 36 - scaledLogoH / 2;
            logoBottomY = logoY + scaledLogoH;

            context.getMatrices().push();
            context.getMatrices().translate((float) centerX, (float) logoY, 0.0F);
            context.getMatrices().scale(logoScale, logoScale, 1.0F);
            context.drawTextWithShadow(
                    textRenderer,
                    brandText,
                    -rawLogoW / 2,
                    0,
                    fireclient$withAlpha(FIRECLIENT_TEXT_WHITE_RGB, uiAlpha)
            );
            context.getMatrices().pop();
        }

        // Flame gradient accent bar (#FF5500 -> #FF2A00) beneath the logo
        int accentW = Math.min(180, Math.max(100, width / 3));
        int accentX = centerX - accentW / 2;
        int accentY = logoBottomY + 6;
        fireclient$drawHorizontalGradient(context, accentX, accentY, accentX + accentW, accentY + 3,
                FIRECLIENT_FLAME_START_RGB, FIRECLIENT_FLAME_END_RGB, uiAlpha);

        // Small 1.21.4 version tag
        int tagY = accentY + 9;
        if (textRenderer != null && uiAlpha >= 6) {
            String versionTag = fireclient$tr("fireclient.version_badge", FireClient.MC_VERSION);
            int tagW = textRenderer.getWidth(versionTag);
            context.drawTextWithShadow(
                    textRenderer,
                    versionTag,
                    centerX - tagW / 2,
                    tagY,
                    fireclient$withAlpha(FIRECLIENT_TEXT_MUTED_RGB, uiAlpha)
            );
        }

        // Progress bar track (#2A2A32) & flame fill (#FF5500 -> #FF2A00)
        int barW = Math.min(260, Math.max(130, width / 2));
        int barH = 6;
        int barX = centerX - barW / 2;
        int barY = tagY + 26;

        // Subtle 1px outer border
        int borderColor = fireclient$withAlpha(FIRECLIENT_TRACK_BORDER_RGB, uiAlpha);
        context.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, borderColor);
        // Dark track interior (#2A2A32)
        context.fill(barX, barY, barX + barW, barY + barH, fireclient$withAlpha(FIRECLIENT_TRACK_RGB, uiAlpha));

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

        // Percentage (%) and localized status line below progress bar
        if (textRenderer != null && uiAlpha >= 6) {
            int pct = MathHelper.clamp(Math.round(clampedProgress * 100.0F), 0, 100);
            String statusText;
            if (fadeOutProgress >= 0.0F || pct >= 100) {
                statusText = fireclient$tr("fireclient.splash.finishing", "Starting FireClient...");
            } else if (this.reloading) {
                statusText = fireclient$tr("fireclient.splash.reloading", "Reloading resource packs...");
            } else {
                statusText = fireclient$tr("fireclient.splash.loading", "Loading resources...");
            }

            String pctLabel = pct + "%";
            String combined = statusText + "  " + pctLabel;
            int combinedW = textRenderer.getWidth(combined);
            int statusW = textRenderer.getWidth(statusText + "  ");
            int textY = barY + barH + 9;
            int startX = centerX - combinedW / 2;

            context.drawTextWithShadow(
                    textRenderer,
                    statusText,
                    startX,
                    textY,
                    fireclient$withAlpha(FIRECLIENT_TEXT_MUTED_RGB, uiAlpha)
            );
            context.drawTextWithShadow(
                    textRenderer,
                    pctLabel,
                    startX + statusW,
                    textY,
                    fireclient$withAlpha(FIRECLIENT_FLAME_START_RGB, uiAlpha)
            );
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
            context.fill(segX1, y1, segX2, y2, argb);
        }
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
