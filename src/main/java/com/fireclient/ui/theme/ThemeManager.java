package com.fireclient.ui.theme;

import com.fireclient.FireClient;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

/**
 * Centralized theme manager for FireClient.
 * Provides high-contrast built-in presets, custom RGB/Hex colors, optional
 * animated Chroma accent, panel opacity control, luminance-aware contrast text,
 * and optional HUD accent synchronization.
 *
 * All ARGB colors returned by this class strictly include full alpha bits (0xAARRGGBB).
 */
public final class ThemeManager {

    private static final ThemeManager INSTANCE = new ThemeManager();

    public static final int STATUS_ERROR = 0xFFEF4444;
    public static final int STATUS_WARNING = 0xFFF59E0B;
    public static final int STATUS_SUCCESS = 0xFF22C55E;

    public static final int DARK_TEXT_ON_LIGHT = 0xFF0B0D12;
    public static final int LIGHT_TEXT_ON_DARK = 0xFFF8FAFC;

    public static final float MIN_PANEL_OPACITY = 0.55f;
    public static final float MAX_PANEL_OPACITY = 1.00f;
    public static final float DEFAULT_PANEL_OPACITY = 0.94f;

    public static final float MIN_CHROMA_SPEED = 0.25f;
    public static final float MAX_CHROMA_SPEED = 3.00f;
    public static final float DEFAULT_CHROMA_SPEED = 1.00f;

    public enum ThemePreset {
        FIRE_RED(
                "fire_red",
                "fireclient.theme.preset.fire_red",
                0x0B0D12,
                0x141821,
                0x2A2E3B,
                0xEF4444
        ),
        OBSIDIAN_PURPLE(
                "obsidian_purple",
                "fireclient.theme.preset.obsidian_purple",
                0x0B0714,
                0x161026,
                0x2D1F4D,
                0xA855F7
        ),
        MIDNIGHT_BLUE(
                "midnight_blue",
                "fireclient.theme.preset.midnight_blue",
                0x070D19,
                0x101A2E,
                0x1E3254,
                0x38BDF8
        ),
        EMERALD_DARK(
                "emerald_dark",
                "fireclient.theme.preset.emerald_dark",
                0x07120E,
                0x0F211B,
                0x1B3B30,
                0x10B981
        ),
        SAKURA_DARK(
                "sakura_dark",
                "fireclient.theme.preset.sakura_dark",
                0x120A10,
                0x1F131C,
                0x3D2236,
                0xF472B6
        ),
        AMBER_GOLD(
                "amber_gold",
                "fireclient.theme.preset.amber_gold",
                0x0D0B07,
                0x1A160E,
                0x362D1A,
                0xF59E0B
        ),
        MONO_OLED(
                "mono_oled",
                "fireclient.theme.preset.mono_oled",
                0x000000,
                0x111111,
                0x2A2A2A,
                0xF8FAFC
        ),
        CUSTOM(
                "custom",
                "fireclient.theme.preset.custom",
                0x0B0D12,
                0x141821,
                0x2A2E3B,
                0x8B5CF6
        );

        private final String id;
        private final String translationKey;
        private final int windowBgRgb;
        private final int cardBgRgb;
        private final int borderRgb;
        private final int accentRgb;

        ThemePreset(String id, String translationKey, int windowBgRgb, int cardBgRgb, int borderRgb, int accentRgb) {
            this.id = id;
            this.translationKey = translationKey;
            this.windowBgRgb = windowBgRgb & 0xFFFFFF;
            this.cardBgRgb = cardBgRgb & 0xFFFFFF;
            this.borderRgb = borderRgb & 0xFFFFFF;
            this.accentRgb = accentRgb & 0xFFFFFF;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public int getWindowBgRgb() {
            return windowBgRgb;
        }

        public int getCardBgRgb() {
            return cardBgRgb;
        }

        public int getBorderRgb() {
            return borderRgb;
        }

        public int getAccentRgb() {
            return accentRgb;
        }

        public static ThemePreset fromId(String id) {
            if (id == null || id.isBlank()) {
                return FIRE_RED;
            }
            String norm = id.trim().toLowerCase(Locale.ROOT);
            for (ThemePreset preset : values()) {
                if (preset.id.equals(norm) || preset.name().equalsIgnoreCase(norm)) {
                    return preset;
                }
            }
            return FIRE_RED;
        }
    }

