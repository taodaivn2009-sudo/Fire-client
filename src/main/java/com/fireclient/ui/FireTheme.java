package com.fireclient.ui;

import com.fireclient.ui.theme.ThemeManager;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Dynamic design system for FireClient (Minecraft 1.21.4).
 * Resolves all panel fills, borders, buttons, sliders, crests, embers, and HUD colors
 * live from {@link ThemeManager#get()} with guaranteed 0xAARRGGBB alpha and
 * luminance-aware foreground contrast.
 */
public final class FireTheme {

    // Legacy static constants retained for backward compatibility with any external references.
    public static final int BG_BACKDROP = 0x8A0B0D12;
    public static final int BG_TOPBAR = 0xE60B0D12;
    public static final int BG_PANEL = 0xEE0B0D12;
    public static final int BG_CARD = 0xEB141821;
    public static final int BG_CARD_HOVER = 0xF51E2432;
    public static final int BG_CONTROL = 0xF0181D28;
    public static final int BG_CONTROL_HOVER = 0xF5242B3B;
    public static final int BG_INPUT = 0xF2090B10;

    public static final int BORDER = 0xFF2A2E3B;
    public static final int BORDER_SUBTLE = 0xFF1F232E;
    public static final int BORDER_HOVER = 0xFFEF4444;

    public static final int FLAME_GOLD = 0xFFFFD15C;
    public static final int FLAME_BRIGHT = 0xFFFF7A14;
    public static final int FLAME_CORE = 0xFFEF4444;
    public static final int FLAME_DEEP = 0xFF991B1B;

    public static final int TEXT_PRIMARY = 0xFFF8FAFC;
    public static final int TEXT_SECONDARY = 0xFFCBD5E1;
    public static final int TEXT_MUTED = 0xFF94A3B8;

    public static final int CRIMSON = 0xFFEF4444;
    public static final int CRIMSON_BRIGHT = 0xFFF87171;
    public static final int CRIMSON_DARK = 0xFF991B1B;
    public static final int CRIMSON_SOFT_BG = 0x48EF4444;

    public static final int ENABLED_BG = 0xFFEF4444;
    public static final int ENABLED_HOVER = 0xFFF87171;
    public static final int ENABLED_BORDER = 0xFFFCA5A5;
    public static final int DISABLED_BG = 0xFF161A24;
    public static final int DISABLED_HOVER = 0xFF222836;

    public static final int HUD_BG = 0xB0141821;
    public static final int HUD_BORDER = 0xCC2A2E3B;
    public static final int HUD_EDIT_FILL = 0x55141821;
    public static final int HUD_EDIT_BORDER = 0xCCEF4444;
    public static final int HUD_GEAR_CYAN = 0xFFF59E0B;
    public static final int HUD_REMOVE_RED = 0xFFEF4444;

    private FireTheme() {
    }

    private static ThemeManager tm() {
        return ThemeManager.get();
    }

    public static boolean isDark() {
        return tm().isDarkMode();
    }

    public static int bgBackdrop() {
        return ThemeManager.withAlpha(tm().getEffectiveBgRgb(), isDark() ? 0x92 : 0x72);
    }

    public static int bgTopbar() {
        return tm().topbarBg();
    }

    public static int bgPanel() {
        return tm().windowBg();
    }

    public static int bgCard() {
        return tm().cardBg();
    }

    public static int bgCardHover() {
        return tm().cardHoverBg();
    }

    public static int bgControl() {
        return tm().controlBg();
    }

    public static int bgControlHover() {
        return tm().controlHoverBg();
    }

    public static int bgInput() {
        return tm().inputBg();
    }

    public static int border() {
        return tm().border();
    }

    public static int borderSubtle() {
        return tm().borderSubtle();
    }

    public static int borderHover() {
        return tm().borderHover();
    }

    public static int textPrimary() {
        return tm().textPrimary();
    }

    public static int textSecondary() {
        return tm().textSecondary();
    }

    public static int textMuted() {
        return tm().textMuted();
    }

    public static int textOnAccent() {
        return tm().textOnAccent();
    }

    public static int accent() {
        return tm().accent();
    }

    public static int accentHover() {
        return tm().accentHover();
    }

    public static int accentBright() {
        return tm().accentHover();
    }

    public static int accentDeep() {
        return tm().accentDeep();
    }

    public static int accentSoftBg() {
        return tm().accentSoftBg();
    }

    public static int statusError() {
        return tm().statusError();
    }

    public static int statusWarning() {
        return tm().statusWarning();
    }

    public static int statusSuccess() {
        return tm().statusSuccess();
    }

    public static int disabledBg() {
        int bg = tm().getEffectiveCardRgb();
        int shifted = isDark() ? ThemeManager.adjustBrightness(bg, -0.02f) : ThemeManager.adjustBrightness(bg, -0.06f);
        return ThemeManager.withAlpha(shifted, 220);
    }

    public static int disabledHover() {
        int bg = tm().getEffectiveCardRgb();
        int shifted = isDark() ? ThemeManager.adjustBrightness(bg, 0.03f) : ThemeManager.adjustBrightness(bg, -0.10f);
        return ThemeManager.withAlpha(shifted, 235);
    }

    public static int hudBg() {
        int alpha = Math.max(115, Math.min(245, Math.round(tm().getPanelOpacity() * 195.0f)));
        return ThemeManager.withAlpha(tm().getEffectiveCardRgb(), alpha);
    }

    public static int hudBorder() {
        if (tm().isSyncHudAccent()) {
            return withAlpha(accent(), 0xDD);
        }
        return withAlpha(border(), 0xCC);
    }

    /**
     * Resolves HUD text color: when {@code syncHudAccent} is enabled, adopts the active
     * theme accent while preserving full alpha; otherwise keeps the module's configured color.
     */
    public static int resolveHudTextColor(int configuredArgb) {
        if (tm().isSyncHudAccent()) {
            int alpha = (configuredArgb >>> 24) & 0xFF;
            return withAlpha(accent(), alpha < 16 ? 255 : alpha);
        }
        return configuredArgb;
    }

    /**
     * Draws a full-screen themed gradient backdrop for FireClient menus opened outside a world
     * or styled vanilla screens when no custom image background is active.
     */
    public static void drawMenuBackdrop(DrawContext context, int width, int height) {
        ThemeManager t = tm();
        int topBg = t.windowBgOpaque();
        int cardRgb = t.getEffectiveCardRgb();
        int accentRgb = t.getEffectiveAccentRgb();
        int botBg = 0xFF000000 | ThemeManager.blendRgb(cardRgb, accentRgb, t.isDarkMode() ? 0.10f : 0.06f);
        context.fillGradient(0, 0, width, height, topBg, botBg);

        int glowTop = (int) (height * 0.56f);
        context.fillGradient(
                0,
                glowTop,
                width,
                height,
                withAlpha(accentRgb, 0x00),
                withAlpha(accentRgb, t.isDarkMode() ? 0x2C : 0x18)
        );
    }

    public static void drawPanel(DrawContext context, int x, int y, int width, int height, int fillColor, int borderColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        ThemeManager.CornerStyle style = tm().getCornerStyle();

        if (style == ThemeManager.CornerStyle.CHAMFER && width >= 10 && height >= 10) {
            int chamfer = Math.min(3, Math.min(width, height) / 4);
            int bottomFill = isDark() ? darken(fillColor, 0.88f) : darken(fillColor, 0.96f);
            int cornerHighlight = lerpColor(borderColor, accentBright(), 0.42f);
            drawChamferedPanel(context, x, y, width, height, fillColor, bottomFill, borderColor, cornerHighlight, chamfer);
        } else if (style == ThemeManager.CornerStyle.SOFT && width >= 6 && height >= 6) {
            context.fill(x + 1, y, x + width - 1, y + height, fillColor);
            context.fill(x, y + 1, x + 1, y + height - 1, fillColor);
            context.fill(x + width - 1, y + 1, x + width, y + height - 1, fillColor);

            context.fill(x + 1, y, x + width - 1, y + 1, borderColor);
            context.fill(x + 1, y + height - 1, x + width - 1, y + height, borderColor);
            context.fill(x, y + 1, x + 1, y + height - 1, borderColor);
            context.fill(x + width - 1, y + 1, x + width, y + height - 1, borderColor);
        } else if (style == ThemeManager.CornerStyle.OUTLINE && width >= 4 && height >= 4) {
            context.fill(x, y, x + width, y + height, fillColor);
            context.drawBorder(x, y, width, height, borderColor);
            context.fill(x + 1, y + 1, x + width - 1, y + 2, withAlpha(accent(), 0x88));
        } else {
            context.fill(x, y, x + width, y + height, fillColor);
            context.drawBorder(x, y, width, height, borderColor);
        }
    }

    /**
     * Draws an octagonal chamfered panel with 45-degree beveled corners, vertical gradient fill,
     * border, and accented chamfer corners.
     */
    public static void drawChamferedPanel(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int topFill,
            int bottomFill,
            int borderColor,
            int cornerAccent,
            int chamfer
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int c = Math.max(0, Math.min(chamfer, Math.min(width / 3, height / 3)));
        if (c == 0) {
            context.fillGradient(x, y, x + width, y + height, topFill, bottomFill);
            context.drawBorder(x, y, width, height, borderColor);
            return;
        }

        // Top chamfered fill cap
        for (int row = 0; row < c; row++) {
            int inset = c - row;
            float t = (float) row / Math.max(1, height - 1);
            int rowCol = lerpColor(topFill, bottomFill, t);
            context.fill(x + inset, y + row, x + width - inset, y + row + 1, rowCol);
        }

        // Center body gradient fill
        float tMidTop = (float) c / Math.max(1, height - 1);
        float tMidBot = (float) (height - c) / Math.max(1, height - 1);
        context.fillGradient(
                x,
                y + c,
                x + width,
                y + height - c,
                lerpColor(topFill, bottomFill, tMidTop),
                lerpColor(topFill, bottomFill, tMidBot)
        );

        // Bottom chamfered fill cap
        for (int row = 0; row < c; row++) {
            int inset = row + 1;
            int drawY = y + height - c + row;
            float t = (float) (height - c + row) / Math.max(1, height - 1);
            int rowCol = lerpColor(topFill, bottomFill, t);
            context.fill(x + inset, drawY, x + width - inset, drawY + 1, rowCol);
        }

        // Outer straight border edges
        context.fill(x + c, y, x + width - c, y + 1, borderColor);
        context.fill(x + c, y + height - 1, x + width - c, y + height, borderColor);
        context.fill(x, y + c, x + 1, y + height - c, borderColor);
        context.fill(x + width - 1, y + c, x + width, y + height - c, borderColor);

        // Diagonal 45-degree corner bevels
        for (int i = 0; i <= c; i++) {
            int col = (i == 0 || i == c) ? cornerAccent : lerpColor(borderColor, cornerAccent, 0.65f);
            context.fill(x + c - i, y + i, x + c - i + 1, y + i + 1, col);
            context.fill(x + width - 1 - c + i, y + i, x + width - c + i, y + i + 1, col);
            context.fill(x + i, y + height - 1 - c + i, x + i + 1, y + height - c + i, col);
            context.fill(x + width - 1 - i, y + height - 1 - c + i, x + width - i, y + height - c + i, col);
        }
    }

    /**
     * Renders FireClient's chamfered themed button with dynamic accent primary styling,
     * semantic error danger styling, and subtle animated accent side wings.
     */
    public static void drawInfernalButton(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            float hoverProgress,
            boolean primary,
            boolean danger,
            boolean disabled
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        ThemeManager t = tm();
        float h = Math.max(0.0f, Math.min(1.0f, hoverProgress));
        ThemeManager.CornerStyle style = t.getCornerStyle();
        int chamfer = style == ThemeManager.CornerStyle.SHARP || style == ThemeManager.CornerStyle.OUTLINE
                ? 0
                : (height >= 20 ? 4 : (height >= 14 ? 3 : 2));

        if (disabled) {
            int disTop = disabledBg();
            int disBot = darken(disTop, 0.85f);
            int disBorder = borderSubtle();
            drawChamferedPanel(context, x, y, width, height, disTop, disBot, disBorder, disBorder, chamfer);
            return;
        }

        int accentCol = t.accent();
        int accentHov = t.accentHover();
        int accentDp = t.accentDeep();
        int topFill;
        int bottomFill;
        int borderCol;
        int cornerCol;

        if (primary) {
            topFill = lerpColor(accentCol, accentHov, h);
            bottomFill = lerpColor(accentDp, accentCol, h);
            borderCol = lerpColor(accentHov, t.textOnAccent(), 0.22f);
            cornerCol = lerpColor(accentHov, 0xFFFFFFFF, 0.35f);
        } else if (danger) {
            int err = t.statusError();
            int errDark = ThemeManager.withAlpha(ThemeManager.blendRgb(t.getEffectiveCardRgb(), err, 0.24f), 236);
            int errHover = ThemeManager.withAlpha(ThemeManager.blendRgb(t.getEffectiveCardRgb(), err, 0.46f), 246);
            topFill = lerpColor(errDark, errHover, h);
            bottomFill = darken(topFill, 0.80f);
            borderCol = lerpColor(withAlpha(err, 0xCC), err, h);
            cornerCol = lerpColor(err, 0xFFFFFFFF, 0.28f * h);
        } else {
            int baseTop = t.controlBg();
            int baseBot = t.cardBg();
            int hovTop = t.accentSoftBg();
            int hovBot = t.controlHoverBg();
            topFill = lerpColor(baseTop, hovTop, h);
            bottomFill = lerpColor(baseBot, hovBot, h);
            borderCol = lerpColor(t.border(), t.borderHover(), h);
            cornerCol = lerpColor(t.borderHover(), accentHov, 0.40f + 0.45f * h);
        }

        // Subtle outer accent halo when primary or hovered
        float glowStrength = primary ? (0.55f + 0.45f * h) : h;
        if (glowStrength > 0.08f && width >= 24 && height >= 14) {
            int haloAlpha = Math.round(glowStrength * (primary ? 82.0f : 56.0f));
            int haloBase = danger ? t.statusError() : accentCol;
            int haloCol = withAlpha(haloBase, haloAlpha);
            context.fill(x + chamfer, y - 1, x + width - chamfer, y, haloCol);
            context.fill(x + chamfer, y + height, x + width - chamfer, y + height + 1, haloCol);
            context.fill(x - 1, y + chamfer, x, y + height - chamfer, haloCol);
            context.fill(x + width, y + chamfer, x + width + 1, y + height - chamfer, haloCol);
        }

        drawChamferedPanel(context, x, y, width, height, topFill, bottomFill, borderCol, cornerCol, chamfer);

        // Inner top sheen line & bottom accent glow strip
        int innerLeft = x + chamfer + 1;
        int innerRight = x + width - chamfer - 1;
        if (innerRight > innerLeft && height >= 12) {
            int sheenCol = primary ? lerpColor(accentHov, 0xFFFFFFFF, 0.45f) : accentHov;
            int topSheenAlpha = primary ? 96 : (30 + Math.round(h * 64));
            context.fill(innerLeft, y + 1, innerRight, y + 2, withAlpha(sheenCol, topSheenAlpha));
            int botAlpha = primary ? 96 : (26 + Math.round(h * 72));
            int botTint = danger ? t.statusError() : accentCol;
            context.fill(innerLeft, y + height - 2, innerRight, y + height - 1, withAlpha(botTint, botAlpha));
        }

        // Stylized accent flame wings on primary CTA or strongly hovered wide buttons
        if ((primary || h > 0.45f) && width >= 96 && height >= 18) {
            float wingAlpha = primary ? (0.78f + 0.22f * h) : ((h - 0.45f) / 0.55f) * 0.72f;
            drawSideFlameWings(context, x, y, width, height, wingAlpha);
        }
    }

    /**
     * Draws stylized glowing accent wings flanking the left and right edges of highlighted buttons.
     */
    public static void drawSideFlameWings(DrawContext context, int x, int y, int width, int height, float intensity) {
        if (intensity <= 0.05f) {
            return;
        }
        int midY = y + height / 2;
        float pulse = 0.85f + 0.15f * (float) Math.sin(System.currentTimeMillis() / 160.0);
        float alpha = Math.max(0.0f, Math.min(1.0f, intensity * pulse));

        int baseAccent = accent();
        int brightAccent = accentBright();
        int coreAccent = lerpColor(brightAccent, 0xFFFFFFFF, 0.48f);

        int cOuter = withAlpha(baseAccent, Math.round(alpha * 180.0f));
        int cMid = withAlpha(brightAccent, Math.round(alpha * 220.0f));
        int cCore = withAlpha(coreAccent, Math.round(alpha * 240.0f));

        int wingLen = Math.min(14, Math.max(8, height / 2 + 2));
        for (int i = 0; i < wingLen; i++) {
            float frac = (float) i / Math.max(1, wingLen - 1);
            int halfThick = Math.max(1, Math.round((1.0f - frac) * (height * 0.28f)));
            int lift = Math.round(frac * frac * (height * 0.36f));
            int cy = midY - lift;

            int col = frac < 0.32f ? cCore : (frac < 0.68f ? cMid : cOuter);
            int lx = x - 2 - i;
            context.fill(lx, cy - halfThick, lx + 1, cy + Math.max(1, halfThick / 2), col);
            int rx = x + width + 1 + i;
            context.fill(rx, cy - halfThick, rx + 1, cy + Math.max(1, halfThick / 2), col);
        }

        int lowerLen = wingLen / 2;
        for (int i = 0; i < lowerLen; i++) {
            float frac = (float) i / Math.max(1, lowerLen);
            int cy = midY + 3 + Math.round(frac * 2.0f);
            int lx = x - 2 - i;
            int rx = x + width + 1 + i;
            context.fill(lx, cy, lx + 1, cy + 2, cOuter);
            context.fill(rx, cy, rx + 1, cy + 2, cOuter);
        }
    }

    /**
     * Renders a themed chamfered slider widget (used by both vanilla Minecraft Options and FireClient UI).
     */
    public static void drawInfernalSlider(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            double normalized,
            boolean hovered,
            boolean disabled
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        ThemeManager t = tm();
        double clamped = Math.max(0.0, Math.min(1.0, normalized));
        ThemeManager.CornerStyle style = t.getCornerStyle();
        int chamfer = (style == ThemeManager.CornerStyle.SHARP || style == ThemeManager.CornerStyle.OUTLINE)
                ? 0
                : (height >= 16 ? 3 : 2);

        int topFill = disabled ? disabledBg() : (hovered ? t.controlHoverBg() : t.inputBg());
        int botFill = disabled ? darken(disabledBg(), 0.85f) : darken(topFill, 0.88f);
        int borderCol = disabled ? t.borderSubtle() : (hovered ? t.borderHover() : t.border());
        int cornerCol = disabled ? t.borderSubtle() : (hovered ? t.accentHover() : t.borderHover());

        drawChamferedPanel(context, x, y, width, height, topFill, botFill, borderCol, cornerCol, chamfer);

        int innerX = x + 2;
        int innerY = y + 2;
        int innerW = Math.max(1, width - 4);
        int innerH = Math.max(1, height - 4);
        int fillW = (int) Math.round(innerW * clamped);

        if (fillW > 0 && !disabled) {
            drawHorizontalGradient(context, innerX, innerY, fillW, innerH, withAlpha(t.accentDeep(), 0xDC), withAlpha(t.accent(), 0xEB));
            context.fill(innerX, innerY, innerX + fillW, innerY + 1, withAlpha(lerpColor(t.accentHover(), 0xFFFFFFFF, 0.35f), 110));
        }

        // Handle bar
        int knobW = 6;
        int knobX = innerX + (int) Math.round((innerW - knobW) * clamped);
        int knobColor = disabled ? t.textMuted() : (hovered ? lerpColor(t.accentHover(), 0xFFFFFFFF, 0.35f) : t.accentHover());
        int knobBorder = disabled ? t.borderSubtle() : t.accentDeep();
        context.fill(knobX, y + 1, knobX + knobW, y + height - 1, knobColor);
        context.drawBorder(knobX, y + 1, knobW, height - 2, knobBorder);
    }

    /**
     * Renders the themed "FIRE CLIENT" title banner with flame crest & glowing aura.
     */
    public static void drawFieryTitleBanner(DrawContext context, TextRenderer textRenderer, int centerX, int centerY, float scale) {
        ThemeManager t = tm();
        String left = "FIRE";
        String right = "CLIENT";
        int spaceW = textRenderer.getWidth(" ");
        int leftW = textRenderer.getWidth(left);
        int rightW = textRenderer.getWidth(right);
        int totalTextW = Math.round((leftW + spaceW + rightW) * scale);
        int textH = Math.round(textRenderer.fontHeight * scale);

        int acc = t.accent();
        int accBright = t.accentHover();

        // Atmospheric accent halo behind wordmark
        int haloW = totalTextW + 34;
        int haloH = textH + 18;
        context.fillGradient(
                centerX - haloW / 2,
                centerY - haloH / 2,
                centerX + haloW / 2,
                centerY + haloH / 2,
                withAlpha(acc, 0x00),
                withAlpha(acc, 0x34)
        );

        // Stylized flame crest centered above wordmark
        int crestR = Math.max(7, Math.round(8 * scale));
        int crestY = centerY - textH / 2 - Math.max(3, crestR / 2);
        drawFlameCrest(context, centerX, crestY, crestR);

        int startX = centerX - totalTextW / 2;
        int textY = centerY - textH / 2 + 2;

        context.getMatrices().push();
        context.getMatrices().translate(startX, textY, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        int shadowCol = withAlpha(t.getEffectiveBgRgb(), 0xE0);
        context.drawText(textRenderer, left, 1, 1, shadowCol, false);
        context.drawText(textRenderer, left, -1, 0, withAlpha(t.accentDeep(), 0xAA), false);
        context.drawText(textRenderer, right, leftW + spaceW + 1, 1, shadowCol, false);
        context.drawTextWithShadow(textRenderer, left, 0, 0, accBright);
        context.drawTextWithShadow(textRenderer, right, leftW + spaceW, 0, t.textPrimary());
        context.getMatrices().pop();

        // Underline accent bar
        int barW = Math.max(68, totalTextW + 14);
        int barY = centerY + textH / 2 + 5;
        drawHorizontalGradient(context, centerX - barW / 2, barY, barW / 2, 2, withAlpha(acc, 0x22), accBright);
        drawHorizontalGradient(context, centerX, barY, barW / 2, 2, accBright, withAlpha(acc, 0x22));
    }

    /**
     * Draws a crisp multi-layered flame crest icon colored with the active theme accent.
     */
    public static void drawFlameCrest(DrawContext context, int cx, int cy, int radius) {
        int r = Math.max(5, radius);
        int acc = accent();
        int accMid = accentBright();
        int accCore = lerpColor(accMid, 0xFFFFFFFF, 0.55f);
        int accTip = lerpColor(acc, accentDeep(), 0.25f);

        for (int i = 0; i < r * 2; i++) {
            float frac = (float) i / Math.max(1, r * 2 - 1);
            int y = cy + r - i;
            double curve = Math.sin(frac * Math.PI);
            int halfW = Math.max(1, (int) Math.round(curve * r * 0.72));
            int sway = (int) Math.round(Math.sin(frac * 4.2) * (r * 0.12));
            int col = frac < 0.35f ? accCore : (frac < 0.72f ? accMid : accTip);
            context.fill(cx + sway - halfW, y, cx + sway + halfW, y + 1, col);
        }
        int innerR = Math.max(2, r / 2);
        int brightCore = lerpColor(accMid, 0xFFFFFFFF, 0.72f);
        for (int i = 0; i < innerR * 2; i++) {
            float frac = (float) i / Math.max(1, innerR * 2 - 1);
            int y = cy + r - 2 - i;
            int halfW = Math.max(1, (int) Math.round(Math.sin(frac * Math.PI) * innerR * 0.55));
            context.fill(cx - halfW, y, cx + halfW, y + 1, brightCore);
        }
    }

    public static void drawHorizontalGradient(DrawContext context, int x, int y, int width, int height, int leftColor, int rightColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int steps = Math.max(1, Math.min(width, 28));
        for (int i = 0; i < steps; i++) {
            int sx = x + (width * i) / steps;
            int ex = x + (width * (i + 1)) / steps;
            float t = steps == 1 ? 0.0f : (float) i / (steps - 1);
            context.fill(sx, y, ex, y + height, lerpColor(leftColor, rightColor, t));
        }
    }

    public static void drawCrimsonBar(DrawContext context, int x, int y, int width, int height) {
        drawHorizontalGradient(context, x, y, width, height, accent(), accentBright());
    }

    public static void drawEmblem(DrawContext context, int cx, int cy, int radius) {
        int r = Math.max(6, radius);
        int outerRing = accentBright();
        int flameCol = accent();
        int coreCol = lerpColor(outerRing, 0xFFFFFFFF, 0.55f);
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                double d = Math.hypot(dx, dy);
                if (d >= r - 1.6 && d <= r + 0.3 && (dx < r * 0.5 || dy > -r * 0.25)) {
                    context.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, outerRing);
                }
            }
        }
        for (int i = 0; i < r + 2; i++) {
            int y = cy + r / 2 - i;
            int halfW = Math.max(1, (int) Math.round(Math.sin((double) i / (r + 2) * Math.PI) * (r * 0.48)));
            int offsetX = (i - r / 2) / 3;
            int color = i < r / 3 ? coreCol : flameCol;
            context.fill(cx + offsetX - halfW, y, cx + offsetX + halfW, y + 1, color);
        }
    }

    public static void drawGearIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 3, cy - 3, 6, 6, color);
        ctx.fill(cx - 1, cy - 5, cx + 1, cy - 3, color);
        ctx.fill(cx - 1, cy + 3, cx + 1, cy + 5, color);
        ctx.fill(cx - 5, cy - 1, cx - 3, cy + 1, color);
        ctx.fill(cx + 3, cy - 1, cx + 5, cy + 1, color);
    }

    public static void drawBackgroundIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 4, 10, 8, color);
        ctx.fill(cx - 3, cy - 2, cx - 1, cy, accentBright());
        ctx.fill(cx - 3, cy + 2, cx + 4, cy + 3, color);
        ctx.fill(cx - 1, cy + 1, cx + 3, cy + 2, color);
        ctx.fill(cx + 1, cy, cx + 2, cy + 1, color);
    }

    public static void drawPaletteIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 4, 10, 8, color);
        ctx.fill(cx - 3, cy - 2, cx - 1, cy, accent());
        ctx.fill(cx + 1, cy - 2, cx + 3, cy, accentBright());
        ctx.fill(cx - 1, cy + 1, cx + 1, cy + 3, statusSuccess());
    }

    public static void drawProfilesIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 5, 8, 8, color);
        ctx.fill(cx - 2, cy - 2, cx + 5, cy + 5, bgCard());
        ctx.drawBorder(cx - 2, cy - 2, 7, 7, color);
    }

    public static void drawHeartIcon(DrawContext ctx, int cx, int cy, int color, boolean filled) {
        if (filled) {
            ctx.fill(cx - 4, cy - 3, cx - 1, cy, color);
            ctx.fill(cx + 1, cy - 3, cx + 4, cy, color);
            ctx.fill(cx - 4, cy - 1, cx + 4, cy + 1, color);
            ctx.fill(cx - 3, cy + 1, cx + 3, cy + 2, color);
            ctx.fill(cx - 2, cy + 2, cx + 2, cy + 3, color);
            ctx.fill(cx - 1, cy + 3, cx + 1, cy + 4, color);
        } else {
            ctx.fill(cx - 4, cy - 3, cx - 1, cy - 2, color);
            ctx.fill(cx + 1, cy - 3, cx + 4, cy - 2, color);
            ctx.fill(cx - 5, cy - 2, cx - 4, cy, color);
            ctx.fill(cx + 4, cy - 2, cx + 5, cy, color);
            ctx.fill(cx - 1, cy - 2, cx + 1, cy - 1, color);
            ctx.fill(cx - 4, cy, cx - 3, cy + 1, color);
            ctx.fill(cx + 3, cy, cx + 4, cy + 1, color);
            ctx.fill(cx - 3, cy + 1, cx - 2, cy + 2, color);
            ctx.fill(cx + 2, cy + 1, cx + 3, cy + 2, color);
            ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
            ctx.fill(cx + 1, cy + 2, cx + 2, cy + 3, color);
            ctx.fill(cx - 1, cy + 3, cx + 1, cy + 4, color);
        }
    }

    public static void drawGridIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 4, cy - 4, cx - 1, cy - 1, color);
        ctx.fill(cx + 1, cy - 4, cx + 4, cy - 1, color);
        ctx.fill(cx - 4, cy + 1, cx - 1, cy + 4, color);
        ctx.fill(cx + 1, cy + 1, cx + 4, cy + 4, color);
    }

    public static void drawHudLayoutIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 4, 10, 8, color);
        ctx.fill(cx - 3, cy - 2, cx, cy, color);
        ctx.fill(cx + 1, cy + 1, cx + 3, cy + 2, color);
    }

    public static void drawResetIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 4, cy - 4, 8, 8, color);
        ctx.fill(cx, cy - 4, cx + 4, cy - 2, bgControl());
        ctx.fill(cx + 1, cy - 5, cx + 4, cy - 2, color);
    }

    public static void drawMinusIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 3, cy - 1, cx + 3, cy + 1, color);
    }

    public static void drawPlayerBadgeIcon(DrawContext ctx, int x, int y, int size) {
        ctx.fill(x, y, x + size, y + size, 0xFF7A563C);
        ctx.fill(x, y, x + size, y + Math.max(2, size / 3), 0xFF3A2416);
        int eyeY = y + size / 2;
        ctx.fill(x + 2, eyeY, x + 4, eyeY + 2, 0xFFFFFFFF);
        ctx.fill(x + size - 4, eyeY, x + size - 2, eyeY + 2, 0xFFFFFFFF);
        ctx.fill(x + 3, eyeY, x + 4, eyeY + 2, 0xFF2E3A7A);
        ctx.fill(x + size - 4, eyeY, x + size - 3, eyeY + 2, 0xFF2E3A7A);
        ctx.drawBorder(x, y, size, size, border());
    }

    public static int darken(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.max(0, Math.min(255, Math.round(((argb >>> 16) & 0xFF) * factor)));
        int g = Math.max(0, Math.min(255, Math.round(((argb >>> 8) & 0xFF) * factor)));
        int b = Math.max(0, Math.min(255, Math.round((argb & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int lerpColor(int argbA, int argbB, float t) {
        float clamped = Math.max(0.0f, Math.min(1.0f, t));
        int a1 = (argbA >>> 24) & 0xFF;
        int r1 = (argbA >>> 16) & 0xFF;
        int g1 = (argbA >>> 8) & 0xFF;
        int b1 = argbA & 0xFF;

        int a2 = (argbB >>> 24) & 0xFF;
        int r2 = (argbB >>> 16) & 0xFF;
        int g2 = (argbB >>> 8) & 0xFF;
        int b2 = argbB & 0xFF;

        int a = Math.round(a1 + (a2 - a1) * clamped);
        int r = Math.round(r1 + (r2 - r1) * clamped);
        int g = Math.round(g1 + (g2 - g1) * clamped);
        int b = Math.round(b1 + (b2 - b1) * clamped);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int withAlpha(int argb, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return (clamped << 24) | (argb & 0x00FFFFFF);
    }

    /**
     * Animated themed atmospheric backdrop with rising accent embers used when no
     * custom image background is active.
     */
    public static final class EmberBackground {
        private static final int PARTICLE_COUNT = 46;

        private final float[] px = new float[PARTICLE_COUNT];
        private final float[] py = new float[PARTICLE_COUNT];
        private final float[] speedY = new float[PARTICLE_COUNT];
        private final float[] driftX = new float[PARTICLE_COUNT];
        private final float[] phase = new float[PARTICLE_COUNT];
        private final int[] size = new int[PARTICLE_COUNT];
        private final float[] baseAlpha = new float[PARTICLE_COUNT];
        private final float[] colorMix = new float[PARTICLE_COUNT];

        private boolean initialized = false;
        private long lastNanos = 0L;
        private float elapsed = 0.0f;

        private void ensureInitialized(int width, int height) {
            if (initialized) {
                return;
            }
            Random random = new Random(0xF1AE2025L);
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                px[i] = random.nextFloat() * Math.max(1, width);
                py[i] = random.nextFloat() * Math.max(1, height);
                speedY[i] = 15.0f + random.nextFloat() * 28.0f;
                driftX[i] = (random.nextFloat() - 0.5f) * 16.0f;
                phase[i] = random.nextFloat() * 6.28318f;
                size[i] = random.nextFloat() > 0.72f ? 2 : 1;
                baseAlpha[i] = 0.28f + random.nextFloat() * 0.55f;
                colorMix[i] = random.nextFloat();
            }
            initialized = true;
            lastNanos = System.nanoTime();
        }

        public void render(DrawContext context, int width, int height) {
            ensureInitialized(width, height);

            long now = System.nanoTime();
            float dt = lastNanos == 0L ? 0.016f : Math.min(0.05f, (now - lastNanos) / 1_000_000_000.0f);
            lastNanos = now;
            elapsed += dt;

            ThemeManager t = tm();
            int accentCol = t.accent();
            int accentBrightCol = t.accentHover();
            int topBg = t.windowBgOpaque();
            int botBg = 0xFF000000 | ThemeManager.blendRgb(t.getEffectiveCardRgb(), t.getEffectiveAccentRgb(), t.isDarkMode() ? 0.14f : 0.08f);

            context.fillGradient(0, 0, width, height, topBg, botBg);

            // Bottom horizon bloom using theme accent
            int glowTop = (int) (height * 0.54f);
            context.fillGradient(
                    0,
                    glowTop,
                    width,
                    height,
                    withAlpha(accentCol, 0x00),
                    withAlpha(accentCol, t.isDarkMode() ? 0x42 : 0x22)
            );
            int floorTop = (int) (height * 0.86f);
            context.fillGradient(
                    0,
                    floorTop,
                    width,
                    height,
                    withAlpha(accentBrightCol, 0x00),
                    withAlpha(accentBrightCol, t.isDarkMode() ? 0x40 : 0x1E)
            );
            if (t.isDarkMode()) {
                context.fillGradient(0, 0, width, Math.max(1, height / 4), withAlpha(topBg, 0xA8), withAlpha(topBg, 0x00));
            }

            // Rising accent embers
            int emberSpark = lerpColor(accentBrightCol, 0xFFFFFFFF, 0.42f);
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                py[i] -= speedY[i] * dt;
                px[i] += (driftX[i] + (float) Math.sin(elapsed * 1.4f + phase[i]) * 9.0f) * dt;

                if (py[i] < -4.0f) {
                    py[i] = height + 4.0f;
                    px[i] = (px[i] + width * 0.37f) % Math.max(1, width);
                }
                if (px[i] < -4.0f) {
                    px[i] = width + 2.0f;
                } else if (px[i] > width + 4.0f) {
                    px[i] = -2.0f;
                }

                float heightFactor = Math.max(0.0f, Math.min(1.0f, py[i] / Math.max(1.0f, height)));
                float flicker = 0.68f + 0.32f * (float) Math.sin(elapsed * 4.2f + phase[i]);
                int alpha = Math.round(255.0f * baseAlpha[i] * heightFactor * flicker);
                if (alpha <= 6) {
                    continue;
                }

                int emberRgb = lerpColor(accentCol, emberSpark, colorMix[i]);
                int color = withAlpha(emberRgb, alpha);
                int ix = Math.round(px[i]);
                int iy = Math.round(py[i]);
                int s = size[i];
                context.fill(ix, iy, ix + s, iy + s, color);
            }
        }
    }
}
