package com.fireclient.profile;

import com.fireclient.FireClient;
import com.fireclient.config.ConfigManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Manages multiple named configuration profiles (including built-in Default, PvP, and Survival presets),
 * quick switching, custom profile creation/deletion, clipboard JSON import/export, and auto-saving.
 */
public final class ProfileManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-Profiles");

    public static final String PROFILE_DEFAULT = "default";
    public static final String PROFILE_PVP = "pvp";
    public static final String PROFILE_SURVIVAL = "survival";

    private static final Set<String> BUILTIN_PROFILES = Set.of(PROFILE_DEFAULT, PROFILE_PVP, PROFILE_SURVIVAL);

    private final Path profilesDir;
    private String activeProfile = PROFILE_DEFAULT;
    private String lastStatusMessageKey = "";
    private long lastStatusTimeMs = 0L;

    public ProfileManager() {
        this.profilesDir = FabricLoader.getInstance().getConfigDir().resolve("fireclient").resolve("profiles");
    }

    public String getActiveProfile() {
        return activeProfile;
    }

    public void setActiveProfileSilent(String name) {
        String safe = sanitizeName(name);
        this.activeProfile = safe.isEmpty() ? PROFILE_DEFAULT : safe;
    }

    public boolean isBuiltIn(String name) {
        return name != null && BUILTIN_PROFILES.contains(name.toLowerCase(Locale.ROOT));
    }

    public String getLastStatusMessageKey() {
        if (System.currentTimeMillis() - lastStatusTimeMs > 4500L) {
            return "";
        }
        return lastStatusMessageKey;
    }

    private void setStatus(String key) {
        this.lastStatusMessageKey = key != null ? key : "";
        this.lastStatusTimeMs = System.currentTimeMillis();
    }

    public void ensureDefaultProfiles(FireClient client) {
        try {
            Files.createDirectories(profilesDir);
            if (!Files.exists(getProfilePath(PROFILE_DEFAULT))) {
                saveProfileSnapshot(PROFILE_DEFAULT, client.getConfigManager().serializeState(client));
            }
            if (!Files.exists(getProfilePath(PROFILE_PVP))) {
                saveProfileSnapshot(PROFILE_PVP, buildPreset(client, true));
            }
            if (!Files.exists(getProfilePath(PROFILE_SURVIVAL))) {
                saveProfileSnapshot(PROFILE_SURVIVAL, buildPreset(client, false));
            }
        } catch (Exception e) {
            LOGGER.error("Failed to initialize default FireClient profiles", e);
        }
    }

    public List<String> listProfiles() {
        Set<String> names = new LinkedHashSet<>();
        names.add(PROFILE_DEFAULT);
        names.add(PROFILE_PVP);
        names.add(PROFILE_SURVIVAL);
        try {
            if (Files.isDirectory(profilesDir)) {
                try (Stream<Path> stream = Files.list(profilesDir)) {
                    List<String> custom = new ArrayList<>();
                    stream.filter(p -> p.getFileName().toString().endsWith(".json"))
                            .forEach(p -> {
                                String fn = p.getFileName().toString();
                                String base = fn.substring(0, fn.length() - 5);
                                if (!base.isBlank() && !BUILTIN_PROFILES.contains(base.toLowerCase(Locale.ROOT))) {
                                    custom.add(base);
                                }
                            });
                    Collections.sort(custom, String.CASE_INSENSITIVE_ORDER);
                    names.addAll(custom);
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to list profiles in {}", profilesDir, e);
        }
        return new ArrayList<>(names);
    }

    public boolean saveCurrentProfile(FireClient client) {
        return saveProfileAs(client, activeProfile);
    }

    public boolean saveProfileAs(FireClient client, String rawName) {
        if (client == null) {
            return false;
        }
        String name = sanitizeName(rawName);
        if (name.isEmpty()) {
            setStatus("fireclient.profile.status.invalid_name");
            return false;
        }
        try {
            JsonObject snapshot = client.getConfigManager().serializeState(client);
            saveProfileSnapshot(name, snapshot);
            this.activeProfile = name;
            client.saveConfig();
            setStatus("fireclient.profile.status.saved");
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to save profile {}", name, e);
            setStatus("fireclient.profile.status.error");
            return false;
        }
    }

    public boolean switchProfile(FireClient client, String rawName) {
        if (client == null) {
            return false;
        }
        String name = sanitizeName(rawName);
        if (name.isEmpty()) {
            return false;
        }
        // Auto-save current profile before switching so user edits are never lost
        try {
            saveProfileSnapshot(activeProfile, client.getConfigManager().serializeState(client));
        } catch (Exception ignored) {
        }

        Path path = getProfilePath(name);
        if (!Files.exists(path)) {
            ensureDefaultProfiles(client);
        }
        if (!Files.exists(path)) {
            setStatus("fireclient.profile.status.not_found");
            return false;
        }

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                setStatus("fireclient.profile.status.invalid_json");
                return false;
            }
            this.activeProfile = name;
            client.getConfigManager().applyState(client, parsed.getAsJsonObject());
            client.saveConfig();
            setStatus("fireclient.profile.status.loaded");
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to switch to profile {}", name, e);
            setStatus("fireclient.profile.status.error");
            return false;
        }
    }

    public boolean createCustomProfile(FireClient client, String rawName) {
        String name = sanitizeName(rawName);
        if (name.isEmpty() || isBuiltIn(name)) {
            name = generateNextCustomName();
        }
        return saveProfileAs(client, name);
    }

    public boolean deleteProfile(FireClient client, String rawName) {
        String name = sanitizeName(rawName);
        if (name.isEmpty() || isBuiltIn(name)) {
            setStatus("fireclient.profile.status.cannot_delete_builtin");
            return false;
        }
        try {
            Files.deleteIfExists(getProfilePath(name));
            if (activeProfile.equalsIgnoreCase(name)) {
                switchProfile(client, PROFILE_DEFAULT);
            }
            setStatus("fireclient.profile.status.deleted");
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to delete profile {}", name, e);
            setStatus("fireclient.profile.status.error");
            return false;
        }
    }

    public boolean exportActiveToClipboard(FireClient client) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (client == null || mc == null || mc.keyboard == null) {
            return false;
        }
        try {
            JsonObject state = client.getConfigManager().serializeState(client);
            state.addProperty("profileName", activeProfile);
            String json = ConfigManager.GSON.toJson(state);
            mc.keyboard.setClipboard(json);
            setStatus("fireclient.profile.status.exported");
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to export profile to clipboard", e);
            setStatus("fireclient.profile.status.error");
            return false;
        }
    }

    public boolean importFromClipboard(FireClient client) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (client == null || mc == null || mc.keyboard == null) {
            return false;
        }
        try {
            String clip = mc.keyboard.getClipboard();
            if (clip == null || clip.isBlank()) {
                setStatus("fireclient.profile.status.invalid_json");
                return false;
            }
            JsonElement parsed = JsonParser.parseString(clip.trim());
            if (!parsed.isJsonObject()) {
                setStatus("fireclient.profile.status.invalid_json");
                return false;
            }
            JsonObject obj = parsed.getAsJsonObject();
            if (!obj.has("modules") || !obj.get("modules").isJsonObject()) {
                setStatus("fireclient.profile.status.invalid_json");
                return false;
            }
            client.getConfigManager().applyState(client, obj);
            saveProfileSnapshot(activeProfile, client.getConfigManager().serializeState(client));
            client.saveConfig();
            setStatus("fireclient.profile.status.imported");
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to import profile JSON from clipboard", e);
            setStatus("fireclient.profile.status.invalid_json");
            return false;
        }
    }

    private String generateNextCustomName() {
        List<String> existing = listProfiles();
        for (int i = 1; i <= 99; i++) {
            String candidate = "custom_" + i;
            boolean exists = false;
            for (String e : existing) {
                if (e.equalsIgnoreCase(candidate)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                return candidate;
            }
        }
        return "custom";
    }

    private JsonObject buildPreset(FireClient client, boolean pvpPreset) {
        JsonObject root = client.getConfigManager().serializeState(client);
        if (!root.has("modules") || !root.get("modules").isJsonObject()) {
            return root;
        }
        JsonObject mods = root.getAsJsonObject("modules");
        Set<String> pvpOn = Set.of(
                "zoom", "hitbox", "crosshair", "toggle_sprint", "armor_status", "potion_effects",
                "fps_counter", "cps_counter", "keystrokes", "combo_counter", "hit_sound", "target_hud",
                "performance", "dynamic_fps", "entity_culling", "particle_optimizer"
        );
        Set<String> survivalOn = Set.of(
                "zoom", "toggle_sprint", "armor_status", "potion_effects", "fps_counter",
                "coordinates", "durability_hud", "auto_tool", "item_counter",
                "performance", "dynamic_fps", "entity_culling", "particle_optimizer"
        );
        Set<String> targetEnabled = pvpPreset ? pvpOn : survivalOn;
        for (String key : mods.keySet()) {
            if (mods.get(key).isJsonObject()) {
                mods.getAsJsonObject(key).addProperty("enabled", targetEnabled.contains(key));
            }
        }
        return root;
    }

    private void saveProfileSnapshot(String name, JsonObject snapshot) throws Exception {
        Files.createDirectories(profilesDir);
        Path target = getProfilePath(name);
        try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            ConfigManager.GSON.toJson(snapshot, writer);
        }
    }

    private Path getProfilePath(String name) {
        return profilesDir.resolve(sanitizeName(name) + ".json");
    }

    public static String sanitizeName(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        if (cleaned.length() > 24) {
            cleaned = cleaned.substring(0, 24);
        }
        return cleaned;
    }
}