    public enum CornerStyle {
        CHAMFER("chamfer", "fireclient.theme.corner.chamfer"),
        SOFT("soft", "fireclient.theme.corner.soft"),
        SHARP("sharp", "fireclient.theme.corner.sharp"),
        OUTLINE("outline", "fireclient.theme.corner.outline");

        private final String id;
        private final String translationKey;

        CornerStyle(String id, String translationKey) {
            this.id = id;
            this.translationKey = translationKey;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public static CornerStyle fromId(String id) {
            if (id == null || id.isBlank()) {
                return CHAMFER;
            }
            String norm = id.trim().toLowerCase(Locale.ROOT);
            for (CornerStyle style : values()) {
                if (style.id.equals(norm) || style.name().equalsIgnoreCase(norm)) {
                    return style;
                }
            }
            return CHAMFER;
        }
    }

    /**
     * Immutable snapshot of the resolved theme palette (all colors in 0xAARRGGBB).
     */
    public record ThemePalette(
            int windowBg,
            int windowBgOpaque,
            int cardBg,
            int cardHoverBg,
            int controlBg,
            int controlHoverBg,
            int inputBg,
            int topbarBg,
            int border,
            int borderSubtle,
            int borderHover,
            int accent,
            int accentHover,
            int accentDeep,
            int accentSoftBg,
            int textPrimary,
            int textSecondary,
            int textMuted,
            int textOnAccent,
            int statusError,
            int statusWarning,
            int statusSuccess
    ) {
    }

    private ThemePreset preset = ThemePreset.FIRE_RED;
    private int customAccentRgb = ThemePreset.CUSTOM.getAccentRgb();
    private int customBgRgb = ThemePreset.CUSTOM.getWindowBgRgb();
    private boolean chromaAccent = false;
    private float chromaSpeed = DEFAULT_CHROMA_SPEED;
    private float panelOpacity = DEFAULT_PANEL_OPACITY;
    private boolean syncHudAccent = false;
    private CornerStyle cornerStyle = CornerStyle.CHAMFER;

    private ThemeManager() {
    }

    public static ThemeManager get() {
        return INSTANCE;
    }

    private static void saveNow() {
        FireClient fc = FireClient.getInstance();
        if (fc != null) {
            fc.saveConfig();
        }
    }

    public ThemePreset getPreset() {
        return preset;
    }

    public void setPreset(ThemePreset preset) {
        setPresetSilent(preset);
        saveNow();
    }

    public void setPresetSilent(ThemePreset preset) {
        this.preset = preset == null ? ThemePreset.FIRE_RED : preset;
    }

    public void selectPreset(ThemePreset preset) {
        setPreset(preset);
    }

    public int getCustomAccentRgb() {
        return customAccentRgb;
    }

    public void setCustomAccentRgb(int rgb) {
        setCustomAccentRgbSilent(rgb);
        saveNow();
    }

    public void setCustomAccentRgbSilent(int rgb) {
        this.customAccentRgb = rgb & 0xFFFFFF;
    }

    public int getCustomBgRgb() {
        return customBgRgb;
    }

    public void setCustomBgRgb(int rgb) {
        setCustomBgRgbSilent(rgb);
        saveNow();
    }

    public void setCustomBgRgbSilent(int rgb) {
        this.customBgRgb = rgb & 0xFFFFFF;
    }

    public boolean isChromaAccent() {
        return chromaAccent;
    }

    public void setChromaAccent(boolean chromaAccent) {
        setChromaAccentSilent(chromaAccent);
        saveNow();
    }

    public void setChromaAccentSilent(boolean chromaAccent) {
        this.chromaAccent = chromaAccent;
    }

    public float getChromaSpeed() {
        return chromaSpeed;
    }

    public void setChromaSpeed(float chromaSpeed) {
        setChromaSpeedSilent(chromaSpeed);
        saveNow();
    }

