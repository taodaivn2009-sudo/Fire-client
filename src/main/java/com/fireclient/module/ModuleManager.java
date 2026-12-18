package com.fireclient.module;

import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.module.impl.HitboxModule;
import com.fireclient.module.impl.ZoomModule;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry and lifecycle manager for all FireClient PvP modules.
 */
public final class ModuleManager {

    private final List<Module> modules = new ArrayList<>();
    private final Map<Class<? extends Module>, Module> byClass = new LinkedHashMap<>();

    public ModuleManager() {
        register(new ZoomModule());
        register(new HitboxModule());
        register(new CrosshairModule());
    }

    private void register(Module module) {
        modules.add(module);
        byClass.put(module.getClass(), module);
    }

    public List<Module> getModules() {
        return Collections.unmodifiableList(modules);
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

    public void onTick(MinecraftClient client) {
        if (client == null) {
            return;
        }
        for (Module module : modules) {
            module.onTick(client);
        }
    }
}
