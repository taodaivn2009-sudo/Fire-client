package com.fireclient.setting;

import com.fireclient.FireClient;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Base generic setting class for FireClient modules.
 */
public abstract class Setting<T> {

    private final String key;
    private final String nameKey;
    private final T defaultValue;
    protected T value;
    private BooleanSupplier visibility = () -> true;

    protected Setting(String key, String nameKey, T defaultValue) {
        this.key = Objects.requireNonNull(key, "key");
        this.nameKey = Objects.requireNonNull(nameKey, "nameKey");
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getKey() {
        return key;
    }

    public String getNameKey() {
        return nameKey;
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public T getValue() {
        return value;
    }

    public void setValue(T newValue) {
        setValueSilent(newValue);
        notifyChanged();
    }

    public void setValueSilent(T newValue) {
        this.value = newValue;
    }

    public void reset() {
        setValue(defaultValue);
    }

    public Setting<T> visibleWhen(BooleanSupplier supplier) {
        this.visibility = supplier != null ? supplier : () -> true;
        return this;
    }

    public boolean isVisible() {
        return visibility.getAsBoolean();
    }

    protected void notifyChanged() {
        FireClient client = FireClient.getInstance();
        if (client != null) {
            client.saveConfig();
        }
    }
}
