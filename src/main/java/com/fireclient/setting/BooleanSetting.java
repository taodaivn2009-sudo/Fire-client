package com.fireclient.setting;

/**
 * Boolean toggle setting for FireClient modules.
 */
public final class BooleanSetting extends Setting<Boolean> {

    public BooleanSetting(String key, String nameKey, boolean defaultValue) {
        super(key, nameKey, defaultValue);
    }

    public boolean isEnabled() {
        return Boolean.TRUE.equals(value);
    }

    public void toggle() {
        setValue(!isEnabled());
    }
}
