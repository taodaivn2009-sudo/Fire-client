package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.module.impl.ScoreboardBossbarModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.number.BlankNumberFormat;
import net.minecraft.scoreboard.number.NumberFormat;
import net.minecraft.scoreboard.number.StyledNumberFormat;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Hooks Minecraft 1.21.4 InGameHud#renderCrosshair (Custom Crosshair + F5 crosshair)
 * and InGameHud#renderScoreboardSidebar (ScoreboardBossbarModule: hide/no-scores/no-bg/scale).
 */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    @Shadow
    @Final
    private static Identifier CROSSHAIR_TEXTURE;

    @Shadow
    @Final
    private MinecraftClient client;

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
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.options == null || mc.options.hudHidden) {
            return;
        }
        if (mc.options.getPerspective().isFirstPerson()) {
            return;
        }
        if (mc.currentScreen != null || (mc.getDebugHud() != null && mc.getDebugHud().shouldShowDebugHud())) {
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

    @Inject(
            method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fireclient$customizeScoreboardSidebar(DrawContext context, ScoreboardObjective objective, CallbackInfo ci) {
        if (context == null || objective == null || this.client == null || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        ScoreboardBossbarModule mod = fc.getModuleManager().getModule(ScoreboardBossbarModule.class);
        if (mod == null || !mod.isEnabled()) {
            return;
        }
        if (mod.shouldHideScoreboard()) {
            ci.cancel();
            return;
        }

        boolean hideScores = mod.shouldHideScores();
        boolean hideBg = mod.shouldHideScoreboardBackground();
        float scale = mod.getScoreboardScale();
        if (!hideScores && !hideBg && Math.abs(scale - 1.0f) < 0.005f) {
            return;
        }

        TextRenderer textRenderer = this.client.textRenderer;
        if (textRenderer == null) {
            return;
        }

        Scoreboard scoreboard = objective.getScoreboard();
        NumberFormat numberFormat = hideScores
                ? BlankNumberFormat.INSTANCE
                : objective.getNumberFormatOr(StyledNumberFormat.RED);

        List<ScoreboardEntry> sorted = new ArrayList<>();
        for (ScoreboardEntry entry : scoreboard.getScoreboardEntries(objective)) {
            if (!entry.hidden()) {
                sorted.add(entry);
            }
        }
        sorted.sort(Comparator.comparingInt(ScoreboardEntry::value).reversed()
                .thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER));
        if (sorted.size() > 15) {
            sorted = sorted.subList(0, 15);
        }

        Text title = objective.getDisplayName();
        int titleWidth = textRenderer.getWidth(title);
        int maxWidth = titleWidth;
        int colonWidth = textRenderer.getWidth(": ");

        List<Text> displayNames = new ArrayList<>(sorted.size());
        List<Text> displayScores = new ArrayList<>(sorted.size());
        List<Integer> scoreWidths = new ArrayList<>(sorted.size());

        for (ScoreboardEntry entry : sorted) {
            Team team = scoreboard.getScoreHolderTeam(entry.owner());
            Text nameText = Team.decorateName(team, entry.name());
            Text scoreText = hideScores ? Text.empty() : entry.formatted(numberFormat);
            int scoreW = hideScores ? 0 : textRenderer.getWidth(scoreText);
            int rowW = textRenderer.getWidth(nameText) + (scoreW > 0 ? colonWidth + scoreW : 0);
            if (rowW > maxWidth) {
                maxWidth = rowW;
            }
            displayNames.add(nameText);
            displayScores.add(scoreText);
            scoreWidths.add(scoreW);
        }

        int lineCount = displayNames.size();
        int lineHeight = 9;
        int totalEntriesHeight = lineCount * lineHeight;
        int sw = context.getScaledWindowWidth();
        int sh = context.getScaledWindowHeight();
        int bottomY = sh / 2 + totalEntriesHeight / 3;
        int rightMargin = 3;
        int leftX = sw - maxWidth - rightMargin;
        int rightX = sw - rightMargin + 2;
        int topY = bottomY - totalEntriesHeight;

        int bgBodyColor = this.client.options != null ? this.client.options.getTextBackgroundColor(0.3f) : 0x4D000000;
        int bgHeaderColor = this.client.options != null ? this.client.options.getTextBackgroundColor(0.4f) : 0x66000000;

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        try {
            if (Math.abs(scale - 1.0f) >= 0.005f) {
                float pivotX = sw;
                float pivotY = sh * 0.5f;
                matrices.translate(pivotX, pivotY, 0.0f);
                matrices.scale(scale, scale, 1.0f);
                matrices.translate(-pivotX, -pivotY, 0.0f);
            }

            if (!hideBg) {
                context.fill(leftX - 2, topY - lineHeight - 1, rightX, topY - 1, bgHeaderColor);
                context.fill(leftX - 2, topY - 1, rightX, bottomY, bgBodyColor);
            }

            int titleX = leftX + maxWidth / 2 - titleWidth / 2;
            context.drawText(textRenderer, title, titleX, topY - lineHeight, 0xFFFFFFFF, false);

            for (int i = 0; i < lineCount; i++) {
                int rowY = bottomY - (lineCount - i) * lineHeight;
                context.drawText(textRenderer, displayNames.get(i), leftX, rowY, 0xFFFFFFFF, false);
                if (!hideScores) {
                    int scoreW = scoreWidths.get(i);
                    if (scoreW > 0) {
                        context.drawText(textRenderer, displayScores.get(i), rightX - scoreW, rowY, 0xFFFFFFFF, false);
                    }
                }
            }
        } finally {
            matrices.pop();
        }
        ci.cancel();
    }
}