    public void setChromaSpeedSilent(float chromaSpeed) {
        this.chromaSpeed = MathHelper.clamp(chromaSpeed, MIN_CHROMA_SPEED, MAX_CHROMA_SPEED);
    }

    public float getPanelOpacity() {
        return panelOpacity;
    }

    public void setPanelOpacity(float panelOpacity) {
        setPanelOpacitySilent(panelOpacity);
        saveNow();
    }

    public void setPanelOpacitySilent(float panelOpacity) {
        this.panelOpacity = MathHelper.clamp(panelOpacity, MIN_PANEL_OPACITY, MAX_PANEL_OPACITY);
    }

    public boolean isSyncHudAccent() {
        return syncHudAccent;
    }

    public void setSyncHudAccent(boolean syncHudAccent) {
        setSyncHudAccentSilent(syncHudAccent);
        saveNow();
    }

    public void setSyncHudAccentSilent(boolean syncHudAccent) {
        this.syncHudAccent = syncHudAccent;
    }

    public CornerStyle getCornerStyle() {
        return cornerStyle;
    }

    public void setCornerStyle(CornerStyle cornerStyle) {
        setCornerStyleSilent(cornerStyle);
        saveNow();
    }

    public void setCornerStyleSilent(CornerStyle cornerStyle) {
        this.cornerStyle = cornerStyle == null ? CornerStyle.CHAMFER : cornerStyle;
    }

    public void cycleCornerStyle() {
        CornerStyle[] all = CornerStyle.values();
        int next = (this.cornerStyle.ordinal() + 1) % all.length;
        setCornerStyle(all[next]);
    }

    public boolean isDarkMode() {
        return !isLightBackground();
    }

    public void resetDefaults() {
        this.preset = ThemePreset.FIRE_RED;
        this.customAccentRgb = ThemePreset.CUSTOM.getAccentRgb();
        this.customBgRgb = ThemePreset.CUSTOM.getWindowBgRgb();
        this.chromaAccent = false;
        this.chromaSpeed = DEFAULT_CHROMA_SPEED;
        this.panelOpacity = DEFAULT_PANEL_OPACITY;
        this.syncHudAccent = false;
        this.cornerStyle = CornerStyle.CHAMFER;
        saveNow();
    }

    // -------------------------------------------------------------------------
    // Dynamic Color Resolution (guaranteed 0xAARRGGBB)
    // -------------------------------------------------------------------------

    public int getEffectiveBgRgb() {
        return preset == ThemePreset.CUSTOM ? customBgRgb : preset.getWindowBgRgb();
    }

    public int getEffectiveCardRgb() {
        if (preset != ThemePreset.CUSTOM) {
            return preset.getCardBgRgb();
        }
        int bg = customBgRgb;
        return isLightBackground() ? adjustBrightness(bg, -0.055f) : adjustBrightness(bg, 0.065f);
    }

    public int getEffectiveBorderRgb() {
        if (preset != ThemePreset.CUSTOM) {
            return preset.getBorderRgb();
        }
        int bg = customBgRgb;
        int baseBorder = isLightBackground() ? adjustBrightness(bg, -0.18f) : adjustBrightness(bg, 0.16f);
        return blendRgb(baseBorder, getEffectiveAccentRgb(), 0.16f);
    }

    public int getEffectiveAccentRgb() {
        if (chromaAccent) {
            double cycleSeconds = 6.0 / Math.max(0.25, chromaSpeed);
            double t = (System.currentTimeMillis() % (long) (cycleSeconds * 1000.0)) / (cycleSeconds * 1000.0);
            return hsvToRgb((float) t, 0.82f, 0.96f);
        }
        return preset == ThemePreset.CUSTOM ? customAccentRgb : preset.getAccentRgb();
    }

    public boolean isLightBackground() {
        return perceivedLuminance(getEffectiveBgRgb()) >= 155.0;
    }

    public int windowBg() {
        int alpha = MathHelper.clamp(Math.round(panelOpacity * 255.0f), 140, 255);
        return withAlpha(getEffectiveBgRgb(), alpha);
    }

