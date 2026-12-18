package com.fireclient.setting;

/**
 * Editable single-line text setting for FireClient modules (e.g., custom AutoGG message).
 */
public final class StringSetting extends Setting<String> {

    private final int maxLength;

    public StringSetting(String key, String nameKey, String defaultValue, int maxLength) {
        super(key, nameKey, sanitize(defaultValue, Math.max(1, maxLength)));
        this.maxLength = Math.max(1, maxLength);
    }

    public int getMaxLength() {
        return maxLength;
    }

    public String getString() {
        String current = getValue();
        return current != null ? current : "";
    }

    public String getNonBlankOrDefault() {
        String current = getString().trim();
        if (!current.isEmpty()) {
            return current;
        }
        String def = getDefaultValue();
        return def != null ? def.trim() : "";
    }

    @Override
    public void setValueSilent(String newValue) {
        super.setValueSilent(sanitize(newValue, maxLength));
    }

    private static String sanitize(String raw, int maxLen) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), maxLen));
        for (int i = 0; i < raw.length() && sb.length() < maxLen; i++) {
            char c = raw.charAt(i);
            if (!Character.isISOControl(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
