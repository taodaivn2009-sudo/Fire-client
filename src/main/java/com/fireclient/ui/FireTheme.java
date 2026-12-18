package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.theme.ThemeManager;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Infernal Obsidian & Molten Flame design system for FireClient (Minecraft 1.21.4).
 * Provides chamfered volcanic obsidian panels, glowing orange-gold beveled buttons with
 * flame-wing accents, molten sliders, fiery logo lockup, and pure 2D vector iconography.
 */
public final class FireTheme {

    // Infernal Obsidian & Molten Flame static tokens
    public static final int BG_BACKDROP = 0x8A0A0304;
    public static final int BG_TOPBAR = 0xE6140606;
    public static final int BG_PANEL = 0xEE140707;
    public static final int BG_CARD = 0xEB1D0A09;
    public static final int BG_CARD_HOVER = 0xF52F110C;
    public static final int BG_CONTROL = 0xF0220C0A;
    public static final int BG_CONTROL_HOVER = 0xF538140E;
    public static final int BG_INPUT = 0xF2140707;

    public static final int BORDER = 0xFF8A3210;
    public static final int BORDER_SUBTLE = 0xFF4D1C0B;
    public static final int BORDER_HOVER = 0xFFFF8C1A;

    public static final int FLAME_GOLD = 0xFFFFD15C;
    public static final int FLAME_BRIGHT = 0xFFFF7A14;
    public static final int FLAME_CORE = 0xFFE63208;
    public static final int FLAME_DEEP = 0xFF8F1206;

    public static final int TEXT_PRIMARY = 0xFFFFF7EE;
    public static final int TEXT_SECONDARY = 0xFFD9B29A;
    public static final int TEXT_MUTED = 0xFF9C725E;

    public static final int CRIMSON = 0xFFE63B0E;
    public static final int CRIMSON_BRIGHT = 0xFFFF7B1A;
    public static final int CRIMSON_DARK = 0xFF9A1806;
    public static final int CRIMSON_SOFT_BG = 0x48E63B0E;

    public static final int ENABLED_BG = 0xFFC93D0A;
    public static final int ENABLED_HOVER = 0xFFE85610;
    public static final int ENABLED_BORDER = 0xFFFFB845;
    public static final int DISABLED_BG = 0xFF24100E;
    public static final int DISABLED_HOVER = 0xFF361813;

    public static final int HUD_BG = 0xA8160707;
    public static final int HUD_BORDER = 0xB8B84814;
    public static final int HUD_EDIT_FILL = 0x66240B08;
    public static final int HUD_EDIT_BORDER = 0xCCFF8824;
    public static final int HUD_GEAR_CYAN = 0xFFFFC145;
    public static final int HUD_REMOVE_RED = 0xFFFF3D2E;

    private FireTheme() {
    }

    private static ThemeManager tm() {
        FireClient fc = FireClient.getInstance();
        return fc != null ? fc.getThemeManager() : null;
    }

    public static boolean isDark() {
        ThemeManager t = tm();
        return t == null || t.isDarkMode();
    }

