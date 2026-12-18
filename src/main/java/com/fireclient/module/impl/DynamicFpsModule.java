package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Dynamic FPS module: lowers frame rate automatically when Minecraft loses window focus
 * or is minimized, and immediately restores full normal FPS when the player returns.
 */
public final class DynamicFpsModule extends Module {

    private final NumberSetting unfocusedFpsCap;
    private final BooleanSetting limitWhenMinimized;
    private final NumberSetting minimizedFpsCap;

    public DynamicFpsModule() {
        super(
                "dynamic_fps",
                "fireclient.module.dynamic_fps.name",
                "fireclient.module.dynamic_fps.desc",
                ModuleCategory.PERFORMANCE,
                ModuleIcon.DYNAMIC_FPS,
                Keybind.none(),
                true
        );

        this.unfocusedFpsCap = addSetting(new NumberSetting(
                "unfocused_fps_cap",
                "fireclient.setting.dynamic_fps.unfocused_cap",
                20.0,
                5.0,
                60.0,
                5.0,
                true,
                " FPS"
        ));
        this.limitWhenMinimized = addSetting(new BooleanSetting(
                "limit_minimized",
                "fireclient.setting.dynamic_fps.limit_minimized",
                true
        ));
        this.minimizedFpsCap = addSetting(new NumberSetting(
                "minimized_fps_cap",
                "fireclient.setting.dynamic_fps.minimized_cap",
                5.0,
                1.0,
                15.0,
                1.0,
                true,
                " FPS"
        ));
    }

    public boolean shouldLimitFps(MinecraftClient client) {
        if (!isEnabled() || client == null) {
            return false;
        }
        return !client.isWindowFocused();
    }

    public int resolveTargetFps(MinecraftClient client) {
        if (limitWhenMinimized.isEnabled() && client != null && client.getWindow() != null) {
            long handle = client.getWindow().getHandle();
            if (handle != 0L && GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_ICONIFIED) == GLFW.GLFW_TRUE) {
                return Math.max(1, Math.min(15, minimizedFpsCap.getIntValue()));
            }
        }
        return Math.max(5, Math.min(60, unfocusedFpsCap.getIntValue()));
    }
}
