package com.fireclient.config;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.Module;
import com.fireclient.module.impl.AutoTextModule;
import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.setting.Setting;
import com.fireclient.setting.StringSetting;
import com.fireclient.ui.theme.ThemeManager;
import com.fireclient.ui.BackgroundManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Persists all FireClient preferences, theme settings, active profile, language,
 * module states, favorites, custom keybinds, HUD positions, and module settings
 * to config/fireclient.json using UTF-8 Gson.
 */
public final class ConfigManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-Config");
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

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
        try (BufferedReader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                return;
            }
            applyState(client, parsed.getAsJsonObject());
        } catch (Exception e) {
            LOGGER.error("Failed to load FireClient configuration from {}", configPath, e);
        }
    }

    public void applyState(FireClient client, JsonObject root) {
        if (client == null || root == null) {
            return;
        }
        loading = true;
        try {
            if (root.has("language") && root.get("language").isJsonPrimitive()) {
                client.getLanguageManager().setMode(
                        LanguageManager.LanguageMode.fromId(root.get("language").getAsString())
                );
            }

            if (root.has("customTitleScreen") && root.get("customTitleScreen").isJsonPrimitive()) {
                client.setCustomTitleScreenEnabledSilent(root.get("customTitleScreen").getAsBoolean());
            }

            if (root.has("customSplashScreen") && root.get("customSplashScreen").isJsonPrimitive()) {
                client.setCustomSplashScreenEnabledSilent(root.get("customSplashScreen").getAsBoolean());
            }

            if (root.has("styledVanillaMenus") && root.get("styledVanillaMenus").isJsonPrimitive()) {
                client.setStyledVanillaMenusEnabledSilent(root.get("styledVanillaMenus").getAsBoolean());
            }

            if (root.has("defaultMenuView") && root.get("defaultMenuView").isJsonPrimitive()) {
                client.setDefaultMenuViewSilent(FireClient.DefaultMenuView.fromId(root.get("defaultMenuView").getAsString()));
            }

            if (root.has("compactGrid") && root.get("compactGrid").isJsonPrimitive()) {
                client.setCompactGridSilent(root.get("compactGrid").getAsBoolean());
            }

            if (root.has("activeProfile") && root.get("activeProfile").isJsonPrimitive() && client.getProfileManager() != null) {
                client.getProfileManager().setActiveProfileSilent(root.get("activeProfile").getAsString());
            }

            if (root.has("menuKeybind") && root.get("menuKeybind").isJsonObject()) {
                client.setMenuKeybindSilent(readKeybind(root.getAsJsonObject("menuKeybind")));
            }

            if (root.has("theme") && root.get("theme").isJsonObject() && client.getThemeManager() != null) {
                JsonObject themeObj = root.getAsJsonObject("theme");
                ThemeManager tm = client.getThemeManager();
                boolean hasPreset = themeObj.has("preset") && themeObj.get("preset").isJsonPrimitive();
                if (hasPreset) {
                    tm.setPresetSilent(ThemeManager.ThemePreset.fromId(themeObj.get("preset").getAsString()));
                }
                if (themeObj.has("customAccentRgb") && themeObj.get("customAccentRgb").isJsonPrimitive()) {
                    tm.setCustomAccentRgbSilent(themeObj.get("customAccentRgb").getAsInt());
                } else if (!hasPreset && themeObj.has("accentRgb") && themeObj.get("accentRgb").isJsonPrimitive()) {
                    int legacyAccent = themeObj.get("accentRgb").getAsInt() & 0xFFFFFF;
                    tm.setCustomAccentRgbSilent(legacyAccent);
                    if (legacyAccent != 0xE53935 && legacyAccent != 0xEF4444 && legacyAccent != 0xE63B0E) {
                        tm.setPresetSilent(ThemeManager.ThemePreset.CUSTOM);
                    }
                }
                if (themeObj.has("customBgRgb") && themeObj.get("customBgRgb").isJsonPrimitive()) {
                    tm.setCustomBgRgbSilent(themeObj.get("customBgRgb").getAsInt());
                }
                if (themeObj.has("chromaAccent") && themeObj.get("chromaAccent").isJsonPrimitive()) {
                    tm.setChromaAccentSilent(themeObj.get("chromaAccent").getAsBoolean());
                }
                if (themeObj.has("chromaSpeed") && themeObj.get("chromaSpeed").isJsonPrimitive()) {
                    tm.setChromaSpeedSilent(themeObj.get("chromaSpeed").getAsFloat());
                }
                if (themeObj.has("panelOpacity") && themeObj.get("panelOpacity").isJsonPrimitive()) {
                    tm.setPanelOpacitySilent(themeObj.get("panelOpacity").getAsFloat());
                }
                if (themeObj.has("syncHudAccent") && themeObj.get("syncHudAccent").isJsonPrimitive()) {
                    tm.setSyncHudAccentSilent(themeObj.get("syncHudAccent").getAsBoolean());
                }
                if (themeObj.has("cornerStyle") && themeObj.get("cornerStyle").isJsonPrimitive()) {
                    tm.setCornerStyleSilent(ThemeManager.CornerStyle.fromId(themeObj.get("cornerStyle").getAsString()));
                }
            }

            if (root.has("background") && root.get("background").isJsonObject() && client.getBackgroundManager() != null) {
                JsonObject bgObj = root.getAsJsonObject("background");
                BackgroundManager bm = client.getBackgroundManager();
                if (bgObj.has("selected") && bgObj.get("selected").isJsonPrimitive()) {
                    bm.setSelectedBackgroundSilent(bgObj.get("selected").getAsString());
                }
                if (bgObj.has("dimOpacity") && bgObj.get("dimOpacity").isJsonPrimitive()) {
                    bm.setDimOpacitySilent(bgObj.get("dimOpacity").getAsFloat());
                }
                if (bgObj.has("applyToMenuScreen") && bgObj.get("applyToMenuScreen").isJsonPrimitive()) {
                    bm.setApplyToMenuScreenSilent(bgObj.get("applyToMenuScreen").getAsBoolean());
                }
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
                            } else if (setting instanceof StringSetting strSetting && el.isJsonPrimitive()) {
                                strSetting.setValueSilent(el.getAsString());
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
                    if (module instanceof CrosshairModule crosshair && modObj.has("customGrid") && modObj.get("customGrid").isJsonArray()) {
                        JsonArray gridArr = modObj.getAsJsonArray("customGrid");
                        List<String> rows = new ArrayList<>(gridArr.size());
                        for (JsonElement rowEl : gridArr) {
                            if (rowEl.isJsonPrimitive()) {
                                rows.add(rowEl.getAsString());
                            }
                        }
                        crosshair.loadCustomGridSilent(rows);
                    }
                    if (module instanceof AutoTextModule autoText && modObj.has("macros") && modObj.get("macros").isJsonArray()) {
                        JsonArray macroArr = modObj.getAsJsonArray("macros");
                        List<AutoTextModule.MacroEntry> loaded = new ArrayList<>(macroArr.size());
                        for (JsonElement macroEl : macroArr) {
                            if (!macroEl.isJsonObject()) {
                                continue;
                            }
                            JsonObject mo = macroEl.getAsJsonObject();
                            String id = mo.has("id") ? mo.get("id").getAsString() : null;
                            Keybind kb = mo.has("keybind") && mo.get("keybind").isJsonObject()
                                    ? readKeybind(mo.getAsJsonObject("keybind"))
                                    : Keybind.none();
                            String msg = mo.has("message") ? mo.get("message").getAsString() : "";
                            boolean en = !mo.has("enabled") || mo.get("enabled").getAsBoolean();
                            loaded.add(new AutoTextModule.MacroEntry(id, kb, msg, en));
                        }
                        autoText.loadMacrosSilent(loaded);
                    }
                }
            }
        } finally {
            loading = false;
        }
    }

    public JsonObject serializeState(FireClient client) {
        JsonObject root = new JsonObject();
        root.addProperty("language", client.getLanguageManager().getMode().getId());
        root.addProperty("customTitleScreen", client.isCustomTitleScreenEnabled());
        root.addProperty("customSplashScreen", client.isCustomSplashScreenEnabled());
        root.addProperty("styledVanillaMenus", client.isStyledVanillaMenusEnabled());
        root.addProperty("defaultMenuView", client.getDefaultMenuView().getId());
        root.addProperty("compactGrid", client.isCompactGrid());
        if (client.getProfileManager() != null) {
            root.addProperty("activeProfile", client.getProfileManager().getActiveProfile());
        }
        root.add("menuKeybind", writeKeybind(client.getMenuKeybind()));

        if (client.getThemeManager() != null) {
            ThemeManager tm = client.getThemeManager();
            JsonObject themeObj = new JsonObject();
            themeObj.addProperty("preset", tm.getPreset().getId());
            themeObj.addProperty("customAccentRgb", tm.getCustomAccentRgb());
            themeObj.addProperty("customBgRgb", tm.getCustomBgRgb());
            themeObj.addProperty("chromaAccent", tm.isChromaAccent());
            themeObj.addProperty("chromaSpeed", tm.getChromaSpeed());
            themeObj.addProperty("panelOpacity", tm.getPanelOpacity());
            themeObj.addProperty("syncHudAccent", tm.isSyncHudAccent());
            themeObj.addProperty("cornerStyle", tm.getCornerStyle().getId());
            root.add("theme", themeObj);
        }

        if (client.getBackgroundManager() != null) {
            BackgroundManager bm = client.getBackgroundManager();
            JsonObject bgObj = new JsonObject();
            bgObj.addProperty("selected", bm.getSelectedBackground());
            bgObj.addProperty("dimOpacity", bm.getDimOpacity());
            bgObj.addProperty("applyToMenuScreen", bm.isApplyToMenuScreen());
            root.add("background", bgObj);
        }

        JsonObject modulesObj = new JsonObject();
        for (Module module : client.getModuleManager().getModules()) {
            JsonObject modObj = new JsonObject();
            modObj.addProperty("enabled", module.isConfiguredEnabled());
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
                } else if (setting instanceof StringSetting strSetting) {
                    settingsObj.addProperty(setting.getKey(), strSetting.getString());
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
            if (module instanceof CrosshairModule crosshair) {
                JsonArray gridArr = new JsonArray();
                for (String row : crosshair.serializeCustomGrid()) {
                    gridArr.add(row);
                }
                modObj.add("customGrid", gridArr);
            }
            if (module instanceof AutoTextModule autoText) {
                JsonArray macroArr = new JsonArray();
                for (AutoTextModule.MacroEntry entry : autoText.getMacros()) {
                    JsonObject mo = new JsonObject();
                    mo.addProperty("id", entry.getId());
                    mo.add("keybind", writeKeybind(entry.getKeybind()));
                    mo.addProperty("message", entry.getMessage());
                    mo.addProperty("enabled", entry.isEnabled());
                    macroArr.add(mo);
                }
                modObj.add("macros", macroArr);
            }
            modulesObj.add(module.getId(), modObj);
        }
        root.add("modules", modulesObj);
        return root;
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
            JsonObject root = serializeState(client);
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
