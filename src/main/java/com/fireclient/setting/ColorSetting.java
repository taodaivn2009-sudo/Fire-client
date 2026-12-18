package com.fireclient.setting;

/**
 * RGBA color setting storing 0-255 channels with ARGB integer and float accessors.
 */
public final class ColorSetting extends Setting<Integer> {

    private final int defaultR;
    private final int defaultG;
    private final int defaultB;
    private final int defaultA;

    private int red;
    private int green;
    private int blue;
    private int alpha;

    public ColorSetting(String key, String nameKey, int r, int g, int b, int a) {
        super(key, nameKey, packArgb(r, g, b, a));
        this.defaultR = clamp(r);
        this.defaultG = clamp(g);
        this.defaultB = clamp(b);
        this.defaultA = clamp(a);
        this.red = this.defaultR;
        this.green = this.defaultG;
        this.blue = this.defaultB;
        this.alpha = this.defaultA;
    }

    public static int packArgb(int r, int g, int b, int a) {
        return ((clamp(a) & 0xFF) << 24)
                | ((clamp(r) & 0xFF) << 16)
                | ((clamp(g) & 0xFF) << 8)
                | (clamp(b) & 0xFF);
    }

    private static int clamp(int channel) {
        return Math.max(0, Math.min(255, channel));
    }

    public int getRed() {
        return red;
    }

    public int getGreen() {
        return green;
    }

    public int getBlue() {
        return blue;
    }

    public int getAlpha() {
        return alpha;
    }

    public float getRedFloat() {
        return red / 255.0f;
    }

    public float getGreenFloat() {
        return green / 255.0f;
    }

    public float getBlueFloat() {
        return blue / 255.0f;
    }

    public float getAlphaFloat() {
        return alpha / 255.0f;
    }

    public int getArgb() {
        return packArgb(red, green, blue, alpha);
    }

    public String getHexString() {
        return String.format("#%02X%02X%02X", red, green, blue);
    }

    public void setRed(int r) {
        setRgba(r, green, blue, alpha);
    }

    public void setGreen(int g) {
        setRgba(red, g, blue, alpha);
    }

    public void setBlue(int b) {
        setRgba(red, green, b, alpha);
    }

    public void setAlpha(int a) {
        setRgba(red, green, blue, a);
    }

    public void setRgba(int r, int g, int b, int a) {
        setRgbaSilent(r, g, b, a);
        notifyChanged();
    }

    public void setRgbaSilent(int r, int g, int b, int a) {
        this.red = clamp(r);
        this.green = clamp(g);
        this.blue = clamp(b);
        this.alpha = clamp(a);
        this.value = getArgb();
    }

    @Override
    public void reset() {
        setRgba(defaultR, defaultG, defaultB, defaultA);
    }
}
