package com.fireclient.config;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.Module;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.setting.Setting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists all FireClient preferences, language settings, default menu view,
 * module states, favorites, custom keybinds, HUD positions, and module settings
 * to config/fireclient.json using UTF-8 Gson.
 */
public final class ConfigManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path configPath;
    private boolean loading = false;

    public ConfigManager() {
        this.configPath = FabricLoader.getInstance().getConfigDir().resolve("fireclient.json");
    }

    public Path getConfigPath() {
        return configPath;
    }

    public void load(FireClient client) {
        if (client == null || !Files.exists(configPath)) {
            return;
        }
        loading = true;
        try (BufferedReader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                return;
            }
            JsonObject root = parsed.getAsJsonObject();

            if (root.has("language") && root.get("language").isJsonPrimitive()) {
                client.getLanguageManager().setMode(
                        LanguageManager.LanguageMode.fromId(root.get("language").getAsString())
                );
            }

            if (root.has("customTitleScreen") && root.get("customTitleScreen").isJsonPrimitive()) {
                client.setCustomTitleScreenEnabledSilent(root.get("customTitleScreen").getAsBoolean());
            }

            if (root.has("defaultMenuView") && root.get("defaultMenuView").isJsonPrimitive()) {
                client.setDefaultMenuViewSilent(FireClient.DefaultMenuView.fromId(root.get("defaultMenuView").getAsString()));
            }

            if (root.has("compactGrid") && root.get("compactGrid").isJsonPrimitive()) {
                client.setCompactGridSilent(root.get("compactGrid").getAsBoolean());
            }

            if (root.has("menuKeybind") && root.get("menuKeybind").isJsonObject()) {
                client.setMenuKeybindSilent(readKeybind(root.getAsJsonObject("menuKeybind")));
            }

            if (root.has("modules") && root.get("modules").isJsonObject()) {
                JsonObject modulesObj = root.getAsJsonObject("modules");
                for (Module module : client.getModuleManager().getModules()) {
                    if (!modulesObj.has(module.getId()) || !modulesObj.get(module.getId()).isJsonObject()) {
                        continue;
                    }
                    JsonObject modObj = modulesObj.getAsJsonObject(module.getId());
                    if (modObj.has("enabled") && modObj.get("enabled").isJsonPrimitive()) {
                        module.setEnabledSilent(modObj.get("enabled").getAsBoolean());
                    }
                    if (modObj.has("favorite") && modObj.get("favorite").isJsonPrimitive()) {
                        module.setFavoriteSilent(modObj.get("favorite").getAsBoolean());
                    }
                    if (modObj.has("keybind") && modObj.get("keybind").isJsonObject()) {
                        module.setKeybindSilent(readKeybind(modObj.getAsJsonObject("keybind")));
                    }
                    if (module instanceof HudModule hudModule && modObj.has("hud") && modObj.get("hud").isJsonObject()) {
                        JsonObject hudObj = modObj.getAsJsonObject("hud");
                        double hx = hudObj.has("x") ? hudObj.get("x").getAsDouble() : hudModule.getHudXRatio();
                        double hy = hudObj.has("y") ? hudObj.get("y").getAsDouble() : hudModule.getHudYRatio();
                        hudModule.setHudPositionSilent(hx, hy);
                    }
                    if (modObj.has("settings") && modObj.get("settings").isJsonObject()) {
                        JsonObject settingsObj = modObj.getAsJsonObject("settings");
                        for (Setting<?> setting : module.getSettings()) {
                            if (!settingsObj.has(setting.getKey())) {
                                continue;
                            }
                            JsonElement el = settingsObj.get(setting.getKey());
                            if (setting instanceof BooleanSetting boolSetting && el.isJsonPrimitive()) {
                                boolSetting.setValueSilent(el.getAsBoolean());
                            } else if (setting instanceof NumberSetting numSetting && el.isJsonPrimitive()) {
                                numSetting.setValueSilent(el.getAsDouble());
                            } else if (setting instanceof ModeSetting modeSetting && el.isJsonPrimitive()) {
                                modeSetting.setValueSilent(el.getAsString());
                            } else if (setting instanceof ColorSetting colorSetting && el.isJsonObject()) {
                                JsonObject c = el.getAsJsonObject();
                                int r = c.has("r") ? c.get("r").getAsInt() : colorSetting.getRed();
                                int g = c.has("g") ? c.get("g").getAsInt() : colorSetting.getGreen();
                                int b = c.has("b") ? c.get("b").getAsInt() : colorSetting.getBlue();
                                int a = c.has("a") ? c.get("a").getAsInt() : colorSetting.getAlpha();
                                colorSetting.setRgbaSilent(r, g, b, a);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load FireClient configuration from {}", configPath, e);
        } finally {
            loading = false;
        }
    }

    public void save(FireClient client) {
        if (client == null || loading) {
            return;
        }
        try {
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            JsonObject root = new JsonObject();
            root.addProperty("language", client.getLanguageManager().getMode().getId());
            root.addProperty("customTitleScreen", client.isCustomTitleScreenEnabled());
            root.addProperty("defaultMenuView", client.getDefaultMenuView().getId());
            root.addProperty("compactGrid", client.isCompactGrid());
            root.add("menuKeybind", writeKeybind(client.getMenuKeybind()));

            JsonObject modulesObj = new JsonObject();
            for (Module module : client.getModuleManager().getModules()) {
                JsonObject modObj = new JsonObject();
                modObj.addProperty("enabled", module.isEnabled());
                modObj.addProperty("favorite", module.isFavorite());
                modObj.add("keybind", writeKeybind(module.getKeybind()));

                if (module instanceof HudModule hudModule) {
                    JsonObject hudObj = new JsonObject();
                    hudObj.addProperty("x", Math.round(hudModule.getHudXRatio() * 10000.0) / 10000.0);
                    hudObj.addProperty("y", Math.round(hudModule.getHudYRatio() * 10000.0) / 10000.0);
                    modObj.add("hud", hudObj);
                }

                JsonObject settingsObj = new JsonObject();
                for (Setting<?> setting : module.getSettings()) {
                    if (setting instanceof BooleanSetting boolSetting) {
                        settingsObj.addProperty(setting.getKey(), boolSetting.getValue());
                    } else if (setting instanceof NumberSetting numSetting) {
                        settingsObj.addProperty(setting.getKey(), numSetting.getValue());
                    } else if (setting instanceof ModeSetting modeSetting) {
                        settingsObj.addProperty(setting.getKey(), modeSetting.getValue());
                    } else if (setting instanceof ColorSetting colorSetting) {
                        JsonObject colorObj = new JsonObject();
                        colorObj.addProperty("r", colorSetting.getRed());
                        colorObj.addProperty("g", colorSetting.getGreen());
                        colorObj.addProperty("b", colorSetting.getBlue());
                        colorObj.addProperty("a", colorSetting.getAlpha());
                        settingsObj.add(setting.getKey(), colorObj);
                    }
                }
                modObj.add("settings", settingsObj);
                modulesObj.add(module.getId(), modObj);
            }
            root.add("modules", modulesObj);

            try (BufferedWriter writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to save FireClient configuration to {}", configPath, e);
        }
    }

    private JsonObject writeKeybind(Keybind keybind) {
        JsonObject obj = new JsonObject();
        Keybind safe = keybind != null ? keybind : Keybind.none();
        obj.addProperty("code", safe.getCode());
        obj.addProperty("mouse", safe.isMouse());
        return obj;
    }

    private Keybind readKeybind(JsonObject obj) {
        int code = obj.has("code") ? obj.get("code").getAsInt() : Keybind.UNBOUND_CODE;
        boolean mouse = obj.has("mouse") && obj.get("mouse").getAsBoolean();
        if (code == Keybind.UNBOUND_CODE) {
            return Keybind.none();
        }
        return mouse ? Keybind.ofMouse(code) : Keybind.ofKey(code);
    }
}