    private static int applyOpacity(int rgb, float baseScale) {
        ThemeManager t = tm();
        float op = t != null ? t.getPanelOpacity() : 0.92f;
        int a = Math.max(48, Math.min(255, Math.round(255.0f * op * baseScale)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    public static int bgBackdrop() {
        return isDark() ? 0x920B0304 : 0x70EEDFD5;
    }

    public static int bgTopbar() {
        return isDark() ? applyOpacity(0x130606, 0.96f) : applyOpacity(0xF6EBE2, 0.96f);
    }

    public static int bgPanel() {
        return isDark() ? applyOpacity(0x150707, 1.0f) : applyOpacity(0xFAF3EC, 1.0f);
    }

    public static int bgCard() {
        return isDark() ? applyOpacity(0x1F0B09, 0.96f) : applyOpacity(0xFFFFFF, 0.96f);
    }

    public static int bgCardHover() {
        return isDark() ? applyOpacity(0x32120C, 1.0f) : applyOpacity(0xFDECE0, 1.0f);
    }

    public static int bgControl() {
        return isDark() ? applyOpacity(0x230C0A, 0.98f) : applyOpacity(0xF5E5D8, 0.98f);
    }

    public static int bgControlHover() {
        return isDark() ? applyOpacity(0x3A150E, 1.0f) : applyOpacity(0xF7D8C2, 1.0f);
    }

    public static int bgInput() {
        return isDark() ? applyOpacity(0x130606, 0.98f) : applyOpacity(0xFFFFFF, 0.98f);
    }

    public static int border() {
        return isDark() ? 0xFF8C3512 : 0xFFD9A688;
    }

    public static int borderSubtle() {
        return isDark() ? 0xFF4F1D0C : 0xFFE8C8B4;
    }

    public static int borderHover() {
        return isDark() ? 0xFFFF9824 : 0xFFE65A14;
    }

    public static int textPrimary() {
        return isDark() ? 0xFFFFF7EE : 0xFF1E0E0A;
    }

    public static int textSecondary() {
        return isDark() ? 0xFFDAB49C : 0xFF6B3E2E;
    }

    public static int textMuted() {
        return isDark() ? 0xFF9C725E : 0xFF916755;
    }

    public static int accent() {
        ThemeManager t = tm();
        return t != null ? t.getAccentArgb() : CRIMSON;
    }

    public static int accentBright() {
        ThemeManager t = tm();
        return t != null ? t.getAccentBrightArgb() : FLAME_GOLD;
    }

    public static int accentSoftBg() {
        ThemeManager t = tm();
        return t != null ? t.getAccentSoftBgArgb() : CRIMSON_SOFT_BG;
    }

    public static int disabledBg() {
        return isDark() ? DISABLED_BG : 0xFFE8D8CE;
    }

    public static int disabledHover() {
        return isDark() ? DISABLED_HOVER : 0xFFDCC3B4;
    }

    public static int hudBg() {
        return isDark() ? applyOpacity(0x180807, 0.72f) : applyOpacity(0xFDF6F0, 0.82f);
    }

    public static int hudBorder() {
        return isDark() ? 0xA8B84814 : 0xB8D98A54;
    }

    public static void drawPanel(DrawContext context, int x, int y, int width, int height, int fillColor, int borderColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        ThemeManager t = tm();
        ThemeManager.CornerStyle style = t != null ? t.getCornerStyle() : ThemeManager.CornerStyle.CHAMFER;

        if (style == ThemeManager.CornerStyle.CHAMFER && width >= 10 && height >= 10) {
            int chamfer = Math.min(3, Math.min(width, height) / 4);
            int bottomFill = darken(fillColor, 0.82f);
            int cornerGold = lerpColor(borderColor, FLAME_GOLD, 0.42f);
            drawChamferedPanel(context, x, y, width, height, fillColor, bottomFill, borderColor, cornerGold, chamfer);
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
            context.fill(x + 1, y + 1, x + width - 1, y + 2, withAlpha(accentBright(), 0x88));
        } else {
            context.fill(x, y, x + width, y + height, fillColor);
            context.drawBorder(x, y, width, height, borderColor);
        }
    }

    /**
     * Draws an octagonal chamfered panel with 45-degree beveled corners, vertical gradient fill,
     * fiery molten border, and bright gold chamfered corner accents.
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

        // Diagonal 45-degree glowing corner bevels
        for (int i = 0; i <= c; i++) {
            int col = (i == 0 || i == c) ? cornerAccent : lerpColor(borderColor, cornerAccent, 0.65f);
            // Top-left
            context.fill(x + c - i, y + i, x + c - i + 1, y + i + 1, col);
            // Top-right
            context.fill(x + width - 1 - c + i, y + i, x + width - c + i, y + i + 1, col);
            // Bottom-left
            context.fill(x + i, y + height - 1 - c + i, x + i + 1, y + height - c + i, col);
            // Bottom-right
            context.fill(x + width - 1 - i, y + height - 1 - c + i, x + width - i, y + height - c + i, col);
        }
    }

    /**
     * Renders the signature FireClient chamfered volcanic obsidian button with glowing
     * orange-gold border, molten magma active/hover state, and animated flame-wing flares.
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
        float h = Math.max(0.0f, Math.min(1.0f, hoverProgress));
        int chamfer = height >= 20 ? 4 : (height >= 14 ? 3 : 2);

        if (disabled) {
            drawChamferedPanel(context, x, y, width, height, 0xCC160B0B, 0xCC0E0606, 0xFF4D2418, 0xFF6B3624, chamfer);
            return;
        }

        int accentCol = accent();
        int topFill;
        int bottomFill;
        int borderCol;
        int cornerCol;

        if (primary) {
            topFill = lerpColor(0xEEB81D08, 0xFFF2460C, h);
            bottomFill = lerpColor(0xEE7D0E06, 0xFFC21E06, h);
            borderCol = lerpColor(0xFFFFA826, 0xFFFFE570, h);
            cornerCol = 0xFFFFF0A8;
        } else if (danger) {
            topFill = lerpColor(0xDE220809, 0xEE5C120E, h);
            bottomFill = lerpColor(0xE8130405, 0xEE380807, h);
            borderCol = lerpColor(0xFF9C3014, 0xFFFF6D24, h);
            cornerCol = lerpColor(0xFFD97228, 0xFFFFD15C, h);
        } else {
            topFill = lerpColor(0xE6220B0A, 0xF5751C0B, h);
            bottomFill = lerpColor(0xED120505, 0xF5420E08, h);
            borderCol = lerpColor(lerpColor(0xFFB84514, accentCol, 0.35f), 0xFFFFB238, h);
            cornerCol = lerpColor(0xFFFFB347, 0xFFFFEA8A, h);
        }

        // Subtle outer ember halo when primary or hovered
        float glowStrength = primary ? (0.65f + 0.35f * h) : h;
        if (glowStrength > 0.08f && width >= 24 && height >= 14) {
            int haloAlpha = Math.round(glowStrength * (primary ? 90.0f : 65.0f));
            int haloCol = withAlpha(primary ? 0xFFFF6A00 : accentCol, haloAlpha);
            context.fill(x + chamfer, y - 1, x + width - chamfer, y, haloCol);
            context.fill(x + chamfer, y + height, x + width - chamfer, y + height + 1, haloCol);
            context.fill(x - 1, y + chamfer, x, y + height - chamfer, haloCol);
            context.fill(x + width, y + chamfer, x + width + 1, y + height - chamfer, haloCol);
        }

        drawChamferedPanel(context, x, y, width, height, topFill, bottomFill, borderCol, cornerCol, chamfer);

        // Inner top molten sheen line & bottom magma glow strip
        int innerLeft = x + chamfer + 1;
        int innerRight = x + width - chamfer - 1;
        if (innerRight > innerLeft && height >= 12) {
            int topSheenAlpha = primary ? 120 : (45 + Math.round(h * 75));
            context.fill(innerLeft, y + 1, innerRight, y + 2, withAlpha(FLAME_GOLD, topSheenAlpha));
            int botEmberAlpha = primary ? 130 : (40 + Math.round(h * 90));
            context.fill(innerLeft, y + height - 2, innerRight, y + height - 1, withAlpha(0xFFFF4D0A, botEmberAlpha));
        }

        // Stylized fiery flame wings flaring on left & right sides for primary CTA or strongly hovered wide buttons
        if ((primary || h > 0.45f) && width >= 96 && height >= 18) {
            float wingAlpha = primary ? (0.82f + 0.18f * h) : ((h - 0.45f) / 0.55f) * 0.78f;
            drawSideFlameWings(context, x, y, width, height, wingAlpha);
        }
    }

    /**
     * Draws stylized glowing fire wings flanking the left and right edges of highlighted buttons
     * matching the blazing FireClient title menu aesthetic.
     */
    public static void drawSideFlameWings(DrawContext context, int x, int y, int width, int height, float intensity) {
        if (intensity <= 0.05f) {
            return;
        }
        int midY = y + height / 2;
        float pulse = 0.85f + 0.15f * (float) Math.sin(System.currentTimeMillis() / 160.0);
        float alpha = Math.max(0.0f, Math.min(1.0f, intensity * pulse));

        int cOuter = withAlpha(0xFFFF4500, Math.round(alpha * 190.0f));
        int cMid = withAlpha(0xFFFF981A, Math.round(alpha * 225.0f));
        int cCore = withAlpha(0xFFFFE67A, Math.round(alpha * 245.0f));

        // Left & Right mirrored tapered flame wisps (upward swept tips)
        int wingLen = Math.min(14, Math.max(8, height / 2 + 2));
        for (int i = 0; i < wingLen; i++) {
            float frac = (float) i / Math.max(1, wingLen - 1);
            int halfThick = Math.max(1, Math.round((1.0f - frac) * (height * 0.28f)));
            int lift = Math.round(frac * frac * (height * 0.36f));
            int cy = midY - lift;

            int col = frac < 0.32f ? cCore : (frac < 0.68f ? cMid : cOuter);
            // Left flame wing
            int lx = x - 2 - i;
            context.fill(lx, cy - halfThick, lx + 1, cy + Math.max(1, halfThick / 2), col);
            // Right flame wing
            int rx = x + width + 1 + i;
            context.fill(rx, cy - halfThick, rx + 1, cy + Math.max(1, halfThick / 2), col);
        }

        // Secondary lower ember lick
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
     * Renders a fiery chamfered slider widget (used by both vanilla Minecraft Options and FireClient UI).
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
        double clamped = Math.max(0.0, Math.min(1.0, normalized));
        int chamfer = height >= 16 ? 3 : 2;
        int topFill = disabled ? 0xCC150B0B : (hovered ? 0xEE2B0E0B : 0xE61B0808);
        int botFill = disabled ? 0xCC0E0606 : (hovered ? 0xEE1A0706 : 0xEB100405);
        int borderCol = disabled ? 0xFF4D2418 : (hovered ? 0xFFFFA828 : 0xFF9C3A12);
        int cornerCol = disabled ? 0xFF6B3624 : (hovered ? 0xFFFFE570 : 0xFFFFB240);

        drawChamferedPanel(context, x, y, width, height, topFill, botFill, borderCol, cornerCol, chamfer);

        int innerX = x + 2;
        int innerY = y + 2;
        int innerW = Math.max(1, width - 4);
        int innerH = Math.max(1, height - 4);
        int fillW = (int) Math.round(innerW * clamped);

        if (fillW > 0 && !disabled) {
            drawHorizontalGradient(context, innerX, innerY, fillW, innerH, 0xCC9E1606, 0xE8FF6A10);
            context.fill(innerX, innerY, innerX + fillW, innerY + 1, withAlpha(FLAME_GOLD, 110));
        }

        // Handle bar
        int knobW = 6;
        int knobX = innerX + (int) Math.round((innerW - knobW) * clamped);
        int knobColor = disabled ? 0xFF6B4A3E : (hovered ? 0xFFFFE47A : 0xFFFFB038);
        context.fill(knobX, y + 1, knobX + knobW, y + height - 1, knobColor);
        context.drawBorder(knobX, y + 1, knobW, height - 2, disabled ? 0xFF3A1D16 : 0xFF7A1906);
    }

    /**
     * Renders the blazing "FIRE CLIENT" fiery title banner with flame crest & glowing aura.
     */
    public static void drawFieryTitleBanner(DrawContext context, TextRenderer textRenderer, int centerX, int centerY, float scale) {
        String left = "FIRE";
        String right = "CLIENT";
        int spaceW = textRenderer.getWidth(" ");
        int leftW = textRenderer.getWidth(left);
        int rightW = textRenderer.getWidth(right);
        int totalTextW = Math.round((leftW + spaceW + rightW) * scale);
        int textH = Math.round(textRenderer.fontHeight * scale);

        // Warm atmospheric ember halo behind wordmark
        int haloW = totalTextW + 34;
        int haloH = textH + 18;
        context.fillGradient(
                centerX - haloW / 2,
                centerY - haloH / 2,
                centerX + haloW / 2,
                centerY + haloH / 2,
                0x00FF4500,
                0x36FF3D00
        );

        // Stylized flame crest centered slightly above the gap between FIRE and CLIENT
        int crestR = Math.max(7, Math.round(8 * scale));
        int crestY = centerY - textH / 2 - Math.max(3, crestR / 2);
        drawFlameCrest(context, centerX, crestY, crestR);

        // Scaled bold FIRE (molten gold-orange) + CLIENT (forged metallic ivory-amber) with drop glow
        int startX = centerX - totalTextW / 2;
        int textY = centerY - textH / 2 + 2;

        context.getMatrices().push();
        context.getMatrices().translate(startX, textY, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        // Deep volcanic outline shadow
        context.drawText(textRenderer, left, 1, 1, 0xFF3D0702, false);
        context.drawText(textRenderer, left, -1, 0, 0xAA661004, false);
        context.drawText(textRenderer, right, leftW + spaceW + 1, 1, 0xFF2B0805, false);
        // Main blazing text
        context.drawTextWithShadow(textRenderer, left, 0, 0, 0xFFFFB22E);
        context.drawTextWithShadow(textRenderer, right, leftW + spaceW, 0, 0xFFFFF4E6);
        context.getMatrices().pop();

        // Blazing molten underline accent bar
        int barW = Math.max(68, totalTextW + 14);
        int barY = centerY + textH / 2 + 5;
        drawHorizontalGradient(context, centerX - barW / 2, barY, barW / 2, 2, 0x22FF3D00, 0xFFFFAA26);
        drawHorizontalGradient(context, centerX, barY, barW / 2, 2, 0xFFFFAA26, 0x22FF3D00);
    }

    /**
     * Draws a crisp multi-layered flame crest icon (red outer flame, orange mid flame, gold core).
     */
    public static void drawFlameCrest(DrawContext context, int cx, int cy, int radius) {
        int r = Math.max(5, radius);
        for (int i = 0; i < r * 2; i++) {
            float frac = (float) i / Math.max(1, r * 2 - 1);
            int y = cy + r - i;
            double curve = Math.sin(frac * Math.PI);
            int halfW = Math.max(1, (int) Math.round(curve * r * 0.72));
            int sway = (int) Math.round(Math.sin(frac * 4.2) * (r * 0.12));
            int col = frac < 0.35f ? 0xFFFFE566 : (frac < 0.72f ? 0xFFFF7A14 : 0xFFE62806);
            context.fill(cx + sway - halfW, y, cx + sway + halfW, y + 1, col);
        }
        // Inner bright golden core
        int innerR = Math.max(2, r / 2);
        for (int i = 0; i < innerR * 2; i++) {
            float frac = (float) i / Math.max(1, innerR * 2 - 1);
            int y = cy + r - 2 - i;
            int halfW = Math.max(1, (int) Math.round(Math.sin(frac * Math.PI) * innerR * 0.55));
            context.fill(cx - halfW, y, cx + halfW, y + 1, 0xFFFFF3B0);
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
        int outerRing = FLAME_GOLD;
        int flameCol = accentBright();
        int coreCol = 0xFFFFF3B0;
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
        // Sun dot
        ctx.fill(cx - 3, cy - 2, cx - 1, cy, FLAME_GOLD);
        // Mountain silhouette
        ctx.fill(cx - 3, cy + 2, cx + 4, cy + 3, color);
        ctx.fill(cx - 1, cy + 1, cx + 3, cy + 2, color);
        ctx.fill(cx + 1, cy, cx + 2, cy + 1, color);
    }

    public static void drawPaletteIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 5, cy - 4, 10, 8, color);
        ctx.fill(cx - 3, cy - 2, cx - 1, cy, FLAME_BRIGHT);
        ctx.fill(cx + 1, cy - 2, cx + 3, cy, FLAME_GOLD);
        ctx.fill(cx - 1, cy + 1, cx + 1, cy + 3, 0xFFFF3D2E);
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
     * Dramatic Infernal Volcanic Obsidian & Rising Molten Ember backdrop used when
     * no custom image background is active (and behind vanilla Minecraft menus).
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

            int accentCol = accent();
            if (isDark()) {
                // Deep volcanic obsidian sky to charred crimson horizon
                context.fillGradient(0, 0, width, height, 0xFF0C0204, 0xFF210706);
                // Warm molten lava horizon bloom at bottom 42%
                int glowTop = (int) (height * 0.54f);
                context.fillGradient(0, glowTop, width, height, withAlpha(accentCol, 0x00), withAlpha(0xFFFF4D08, 0x4E));
                // Intense molten floor sheen at bottom 12%
                int floorTop = (int) (height * 0.86f);
                context.fillGradient(0, floorTop, width, height, 0x00FF7B14, 0x55FF8C1A);
                // Top smoky vignette for crisp logo readability
                context.fillGradient(0, 0, width, Math.max(1, height / 4), 0xA8060102, 0x00060102);
            } else {
                context.fillGradient(0, 0, width, height, 0xFFF5ECE4, 0xFFEBDDD2);
                int glowTop = (int) (height * 0.62f);
                context.fillGradient(0, glowTop, width, height, withAlpha(accentCol, 0x00), withAlpha(accentCol, 0x26));
            }

            // Rising golden-orange molten embers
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

                int emberRgb = lerpColor(0xFFFF5A14, 0xFFFFDE6A, colorMix[i]);
                int color = withAlpha(emberRgb, alpha);
                int ix = Math.round(px[i]);
                int iy = Math.round(py[i]);
                int s = size[i];
                context.fill(ix, iy, ix + s, iy + s, color);
            }
        }
    }
}
