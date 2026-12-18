package com.fireclient.module;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ArmorStatusModule;
import com.fireclient.module.impl.AutoToolModule;
import com.fireclient.module.impl.ComboCounterModule;
import com.fireclient.module.impl.CoordinatesModule;
import com.fireclient.module.impl.CpsCounterModule;
import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.module.impl.DurabilityHudModule;
import com.fireclient.module.impl.DynamicFpsModule;
import com.fireclient.module.impl.EntityCullingModule;
import com.fireclient.module.impl.FpsModule;
import com.fireclient.module.impl.HitSoundModule;
import com.fireclient.module.impl.HitboxModule;
import com.fireclient.module.impl.ItemCounterModule;
import com.fireclient.module.impl.KeystrokesModule;
import com.fireclient.module.impl.ParticleOptimizerModule;
import com.fireclient.module.impl.PerformanceModule;
import com.fireclient.module.impl.PotionEffectsModule;
import com.fireclient.module.impl.TargetHudModule;
import com.fireclient.module.impl.ToggleSprintModule;
import com.fireclient.module.impl.ZoomModule;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Extensible registry and lifecycle manager for all FireClient modules.
 * Automatically wires every registered Module / HudModule into the Mod Menu,
 * category filters, search, favorites, HUD Editor, profiles, and config persistence.
 */
public final class ModuleManager {

    private final List<Module> modules = new ArrayList<>();
    private final List<HudModule> hudModules = new ArrayList<>();
    private final Map<Class<? extends Module>, Module> byClass = new LinkedHashMap<>();

    public ModuleManager() {
        // Combat - PvP
        register(new CpsCounterModule());
        register(new KeystrokesModule());
        register(new ComboCounterModule());
        register(new ArmorStatusModule());
        register(new HitSoundModule());
        register(new TargetHudModule());
        register(new HitboxModule());

        // Survival
        register(new CoordinatesModule());
        register(new DurabilityHudModule());
        register(new AutoToolModule());
        register(new ItemCounterModule());
        register(new PotionEffectsModule());

        // Visual & Core HUD
        register(new CrosshairModule());
        register(new ZoomModule());
        register(new ToggleSprintModule());
        register(new FpsModule());

        // Performance
        register(new PerformanceModule());
        register(new DynamicFpsModule());
        register(new EntityCullingModule());
        register(new ParticleOptimizerModule());
    }

    public void register(Module module) {
        modules.add(module);
        byClass.put(module.getClass(), module);
        if (module instanceof HudModule hudModule) {
            hudModules.add(hudModule);
        }
    }

    public void initAll(FireClient client) {
        for (Module module : modules) {
            module.onInit(client);
        }
    }

    public void shutdownAll(MinecraftClient client) {
        for (Module module : modules) {
            module.onShutdown(client);
        }
    }

    public List<Module> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public List<HudModule> getHudModules() {
        return Collections.unmodifiableList(hudModules);
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T getModule(Class<T> clazz) {
        return (T) byClass.get(clazz);
    }

    public Module getById(String id) {
        if (id == null) {
            return null;
        }
        for (Module module : modules) {
            if (module.getId().equalsIgnoreCase(id)) {
                return module;
            }
        }
        return null;
    }

    public void resetAllHudPositions() {
        for (HudModule hud : hudModules) {
            hud.resetHudPosition();
        }
    }

    public void onTick(MinecraftClient client) {
        if (client == null || !LicenseManager.isAuthorized()) {
            return;
        }
        for (Module module : modules) {
            module.onTick(client);
        }
    }
}
