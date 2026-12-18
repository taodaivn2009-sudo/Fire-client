package com.fireclient.module;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for all client-side FireClient PvP modules.
 */
public abstract class Module {

    private final String id;
    private final String nameKey;
    private final String descriptionKey;
    private final List<Setting<?>> settings = new ArrayList<>();

    private boolean enabled;
    private Keybind keybind;

    protected Module(String id, String nameKey, String descriptionKey, Keybind defaultKeybind, boolean defaultEnabled) {
        this.id = id;
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
        this.keybind = defaultKeybind != null ? defaultKeybind : Keybind.none();
        this.enabled = defaultEnabled;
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

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean newState) {
        if (this.enabled == newState) {
            return;
        }
        this.enabled = newState;
        if (newState) {
            onEnable();
        } else {
            onDisable();
        }
        FireClient client = FireClient.getInstance();
        if (client != null) {
            client.saveConfig();
        }
    }

    public void setEnabledSilent(boolean newState) {
        this.enabled = newState;
    }

    public Keybind getKeybind() {
        return keybind;
    }

    public void setKeybind(Keybind newKeybind) {
        this.keybind = newKeybind != null ? newKeybind : Keybind.none();
        FireClient client = FireClient.getInstance();
        if (client != null) {
            client.saveConfig();
        }
    }

    public void setKeybindSilent(Keybind newKeybind) {
        this.keybind = newKeybind != null ? newKeybind : Keybind.none();
    }

    public void resetSettings() {
        for (Setting<?> setting : settings) {
            setting.reset();
        }
        FireClient client = FireClient.getInstance();
        if (client != null) {
            client.saveConfig();
        }
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onTick(MinecraftClient client) {
    }

    /**
     * Called when this module's bound key or mouse button is pressed in-game.
     * Default behavior toggles the module; modules with hold semantics override this.
     */
    public void onKeyPress() {
        toggle();
    }

    /**
     * Called when this module's bound key or mouse button is released in-game.
     */
    public void onKeyRelease() {
    }
}