    public int windowBgOpaque() {
        return 0xFF000000 | getEffectiveBgRgb();
    }

    public int cardBg() {
        int alpha = MathHelper.clamp(Math.round((0.80f + panelOpacity * 0.20f) * 255.0f), 185, 255);
        return withAlpha(getEffectiveCardRgb(), alpha);
    }

    public int cardHoverBg() {
        int card = getEffectiveCardRgb();
        int shifted = isLightBackground()
                ? adjustBrightness(card, -0.05f)
                : adjustBrightness(card, 0.06f);
        int tinted = blendRgb(shifted, getEffectiveAccentRgb(), 0.10f);
        int alpha = MathHelper.clamp(Math.round((0.86f + panelOpacity * 0.14f) * 255.0f), 205, 255);
        return withAlpha(tinted, alpha);
    }

    public int controlBg() {
        int card = getEffectiveCardRgb();
        int shifted = isLightBackground()
                ? adjustBrightness(card, -0.04f)
                : adjustBrightness(card, 0.045f);
        return withAlpha(shifted, 240);
    }

    public int controlHoverBg() {
        int base = controlBg() & 0xFFFFFF;
        int shifted = isLightBackground()
                ? adjustBrightness(base, -0.06f)
                : adjustBrightness(base, 0.075f);
        return withAlpha(blendRgb(shifted, getEffectiveAccentRgb(), 0.12f), 248);
    }

    public int inputBg() {
        int bg = getEffectiveBgRgb();
        int shifted = isLightBackground()
                ? adjustBrightness(bg, 0.05f)
                : adjustBrightness(bg, -0.03f);
        return withAlpha(shifted, 242);
    }

    public int topbarBg() {
        int bg = getEffectiveBgRgb();
        int shifted = isLightBackground()
                ? adjustBrightness(bg, -0.03f)
                : adjustBrightness(bg, 0.03f);
        int alpha = MathHelper.clamp(Math.round(panelOpacity * 255.0f), 170, 255);
        return withAlpha(shifted, alpha);
    }

    public int border() {
        return 0xFF000000 | getEffectiveBorderRgb();
    }

    public int borderSubtle() {
        int blended = blendRgb(getEffectiveBgRgb(), getEffectiveBorderRgb(), 0.65f);
        return withAlpha(blended, 215);
    }

    public int borderHover() {
        int blended = blendRgb(getEffectiveBorderRgb(), getEffectiveAccentRgb(), 0.62f);
        return 0xFF000000 | blended;
    }

    public int accent() {
        return 0xFF000000 | getEffectiveAccentRgb();
    }

    public int accentHover() {
        int rgb = getEffectiveAccentRgb();
        boolean brightAccent = perceivedLuminance(rgb) >= 210.0;
        int hovered = brightAccent ? adjustBrightness(rgb, -0.10f) : adjustBrightness(rgb, 0.12f);
        return 0xFF000000 | hovered;
    }

    public int accentDeep() {
        int rgb = getEffectiveAccentRgb();
        boolean brightAccent = perceivedLuminance(rgb) >= 210.0;
        int deep = brightAccent ? adjustBrightness(rgb, -0.22f) : adjustBrightness(rgb, -0.30f);
        return 0xFF000000 | deep;
    }

    public int accentSoftBg() {
        int base = blendRgb(getEffectiveCardRgb(), getEffectiveAccentRgb(), isLightBackground() ? 0.18f : 0.22f);
        return withAlpha(base, 232);
    }

    public int textPrimary() {
        return isLightBackground() ? 0xFF0F172A : 0xFFF8FAFC;
    }

    public int textSecondary() {
        return isLightBackground() ? 0xFF334155 : 0xFFCBD5E1;
    }

    public int textMuted() {
        return isLightBackground() ? 0xFF64748B : 0xFF94A3B8;
    }

    /**
     * Returns high-contrast foreground text color for labels drawn on top of {@link #accent()}.
     */
    public int textOnAccent() {
        return contrastTextFor(getEffectiveAccentRgb());
    }

    public int statusError() {
        return STATUS_ERROR;
    }

    public int statusWarning() {
        return STATUS_WARNING;
    }

