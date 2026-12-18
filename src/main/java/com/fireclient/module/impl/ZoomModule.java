package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Smooth optical Zoom PvP module supporting Hold/Toggle modes, scroll adjustment,
 * smooth interpolation, cinematic camera, and proportional mouse sensitivity scaling.
 */
public final class ZoomModule extends Module {

    public static final String MODE_HOLD = "hold";
    public static final String MODE_TOGGLE = "toggle";

    private static final double MIN_DYNAMIC_ZOOM = 1.5;
    private static final double MAX_DYNAMIC_ZOOM = 16.0;

    private final ModeSetting mode;
    private final NumberSetting zoomFactor;
    private final BooleanSetting smoothZoom;
    private final NumberSetting smoothSpeed;
    private final BooleanSetting scrollZoom;
    private final BooleanSetting smoothCamera;

    private boolean zoomActive = false;
    private double dynamicZoomFactor = 4.0;
    private double currentZoomMultiplier = 1.0;
    private long lastFrameNanos = 0L;

    private boolean smoothCameraApplied = false;
    private boolean savedSmoothCameraState = false;

    public ZoomModule() {
        super(
                "zoom",
                "fireclient.module.zoom.name",
                "fireclient.module.zoom.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.ZOOM,
                Keybind.ofKey(GLFW.GLFW_KEY_C),
                true
        );

        this.mode = addSetting(new ModeSetting(
                "mode",
                "fireclient.setting.zoom.mode",
                "fireclient.setting.zoom.mode",
                MODE_HOLD,
                MODE_HOLD,
                MODE_TOGGLE
        ));
        this.zoomFactor = addSetting(new NumberSetting(
                "zoom_factor",
                "fireclient.setting.zoom.factor",
                4.0,
                2.0,
                10.0,
                0.25,
                false
        ));
        this.smoothZoom = addSetting(new BooleanSetting(
                "smooth_zoom",
                "fireclient.setting.zoom.smooth",
                true
        ));
        this.smoothSpeed = addSetting(new NumberSetting(
                "smooth_speed",
                "fireclient.setting.zoom.smooth_speed",
                10.0,
                2.0,
                25.0,
                0.5,
                false
        ));
        this.scrollZoom = addSetting(new BooleanSetting(
                "scroll_zoom",
                "fireclient.setting.zoom.scroll",
                true
        ));
        this.smoothCamera = addSetting(new BooleanSetting(
                "smooth_camera",
                "fireclient.setting.zoom.smooth_camera",
                false
        ));
    }

    public boolean isZoomActive() {
        return isEnabled() && zoomActive;
    }

    public boolean isScrollZoomEnabled() {
        return scrollZoom.isEnabled();
    }

    public boolean isSmoothCameraEnabled() {
        return smoothCamera.isEnabled();
    }

    public double getCurrentZoomMultiplier() {
        return currentZoomMultiplier;
    }

    public double getSensitivityScale() {
        if (!isEnabled() || currentZoomMultiplier <= 1.001) {
            return 1.0;
        }
        return 1.0 / currentZoomMultiplier;
    }

    @Override
    public void onKeyPress() {
        if (!isEnabled()) {
            return;
        }
        if (mode.is(MODE_HOLD)) {
            if (!zoomActive) {
                enterZoom();
            }
        } else {
            if (zoomActive) {
                exitZoom();
            } else {
                enterZoom();
            }
        }
    }

    @Override
    public void onKeyRelease() {
        if (mode.is(MODE_HOLD) && zoomActive) {
            exitZoom();
        }
    }

    @Override
    public void onDisable() {
        resetRuntimeState(MinecraftClient.getInstance());
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client == null) {
            return;
        }
        if (!isEnabled() || client.player == null || client.world == null) {
            if (zoomActive || smoothCameraApplied) {
                resetRuntimeState(client);
            }
            return;
        }
        // Release hold-mode zoom automatically if a GUI screen opens while holding the key
        if (zoomActive && mode.is(MODE_HOLD) && client.currentScreen != null) {
            exitZoom();
        }
        syncSmoothCamera(client);
    }

    public void onScroll(double verticalAmount) {
        if (!isZoomActive() || !scrollZoom.isEnabled() || verticalAmount == 0.0) {
            return;
        }
        double factorStep = verticalAmount > 0.0 ? 1.15 : (1.0 / 1.15);
        dynamicZoomFactor = Math.max(MIN_DYNAMIC_ZOOM, Math.min(MAX_DYNAMIC_ZOOM, dynamicZoomFactor * factorStep));
    }

    /**
     * Applies smooth or instant optical zoom to Minecraft's world FOV (1.21.4 returns float).
     */
    public float applyFov(float vanillaFov) {
        long now = System.nanoTime();
        double dt = lastFrameNanos == 0L ? 0.016 : Math.min(0.1, (now - lastFrameNanos) / 1_000_000_000.0);
        lastFrameNanos = now;

        double target = isZoomActive() ? dynamicZoomFactor : 1.0;
        if (!isEnabled()) {
            currentZoomMultiplier = 1.0;
            return vanillaFov;
        }

        if (smoothZoom.isEnabled()) {
            double alpha = 1.0 - Math.exp(-smoothSpeed.getValue() * dt);
            currentZoomMultiplier += (target - currentZoomMultiplier) * alpha;
            if (Math.abs(currentZoomMultiplier - target) < 0.002) {
                currentZoomMultiplier = target;
            }
        } else {
            currentZoomMultiplier = target;
        }

        if (currentZoomMultiplier <= 1.001) {
            return vanillaFov;
        }
        return Math.max(1.0f, (float) (vanillaFov / currentZoomMultiplier));
    }

    private void enterZoom() {
        this.zoomActive = true;
        this.dynamicZoomFactor = zoomFactor.getValue();
        syncSmoothCamera(MinecraftClient.getInstance());
    }

    private void exitZoom() {
        this.zoomActive = false;
        restoreSmoothCamera(MinecraftClient.getInstance());
    }

    private void syncSmoothCamera(MinecraftClient client) {
        if (client == null || client.options == null) {
            return;
        }
        boolean shouldSmooth = isZoomActive() && smoothCamera.isEnabled();
        if (shouldSmooth && !smoothCameraApplied) {
            savedSmoothCameraState = client.options.smoothCameraEnabled;
            client.options.smoothCameraEnabled = true;
            smoothCameraApplied = true;
        } else if (!shouldSmooth && smoothCameraApplied) {
            restoreSmoothCamera(client);
        }
    }

    private void restoreSmoothCamera(MinecraftClient client) {
        if (smoothCameraApplied) {
            if (client != null && client.options != null) {
                client.options.smoothCameraEnabled = savedSmoothCameraState;
            }
            smoothCameraApplied = false;
        }
    }

    public void resetRuntimeState(MinecraftClient client) {
        this.zoomActive = false;
        this.currentZoomMultiplier = 1.0;
        this.dynamicZoomFactor = zoomFactor.getValue();
        restoreSmoothCamera(client);
    }
}
