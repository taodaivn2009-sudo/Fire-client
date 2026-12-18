package com.fireclient.setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Multi-choice mode selector setting with translation key support.
 */
public final class ModeSetting extends Setting<String> {

    private final List<String> modes;
    private final String modeTranslationPrefix;

    public ModeSetting(String key, String nameKey, String modeTranslationPrefix, String defaultMode, String... modes) {
        super(key, nameKey, defaultMode);
        List<String> list = new ArrayList<>();
        if (modes != null) {
            Collections.addAll(list, modes);
        }
        if (list.isEmpty()) {
            list.add(defaultMode);
        }
        this.modes = Collections.unmodifiableList(list);
        this.modeTranslationPrefix = modeTranslationPrefix;
        setValueSilent(defaultMode);
    }

    public List<String> getModes() {
        return modes;
    }

    public boolean is(String mode) {
        return value != null && value.equalsIgnoreCase(mode);
    }

    public void cycle() {
        int idx = modes.indexOf(value);
        int nextIdx = (idx + 1) % modes.size();
        setValue(modes.get(nextIdx));
    }

    public String getCurrentModeTranslationKey() {
        return modeTranslationPrefix + "." + value;
    }

    @Override
    public void setValueSilent(String newValue) {
        if (newValue != null) {
            for (String mode : modes) {
                if (mode.equalsIgnoreCase(newValue)) {
                    this.value = mode;
                    return;
                }
            }
        }
        this.value = modes.get(0);
    }
}
