package com.fireclient;

import com.fireclient.auth.LicenseManager;
import com.fireclient.config.ConfigManager;
import com.fireclient.event.EventManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleManager;
import com.fireclient.module.impl.AutoLoginModule;
import com.fireclient.module.impl.AutoTextModule;
import com.fireclient.module.impl.BlockOverlayModule;
import com.fireclient.module.impl.HitboxModule;
import com.fireclient.module.impl.LightLevelOverlayModule;
import com.fireclient.module.impl.ReachDisplayModule;
import com.fireclient.module.impl.WaypointsModule;
import com.fireclient.module.impl.ZoomModule;
import com.fireclient.profile.ProfileManager;
import com.fireclient.ui.theme.ThemeManager;
import com.fireclient.ui.BackgroundManager;
import com.fireclient.ui.FireClientScreen;
import com.fireclient.ui.FireHudEditorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main client-side entry point for FireClient (Minecraft 1.21.4, Fabric, Java 21).
 */
public final class FireClient implements ClientModInitializer {

    public enum DefaultMenuView {
        HUD_EDITOR("hud_editor", "fireclient.ui.default_menu_view.hud_editor"),
        MOD_MENU("mod_menu", "fireclient.ui.default_menu_view.mod_menu");

        private final String id;
        private final String translationKey;

        DefaultMenuView(String id, String translationKey) {
            this.id = id;
            this.translationKey = translationKey;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public DefaultMenuView next() {
            return this == HUD_EDITOR ? MOD_MENU : HUD_EDITOR;
        }

        public static DefaultMenuView fromId(String id) {
            if ("mod_menu".equalsIgnoreCase(id)) {
                return MOD_MENU;
            }
            return HUD_EDITOR;
        }
    }

    public static final String MOD_ID = "fireclient";
    public static final String MOD_NAME = "FireClient";
    public static final String MC_VERSION = "1.21.4";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private static FireClient instance;

    private LanguageManager languageManager;
    private EventManager eventManager;
    private ThemeManager themeManager;
    private BackgroundManager backgroundManager;
    private ModuleManager moduleManager;
    private ConfigManager configManager;
    private ProfileManager profileManager;

    private boolean customTitleScreenEnabled = true;
    private boolean customSplashScreenEnabled = true;
    private boolean styledVanillaMenusEnabled = true;
    private DefaultMenuView defaultMenuView = DefaultMenuView.HUD_EDITOR;
    private boolean compactGrid = false;
    private Keybind menuKeybind = Keybind.ofKey(GLFW.GLFW_KEY_RIGHT_SHIFT);

    @Override
    public void onInitializeClient() {
        instance = this;
        this.languageManager = new LanguageManager();
        this.eventManager = new EventManager();
        this.themeManager = ThemeManager.get();
        this.backgroundManager = new BackgroundManager();
        this.moduleManager = new ModuleManager();
        this.configManager = new ConfigManager();
        this.profileManager = new ProfileManager();

        this.moduleManager.initAll(this);
        this.configManager.load(this);
        this.profileManager.ensureDefaultProfiles(this);
        this.configManager.save(this);

        // Start asynchronous Mojang + Cloudflare Worker license verification once client boot finishes
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> LicenseManager.verifyAsync());