    public int statusSuccess() {
        return STATUS_SUCCESS;
    }

    public ThemePalette getPalette() {
        return new ThemePalette(
                windowBg(),
                windowBgOpaque(),
                cardBg(),
                cardHoverBg(),
                controlBg(),
                controlHoverBg(),
                inputBg(),
                topbarBg(),
                border(),
                borderSubtle(),
                borderHover(),
                accent(),
                accentHover(),
                accentDeep(),
                accentSoftBg(),
                textPrimary(),
                textSecondary(),
                textMuted(),
                textOnAccent(),
                STATUS_ERROR,
                STATUS_WARNING,
                STATUS_SUCCESS
        );
    }

    // -------------------------------------------------------------------------
    // Color Math & Hex Helpers
    // -------------------------------------------------------------------------

    public static int withAlpha(int argbOrRgb, int alpha) {
        int a = MathHelper.clamp(alpha, 0, 255);
        return (a << 24) | (argbOrRgb & 0xFFFFFF);
    }

    public static double perceivedLuminance(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return 0.299 * r + 0.587 * g + 0.114 * b;
    }

    public static int contrastTextFor(int rgb) {
        return perceivedLuminance(rgb) >= 165.0 ? DARK_TEXT_ON_LIGHT : LIGHT_TEXT_ON_DARK;
    }

    public static int blendRgb(int rgbA, int rgbB, float t) {
        float k = MathHelper.clamp(t, 0.0f, 1.0f);
        int rA = (rgbA >> 16) & 0xFF;
        int gA = (rgbA >> 8) & 0xFF;
        int bA = rgbA & 0xFF;

        int rB = (rgbB >> 16) & 0xFF;
        int gB = (rgbB >> 8) & 0xFF;
        int bB = rgbB & 0xFF;

        int r = MathHelper.clamp(Math.round(rA + (rB - rA) * k), 0, 255);
        int g = MathHelper.clamp(Math.round(gA + (gB - gA) * k), 0, 255);
        int b = MathHelper.clamp(Math.round(bA + (bB - bA) * k), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    public static int adjustBrightness(int rgb, float delta) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int shift = Math.round(delta * 255.0f);
        int nr = MathHelper.clamp(r + shift, 0, 255);
        int ng = MathHelper.clamp(g + shift, 0, 255);
        int nb = MathHelper.clamp(b + shift, 0, 255);
        return (nr << 16) | (ng << 8) | nb;
    }

    public static int hsvToRgb(float hue, float saturation, float value) {
        float h = ((hue % 1.0f) + 1.0f) % 1.0f;
        float s = MathHelper.clamp(saturation, 0.0f, 1.0f);
        float v = MathHelper.clamp(value, 0.0f, 1.0f);

        int sector = (int) Math.floor(h * 6.0f) % 6;
        float f = h * 6.0f - (float) Math.floor(h * 6.0f);
        float p = v * (1.0f - s);
        float q = v * (1.0f - f * s);
        float t = v * (1.0f - (1.0f - f) * s);

        float rf, gf, bf;
        switch (sector) {
            case 0 -> { rf = v; gf = t; bf = p; }
            case 1 -> { rf = q; gf = v; bf = p; }
            case 2 -> { rf = p; gf = v; bf = t; }
            case 3 -> { rf = p; gf = q; bf = v; }
            case 4 -> { rf = t; gf = p; bf = v; }
            default -> { rf = v; gf = p; bf = q; }
        }

        int r = MathHelper.clamp(Math.round(rf * 255.0f), 0, 255);
        int g = MathHelper.clamp(Math.round(gf * 255.0f), 0, 255);
        int b = MathHelper.clamp(Math.round(bf * 255.0f), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Parses a 6-digit hex RGB string with or without leading '#' (e.g. "#8B5CF6" or "8B5CF6").
     * Returns -1 if invalid.
     */
    public static int parseHexRgb(String raw) {
        if (raw == null) {
            return -1;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("#")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.length() != 6) {
            return -1;
        }
        try {
            return Integer.parseInt(trimmed, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    public static String formatHexRgb(int rgb) {
        return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
    }
}
