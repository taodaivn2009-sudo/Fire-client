package com.fireclient;

import com.fireclient.config.ConfigManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleManager;
import com.fireclient.module.impl.ZoomModule;
import com.fireclient.ui.FireClientScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main client-side entry point for FireClient (Minecraft 1.21.4, Fabric, Java 21).
 */
public final class FireClient implements ClientModInitializer {

    public static final String MOD_ID = "fireclient";
    public static final String MOD_NAME = "FireClient";
    public static final String MC_VERSION = "1.21.4";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private static FireClient instance;

    private LanguageManager languageManager;
    private ModuleManager moduleManager;
    private ConfigManager configManager;

    private boolean customTitleScreenEnabled = true;
    private Keybind menuKeybind = Keybind.ofKey(GLFW.GLFW_KEY_RIGHT_SHIFT);

    @Override
    public void onInitializeClient() {
        instance = this;
        this.languageManager = new LanguageManager();
        this.moduleManager = new ModuleManager();
        this.configManager = new ConfigManager();

        this.configManager.load(this);
        this.configManager.save(this);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null) {
                return;
            }
            if (moduleManager != null) {
                moduleManager.onTick(client);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (moduleManager != null) {
                ZoomModule zoom = moduleManager.getModule(ZoomModule.class);
                if (zoom != null) {
                    zoom.resetRuntimeState(client);
                }
            }
        });

        LOGGER.info("FireClient initialized for Minecraft {}", MC_VERSION);
    }

    public static FireClient getInstance() {
        return instance;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public void saveConfig() {
        if (configManager != null) {
            configManager.save(this);
        }
    }

    public boolean isCustomTitleScreenEnabled() {
        return customTitleScreenEnabled;
    }

    public void setCustomTitleScreenEnabled(boolean enabled) {
        this.customTitleScreenEnabled = enabled;
        saveConfig();
    }

    public void setCustomTitleScreenEnabledSilent(boolean enabled) {
        this.customTitleScreenEnabled = enabled;
    }

    public Keybind getMenuKeybind() {
        return menuKeybind;
    }

    public void setMenuKeybind(Keybind keybind) {
        this.menuKeybind = keybind != null ? keybind : Keybind.none();
        saveConfig();
    }

    public void setMenuKeybindSilent(Keybind keybind) {
        this.menuKeybind = keybind != null ? keybind : Keybind.none();
    }

    /**
     * Handles keyboard press/release events from KeyboardMixin strictly when no GUI screen is open.
     */
    public void onKeyInput(int keyCode, int action) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.currentScreen != null) {
            return;
        }
        if (action == GLFW.GLFW_PRESS && menuKeybind.matchesKey(keyCode)) {
            client.setScreen(new FireClientScreen(null));
            return;
        }
        if (client.player == null || client.world == null || moduleManager == null) {
            return;
        }
        for (Module module : moduleManager.getModules()) {
            if (module.getKeybind().matchesKey(keyCode)) {
                if (action == GLFW.GLFW_PRESS) {
                    module.onKeyPress();
                } else if (action == GLFW.GLFW_RELEASE) {
                    module.onKeyRelease();
                }
            }
        }
    }

    /**
     * Handles mouse button press/release events (including Mouse 4/5) from MouseMixin
     * strictly when no GUI screen is open.
     */
    public void onMouseButtonInput(int button, int action) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.currentScreen != null) {
            return;
        }
        if (action == GLFW.GLFW_PRESS && menuKeybind.matchesMouse(button)) {
            client.setScreen(new FireClientScreen(null));
            return;
        }
        if (client.player == null || client.world == null || moduleManager == null) {
            return;
        }
        for (Module module : moduleManager.getModules()) {
            if (module.getKeybind().matchesMouse(button)) {
                if (action == GLFW.GLFW_PRESS) {
                    module.onKeyPress();
                } else if (action == GLFW.GLFW_RELEASE) {
                    module.onKeyRelease();
                }
            }
        }
    }
}