        // Centralized tick dispatch
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null || !LicenseManager.isAuthorized()) {
                return;
            }
            if (moduleManager != null) {
                moduleManager.onTick(client);
            }
        });

        // Combat entity-attack callback (Combo Counter, Hit Sound, Target HUD, Reach Display)
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!LicenseManager.isAuthorized()) {
                return ActionResult.PASS;
            }
            if (world != null && world.isClient() && entity != null) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc != null && player == mc.player) {
                    if (eventManager != null) {
                        eventManager.onEntityAttack(mc, entity);
                    }
                    if (moduleManager != null) {
                        ReachDisplayModule reach = moduleManager.getModule(ReachDisplayModule.class);
                        if (reach != null && LicenseManager.isModuleAllowed(reach.getId()) && reach.isEnabled()) {
                            reach.onEntityAttackHit(mc, entity, hitResult);
                        }
                    }
                }
            }
            return ActionResult.PASS;
        });

        // Survival block-attack callback (Auto Tool)
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (!LicenseManager.isAuthorized()) {
                return ActionResult.PASS;
            }
            if (world != null && world.isClient() && pos != null && eventManager != null) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc != null && player == mc.player) {
                    eventManager.onBlockAttack(mc, pos, direction);
                }
            }
            return ActionResult.PASS;
        });

        // Clean runtime state on world disconnect
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (eventManager != null) {
                eventManager.onDisconnect(client);
            }
            if (moduleManager != null) {
                ZoomModule zoom = moduleManager.getModule(ZoomModule.class);
                if (zoom != null) {
                    zoom.resetRuntimeState(client);
                }
            }
        });

        // Auto-save active config & profile safely on game exit
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (moduleManager != null) {
                moduleManager.shutdownAll(client);
            }
            if (backgroundManager != null) {
                backgroundManager.shutdown();
            }
            if (profileManager != null) {
                profileManager.saveCurrentProfile(this);
            }
            saveConfig();
        });

        // Render all enabled draggable HUD modules cleanly on the 1.21.4 in-game HUD
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            if (!LicenseManager.isAuthorized()) {
                return;
            }
            MinecraftClient client = MinecraftClient.getInstance();
            if (client == null || client.player == null || client.world == null || client.options == null) {
                return;
            }
            if (client.options.hudHidden) {
                return;
            }
            if (client.getDebugHud() != null && client.getDebugHud().shouldShowDebugHud()) {
                return;
            }
            if (client.currentScreen instanceof FireHudEditorScreen) {
                return;
            }
            if (moduleManager != null) {
                for (HudModule hud : moduleManager.getHudModules()) {
                    if (LicenseManager.isModuleAllowed(hud.getId()) && hud.isEnabled()) {
                        hud.renderHud(drawContext, client, false);
                    }
                }
            }
        });

        // Render visual-only PvP hitboxes reliably across vanilla, Sodium, and Iris
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (!LicenseManager.isAuthorized()) {
                return;
            }
            if (moduleManager != null) {
                HitboxModule hitbox = moduleManager.getModule(HitboxModule.class);
                if (hitbox != null && LicenseManager.isModuleAllowed(hitbox.getId()) && hitbox.isEnabled()) {
                    hitbox.renderWorldHitboxes(context);
                }
            }
        });

        // Custom block selection outline & translucent face fill (Sodium 0.6.13 & MobileGlues safe)
        WorldRenderEvents.BLOCK_OUTLINE.register((worldContext, outlineContext) -> {
            if (!LicenseManager.isAuthorized() || moduleManager == null) {
                return true;
            }
            BlockOverlayModule overlay = moduleManager.getModule(BlockOverlayModule.class);
            if (overlay != null && LicenseManager.isModuleAllowed(overlay.getId()) && overlay.isEnabled()) {
                return overlay.onBlockOutline(worldContext, outlineContext);
            }
            return true;
        });

        // Light Level Overlay & Waypoints world rendering (Sodium 0.6.13 & MobileGlues safe)
        WorldRenderEvents.AFTER_TRANSLUCENT.register(worldContext -> {
            if (!LicenseManager.isAuthorized() || moduleManager == null) {
                return;
            }
            LightLevelOverlayModule lightOverlay = moduleManager.getModule(LightLevelOverlayModule.class);
            if (lightOverlay != null && LicenseManager.isModuleAllowed(lightOverlay.getId()) && lightOverlay.isEnabled()) {
                lightOverlay.renderWorldOverlay(worldContext);
            }
            WaypointsModule waypoints = moduleManager.getModule(WaypointsModule.class);
            if (waypoints != null && LicenseManager.isModuleAllowed(waypoints.getId()) && waypoints.isEnabled()) {
                waypoints.renderWorldWaypoints(worldContext);
            }
        });

        LOGGER.info("FireClient initialized for Minecraft {} with {} modules", MC_VERSION, moduleManager.getModules().size());
    }

    public static FireClient getInstance() {
        return instance;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public EventManager getEventManager() {
        return eventManager;
    }

    public ThemeManager getThemeManager() {
        return themeManager;
    }

    public BackgroundManager getBackgroundManager() {
        return backgroundManager;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ProfileManager getProfileManager() {
        return profileManager;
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

    public boolean isCustomSplashScreenEnabled() {
        return customSplashScreenEnabled;
    }

    public void setCustomSplashScreenEnabled(boolean enabled) {
        this.customSplashScreenEnabled = enabled;
        saveConfig();
    }

    public void setCustomSplashScreenEnabledSilent(boolean enabled) {
        this.customSplashScreenEnabled = enabled;
    }

    public boolean isStyledVanillaMenusEnabled() {
        return styledVanillaMenusEnabled;
    }

    public void setStyledVanillaMenusEnabled(boolean enabled) {
        this.styledVanillaMenusEnabled = enabled;
        saveConfig();
    }

    public void setStyledVanillaMenusEnabledSilent(boolean enabled) {
        this.styledVanillaMenusEnabled = enabled;
    }

    public DefaultMenuView getDefaultMenuView() {
        return defaultMenuView;
    }

    public void setDefaultMenuView(DefaultMenuView view) {
        this.defaultMenuView = view != null ? view : DefaultMenuView.HUD_EDITOR;
        saveConfig();
    }

    public void setDefaultMenuViewSilent(DefaultMenuView view) {
        this.defaultMenuView = view != null ? view : DefaultMenuView.HUD_EDITOR;
    }

    public boolean isCompactGrid() {
        return compactGrid;
    }

    public void setCompactGrid(boolean compactGrid) {
        this.compactGrid = compactGrid;
        saveConfig();
    }

    public void setCompactGridSilent(boolean compactGrid) {
        this.compactGrid = compactGrid;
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

    public void openDefaultMenu(MinecraftClient client) {
        if (client == null) {
            return;
        }
        if (!LicenseManager.isAuthorized()) {
            client.setScreen(new FireClientScreen(null));
            return;
        }
        if (client.world != null && defaultMenuView == DefaultMenuView.HUD_EDITOR) {
            client.setScreen(new FireHudEditorScreen(null));
        } else {
            client.setScreen(new FireClientScreen(null));
        }
    }

    public String getPlayerDisplayName() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getSession() != null) {
            String name = client.getSession().getUsername();
            if (name != null && !name.isBlank()) {
                return name;
            }
        }
        return "Player";
    }

    public void onKeyInput(int keyCode, int action) {
        onKeyInput(keyCode, action, 0);
    }

    public void onKeyInput(int keyCode, int action, int modifiers) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.currentScreen != null) {
            return;
        }
        if (action == GLFW.GLFW_PRESS && keyCode == GLFW.GLFW_KEY_V && moduleManager != null) {
            long handle = client.getWindow() != null ? client.getWindow().getHandle() : 0L;
            boolean ctrlHeld = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0
                    || (handle != 0L && (GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS));
            if (ctrlHeld) {
                AutoLoginModule autoLogin = moduleManager.getModule(AutoLoginModule.class);
                if (autoLogin != null && LicenseManager.isModuleAllowed(autoLogin.getId()) && autoLogin.handleCtrlV(client)) {
                    return;
                }
            }
        }
        if (action == GLFW.GLFW_PRESS && menuKeybind.matchesKey(keyCode)) {
            openDefaultMenu(client);
            return;
        }
        if (client.player == null || client.world == null || moduleManager == null) {
            return;
        }
        if (action == GLFW.GLFW_PRESS) {
            AutoTextModule autoText = moduleManager.getModule(AutoTextModule.class);
            if (autoText != null && LicenseManager.isModuleAllowed(autoText.getId()) && autoText.handleKeyPress(client, keyCode)) {
                return;
            }
        }
        for (Module module : moduleManager.getModules()) {
            if (!LicenseManager.isModuleAllowed(module.getId())) {
                continue;
            }
            if (module.getKeybind().matchesKey(keyCode)) {
                if (action == GLFW.GLFW_PRESS) {
                    module.onKeyPress();
                } else if (action == GLFW.GLFW_RELEASE) {
                    module.onKeyRelease();
                }
            }
        }
    }

    public void onMouseButtonInput(int button, int action) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.currentScreen != null) {
            return;
        }
        if (eventManager != null) {
            eventManager.onMouseButton(button, action);
        }
        if (action == GLFW.GLFW_PRESS && menuKeybind.matchesMouse(button)) {
            openDefaultMenu(client);
            return;
        }
        if (client.player == null || client.world == null || moduleManager == null) {
            return;
        }
        if (action == GLFW.GLFW_PRESS) {
            AutoTextModule autoText = moduleManager.getModule(AutoTextModule.class);
            if (autoText != null && LicenseManager.isModuleAllowed(autoText.getId()) && autoText.handleMousePress(client, button)) {
                return;
            }
        }
        for (Module module : moduleManager.getModules()) {
            if (!LicenseManager.isModuleAllowed(module.getId())) {
                continue;
            }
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
