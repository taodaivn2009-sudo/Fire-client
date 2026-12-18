package com.fireclient.setting;

import java.util.Locale;

/**
 * Numeric slider setting with min, max, step clamping, and optional unit suffix.
 */
public final class NumberSetting extends Setting<Double> {

    private final double min;
    private final double max;
    private final double step;
    private final boolean integerOnly;
    private final String suffix;

    public NumberSetting(String key, String nameKey, double defaultValue, double min, double max, double step) {
        this(key, nameKey, defaultValue, min, max, step, step >= 1.0 && Math.floor(step) == step, "");
    }

    public NumberSetting(String key, String nameKey, double defaultValue, double min, double max, double step, boolean integerOnly) {
        this(key, nameKey, defaultValue, min, max, step, integerOnly, "");
    }

    public NumberSetting(String key, String nameKey, double defaultValue, double min, double max, double step, boolean integerOnly, String suffix) {
        super(key, nameKey, defaultValue);
        this.min = Math.min(min, max);
        this.max = Math.max(min, max);
        this.step = step > 0.0 ? step : 0.1;
        this.integerOnly = integerOnly;
        this.suffix = suffix != null ? suffix : "";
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

    public String getSuffix() {
        return suffix;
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
        String base;
        if (integerOnly) {
            base = Integer.toString(getIntValue());
        } else if (Math.abs(value - Math.rint(value)) < 0.001) {
            base = String.format(Locale.ROOT, "%.1f", value);
        } else {
            base = String.format(Locale.ROOT, "%.2f", value).replaceAll("0$", "");
        }
        return suffix.isEmpty() ? base : (base + suffix);
    }
}
