package com.fireclient.module;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.input.Keybind;
import com.fireclient.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for all client-side FireClient modules.
 * Supports categories, 2D vector icons, favorites, custom keybinds, lifecycle hooks,
 * and typed settings so modules integrate cleanly into the Mod Menu & ConfigManager.
 */
public abstract class Module {

    private final String id;
    private final String nameKey;
    private final String descriptionKey;
    private final ModuleCategory category;
    private final ModuleIcon icon;
    private final List<Setting<?>> settings = new ArrayList<>();

    private boolean enabled;
    private boolean favorite;
    private Keybind keybind;

    protected Module(
            String id,
            String nameKey,
            String descriptionKey,
            ModuleCategory category,
            ModuleIcon icon,
            Keybind defaultKeybind,
            boolean defaultEnabled
    ) {
        this.id = id;
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
        this.category = category != null ? category : ModuleCategory.VISUAL;
        this.icon = icon != null ? icon : ModuleIcon.GENERIC;
        this.keybind = defaultKeybind != null ? defaultKeybind : Keybind.none();
        this.enabled = defaultEnabled;
        this.favorite = false;
    }

    protected <S extends Setting<?>> S addSetting(S setting) {
        settings.add(setting);
        return setting;
    }

    public String getId() {
        return id;
    }

    public String getNameKey() {
        return nameKey;
    }

    public String getDescriptionKey() {
        return descriptionKey;
    }

    public ModuleCategory getCategory() {
        return category;
    }

    public ModuleIcon getIcon() {
        return icon;
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public boolean isEnabled() {
        return enabled && LicenseManager.isModuleAllowed(this.id);
    }

    public boolean isConfiguredEnabled() {
        return enabled;
    }

    public void toggle() {
        if (!LicenseManager.isModuleAllowed(this.id)) {
            return;
        }
        setEnabled(!enabled);
    }

    public void setEnabled(boolean newState) {
        if (newState && !LicenseManager.isModuleAllowed(this.id)) {
            return;
        }
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        if (this.enabled == newState) {
            return;
        }
        this.enabled = newState;
        if (newState) {
            onEnable();
        } else {
            onDisable();
        }
        saveNow();
    }

    public void setEnabledSilent(boolean newState) {
        this.enabled = newState;
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void toggleFavorite() {
        setFavorite(!favorite);
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
        saveNow();
    }

    public void setFavoriteSilent(boolean favorite) {
        this.favorite = favorite;
    }

    public Keybind getKeybind() {
        return keybind;
    }

    public void setKeybind(Keybind newKeybind) {
        this.keybind = newKeybind != null ? newKeybind : Keybind.none();
        saveNow();
    }

    public void setKeybindSilent(Keybind newKeybind) {
        this.keybind = newKeybind != null ? newKeybind : Keybind.none();
    }

    public void resetSettings() {
        for (Setting<?> setting : settings) {
            setting.reset();
        }
        saveNow();
    }

    protected void saveNow() {
        FireClient client = FireClient.getInstance();
        if (client != null) {
            client.saveConfig();
        }
    }

    public void onInit(FireClient client) {
    }

    public void onShutdown(MinecraftClient client) {
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    /**
     * Invoked on the main client thread when this module is no longer granted by LicenseManager.
     * Halts any active runtime side effects without altering the user's persisted config state.
     */
    public void onLicenseRevoked(MinecraftClient client) {
        onDisable();
    }

    public void onTick(MinecraftClient client) {
    }

    public void onKeyPress() {
        if (!LicenseManager.isModuleAllowed(this.id)) {
            return;
        }
        toggle();
    }

    public void onKeyRelease() {
    }
}
