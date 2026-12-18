package com.fireclient.i18n;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Loads FireClient UTF-8 language JSON bundles directly from mod resources so
 * switching between English, Vietnamese, and Auto updates every screen immediately
 * without reloading Minecraft resource packs.
 */
public final class LanguageManager {

    public enum LanguageMode {
        AUTO("auto", "fireclient.lang.auto"),
        EN_US("en_us", "fireclient.lang.en_us"),
        VI_VN("vi_vn", "fireclient.lang.vi_vn");

        private final String id;
        private final String translationKey;

        LanguageMode(String id, String translationKey) {
            this.id = id;
            this.translationKey = translationKey;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public LanguageMode next() {
            LanguageMode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        public static LanguageMode fromId(String id) {
            if (id == null) {
                return AUTO;
            }
            for (LanguageMode mode : values()) {
                if (mode.id.equalsIgnoreCase(id)) {
                    return mode;
                }
            }
            return AUTO;
        }
    }

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-Lang");
    private static final Gson GSON = new Gson();
    private static final Type STRING_MAP_TYPE = new TypeToken<Map<String, String>>() {}.getType();

    private final Map<String, String> enMap;
    private final Map<String, String> viMap;
    private LanguageMode mode = LanguageMode.AUTO;

    public LanguageManager() {
        this.enMap = loadBundle("assets/fireclient/lang/en_us.json");
        this.viMap = loadBundle("assets/fireclient/lang/vi_vn.json");
    }

    private Map<String, String> loadBundle(String resourcePath) {
        try (InputStream stream = LanguageManager.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                LOGGER.warn("Missing FireClient language resource: {}", resourcePath);
                return Collections.emptyMap();
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                Map<String, String> parsed = GSON.fromJson(reader, STRING_MAP_TYPE);
                return parsed != null ? new HashMap<>(parsed) : Collections.emptyMap();
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load language resource: {}", resourcePath, e);
            return Collections.emptyMap();
        }
    }

    public LanguageMode getMode() {
        return mode;
    }

    public void setMode(LanguageMode mode) {
        this.mode = mode != null ? mode : LanguageMode.AUTO;
    }

    public LanguageMode cycleMode() {
        this.mode = this.mode.next();
        return this.mode;
    }

    public String getEffectiveLanguageCode() {
        if (mode == LanguageMode.EN_US) {
            return "en_us";
        }
        if (mode == LanguageMode.VI_VN) {
            return "vi_vn";
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getLanguageManager() != null) {
            String mcLang = client.getLanguageManager().getLanguage();
            if (mcLang != null && mcLang.toLowerCase(Locale.ROOT).startsWith("vi")) {
                return "vi_vn";
            }
        }
        return "en_us";
    }

    public String tr(String key) {
        if (key == null) {
            return "";
        }
        String effective = getEffectiveLanguageCode();
        Map<String, String> active = "vi_vn".equals(effective) ? viMap : enMap;
        String value = active.get(key);
        if (value != null) {
            return value;
        }
        String fallback = enMap.get(key);
        return fallback != null ? fallback : key;
    }

    public String tr(String key, Object... args) {
        String pattern = tr(key);
        if (args == null || args.length == 0) {
            return pattern;
        }
        try {
            return String.format(pattern, args);
        } catch (Exception e) {
            return pattern;
        }
    }

    public Text text(String key) {
        return Text.literal(tr(key));
    }

    public Text text(String key, Object... args) {
        return Text.literal(tr(key, args));
    }

    public String getModeLabel() {
        return tr(mode.getTranslationKey());
    }
}
