package com.fireclient.theme;

import com.fireclient.FireClient;

/**
 * Manages live UI theme settings for FireClient:
 * Dark/Light mode, customizable primary accent color (Infernal Flame default),
 * panel transparency, and corner/border style.
 */
public final class ThemeManager {

    public enum ThemeMode {
        DARK("dark", "fireclient.theme.mode.dark"),
        LIGHT("light", "fireclient.theme.mode.light");

        private final String id;
        private final String translationKey;

        ThemeMode(String id, String translationKey) {
            this.id = id;
            this.translationKey = translationKey;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public ThemeMode next() {
            return this == DARK ? LIGHT : DARK;
        }

        public static ThemeMode fromId(String id) {
            if ("light".equalsIgnoreCase(id)) {
                return LIGHT;
            }
            return DARK;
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

        public CornerStyle next() {
            CornerStyle[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public static CornerStyle fromId(String id) {
            if (id != null) {
                for (CornerStyle style : values()) {
                    if (style.id.equalsIgnoreCase(id)) {
                        return style;
                    }
                }
            }
            return CHAMFER;
        }
    }

    public static final int[] ACCENT_PRESETS = new int[]{
            0xFFFF5A14, // Infernal Flame Orange (Default)
            0xFFFF981A, // Molten Gold
            0xFFD92B3A, // Crimson Ember
            0xFF2B8AFF, // Cobalt Blue
            0xFF22B8CF, // Cyber Cyan
            0xFF2DB862, // Emerald Green
            0xFF9B5DE5  // Amethyst Purple
    };

    private ThemeMode mode = ThemeMode.DARK;
    private int accentRgb = 0xFF5A14;
    private float panelOpacity = 0.92f;
    private CornerStyle cornerStyle = CornerStyle.CHAMFER;

    public ThemeMode getMode() {
        return mode;
    }

    public boolean isDarkMode() {
        return mode == ThemeMode.DARK;
    }

    public void setMode(ThemeMode mode) {
        this.mode = mode != null ? mode : ThemeMode.DARK;
        save();
    }

    public void setModeSilent(ThemeMode mode) {
        this.mode = mode != null ? mode : ThemeMode.DARK;
    }

    public void toggleMode() {
        setMode(this.mode.next());
    }

    public int getAccentRgb() {
        return accentRgb & 0x00FFFFFF;
    }

    public int getAccentArgb() {
        return 0xFF000000 | (accentRgb & 0x00FFFFFF);
    }

    public int getAccentBrightArgb() {
        int r = Math.min(255, ((accentRgb >>> 16) & 0xFF) + 34);
        int g = Math.min(255, ((accentRgb >>> 8) & 0xFF) + 54);
        int b = Math.min(255, (accentRgb & 0xFF) + 26);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public int getAccentSoftBgArgb() {
        int alpha = isDarkMode() ? 0x44 : 0x30;
        return (alpha << 24) | (accentRgb & 0x00FFFFFF);
    }

    public void setAccentRgb(int rgb) {
        this.accentRgb = rgb & 0x00FFFFFF;
        save();
    }

    public void setAccentRgbSilent(int rgb) {
        this.accentRgb = rgb & 0x00FFFFFF;
    }

    public void cycleAccentPreset() {
        int current = getAccentArgb();
        int idx = 0;
        for (int i = 0; i < ACCENT_PRESETS.length; i++) {
            if (ACCENT_PRESETS[i] == current) {
                idx = (i + 1) % ACCENT_PRESETS.length;
                break;
            }
        }
        setAccentRgb(ACCENT_PRESETS[idx]);
    }

    public float getPanelOpacity() {
        return panelOpacity;
    }

    public void setPanelOpacity(float opacity) {
        setPanelOpacitySilent(opacity);
        save();
    }

    public void setPanelOpacitySilent(float opacity) {
        if (Float.isNaN(opacity) || Float.isInfinite(opacity)) {
            this.panelOpacity = 0.92f;
            return;
        }
        this.panelOpacity = Math.max(0.40f, Math.min(1.00f, Math.round(opacity * 20.0f) / 20.0f));
    }

    public CornerStyle getCornerStyle() {
        return cornerStyle;
    }

    public void setCornerStyle(CornerStyle style) {
        this.cornerStyle = style != null ? style : CornerStyle.CHAMFER;
        save();
    }

    public void setCornerStyleSilent(CornerStyle style) {
        this.cornerStyle = style != null ? style : CornerStyle.CHAMFER;
    }

    public void cycleCornerStyle() {
        setCornerStyle(this.cornerStyle.next());
    }

    public void resetDefaults() {
        this.mode = ThemeMode.DARK;
        this.accentRgb = 0xFF5A14;
        this.panelOpacity = 0.92f;
        this.cornerStyle = CornerStyle.CHAMFER;
        save();
    }

    private void save() {
        FireClient fc = FireClient.getInstance();
        if (fc != null) {
            fc.saveConfig();
        }
    }
}
