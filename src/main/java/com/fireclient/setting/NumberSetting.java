package com.fireclient.setting;

import java.util.Locale;

/**
 * Numeric slider setting with min, max, and step clamping.
 */
public final class NumberSetting extends Setting<Double> {

    private final double min;
    private final double max;
    private final double step;
    private final boolean integerOnly;

    public NumberSetting(String key, String nameKey, double defaultValue, double min, double max, double step) {
        this(key, nameKey, defaultValue, min, max, step, step >= 1.0 && Math.floor(step) == step);
    }

    public NumberSetting(String key, String nameKey, double defaultValue, double min, double max, double step, boolean integerOnly) {
        super(key, nameKey, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step > 0.0 ? step : 0.1;
        this.integerOnly = integerOnly;
        setValueSilent(defaultValue);
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    public boolean isIntegerOnly() {
        return integerOnly;
    }

    public int getIntValue() {
        return (int) Math.round(value);
    }

    public float getFloatValue() {
        return value.floatValue();
    }

    public double getNormalized() {
        if (max <= min) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (value - min) / (max - min)));
    }

    public void setFromNormalized(double normalized) {
        double clamped = Math.max(0.0, Math.min(1.0, normalized));
        setValue(min + clamped * (max - min));
    }

    @Override
    public void setValueSilent(Double newValue) {
        if (newValue == null || Double.isNaN(newValue) || Double.isInfinite(newValue)) {
            return;
        }
        double clamped = Math.max(min, Math.min(max, newValue));
        double snapped = Math.round((clamped - min) / step) * step + min;
        snapped = Math.max(min, Math.min(max, snapped));
        this.value = integerOnly ? (double) Math.round(snapped) : Math.round(snapped * 100.0) / 100.0;
    }

    public String getFormattedValue() {
        if (integerOnly) {
            return Integer.toString(getIntValue());
        }
        if (Math.abs(value - Math.rint(value)) < 0.001) {
            return String.format(Locale.ROOT, "%.1f", value);
        }
        return String.format(Locale.ROOT, "%.2f", value).replaceAll("0$", "");
    }
}
