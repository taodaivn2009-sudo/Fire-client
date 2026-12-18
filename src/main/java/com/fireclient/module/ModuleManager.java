package com.fireclient.module;

import com.fireclient.module.impl.ArmorStatusModule;
import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.module.impl.FpsModule;
import com.fireclient.module.impl.HitboxModule;
import com.fireclient.module.impl.PerformanceModule;
import com.fireclient.module.impl.PotionEffectsModule;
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
 * Registering any new Module or HudModule subclass here automatically wires it
 * into the Mod Menu, category filters, search, favorites, HUD Editor, and config persistence.
 */
public final class ModuleManager {

    private final List<Module> modules = new ArrayList<>();
    private final List<HudModule> hudModules = new ArrayList<>();
    private final Map<Class<? extends Module>, Module> byClass = new LinkedHashMap<>();

    public ModuleManager() {
        register(new ZoomModule());
        register(new HitboxModule());
        register(new CrosshairModule());
        register(new ToggleSprintModule());
        register(new ArmorStatusModule());
        register(new PotionEffectsModule());
        register(new FpsModule());
        register(new PerformanceModule());
    }

    public void register(Module module) {
        modules.add(module);
        byClass.put(module.getClass(), module);
        if (module instanceof HudModule hudModule) {
            hudModules.add(hudModule);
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
        if (client == null) {
            return;
        }
        for (Module module : modules) {
            module.onTick(client);
        }
    }
}
