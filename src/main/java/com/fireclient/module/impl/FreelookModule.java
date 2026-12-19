package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ModeSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Freelook & Snaplook visual camera module.
 *
 * - Snaplook (default, safer for PvP servers): holding the keybind glances behind/front and
 *   snaps right back to the original perspective upon release.
 * - Freelook 360°: holding the keybind orbits the camera freely around the character without
 *   rotating the player's actual yaw/pitch (via CameraMixin & EntityMixin).
 * - Automatically restores camera & perspective whenever a GUI opens or the module is disabled.
 */
public final class FreelookModule extends Module {

    public static final String MODE_SNAPLOOK = "snaplook";
    public static final String MODE_FREELOOK = "freelook";

    public static final String SNAP_BACK = "back";
    public static final String SNAP_FRONT = "front";

    private final ModeSetting mode;
    private final ModeSetting snapDirection;
    private final BooleanSetting invertPitch;

    private boolean holdActive = false;
    private boolean freelook360Active = false;
    private @Nullable Perspective savedPerspective = null;
    private float cameraYaw = 0.0f;
    private float cameraPitch = 0.0f;

    public FreelookModule() {
        super(
                "freelook",
                "fireclient.module.freelook.name",
                "fireclient.module.freelook.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.FREELOOK,
                Keybind.ofKey(GLFW.GLFW_KEY_LEFT_ALT),
                true
        );

        this.mode = addSetting(new ModeSetting(
                "mode",
                "fireclient.setting.freelook.mode",
                MODE_SNAPLOOK,
                List.of(MODE_SNAPLOOK, MODE_FREELOOK),
                "fireclient.setting.freelook.mode"
        ));
        this.snapDirection = addSetting(new ModeSetting(
                "snap_direction",
                "fireclient.setting.freelook.snap_direction",
                SNAP_BACK,
                List.of(SNAP_BACK, SNAP_FRONT),
                "fireclient.setting.freelook.snap"
        ));
        this.snapDirection.visibleWhen(() -> MODE_SNAPLOOK.equalsIgnoreCase(mode.getValue()));

        this.invertPitch = addSetting(new BooleanSetting(
                "invert_pitch",
                "fireclient.setting.freelook.invert_pitch",
                false
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerDisconnectListener(this::releaseCamera);
        }
    }

    @Override
    public void onKeyPress() {
        if (!isEnabled()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options == null || client.currentScreen != null) {
            return;
        }
        if (holdActive) {
            return;
        }

        this.savedPerspective = client.options.getPerspective();
        this.holdActive = true;

        if (MODE_FREELOOK.equalsIgnoreCase(mode.getValue())) {
            this.cameraYaw = client.player.getYaw();
            this.cameraPitch = client.player.getPitch();
            this.freelook360Active = true;
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        } else {
            this.freelook360Active = false;
            Perspective target = SNAP_FRONT.equalsIgnoreCase(snapDirection.getValue())
                    ? Perspective.THIRD_PERSON_FRONT
                    : Perspective.THIRD_PERSON_BACK;
            client.options.setPerspective(target);
        }
    }

    @Override
    public void onKeyRelease() {
        releaseCamera(MinecraftClient.getInstance());
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!holdActive) {
            return;
        }
        if (!isEnabled() || client == null || client.player == null || client.currentScreen != null) {
            releaseCamera(client);
            return;
        }
        // Guard against missed key release events (e.g., Alt+Tab or window focus loss)
        long handle = client.getWindow() != null ? client.getWindow().getHandle() : 0L;
        if (handle != 0L && !getKeybind().isUnbound() && !getKeybind().isCurrentlyDown(handle)) {
            releaseCamera(client);
        }
    }

    @Override
    public void onDisable() {
        releaseCamera(MinecraftClient.getInstance());
    }

    public void releaseCamera(@Nullable MinecraftClient client) {
        if (!holdActive && !freelook360Active) {
            return;
        }
        this.holdActive = false;
        this.freelook360Active = false;
        if (client != null && client.options != null && savedPerspective != null) {
            client.options.setPerspective(savedPerspective);
        }
        this.savedPerspective = null;
    }

    public boolean isFreelook360Active() {
        return isEnabled() && holdActive && freelook360Active;
    }

    public float getCameraYaw() {
        return cameraYaw;
    }

    public float getCameraPitch() {
        return cameraPitch;
    }

    /**
     * Consumes raw cursor look deltas from Entity#changeLookDirection while Freelook 360° is active,
     * orbiting only the virtual camera without rotating the real player entity.
     */
    public void handleLookDelta(double cursorDeltaX, double cursorDeltaY) {
        if (!isFreelook360Active()) {
            return;
        }
        float yawDelta = (float) (cursorDeltaX * 0.15);
        float pitchDelta = (float) (cursorDeltaY * 0.15);
        if (invertPitch.isEnabled()) {
            pitchDelta = -pitchDelta;
        }
        this.cameraYaw += yawDelta;
        this.cameraPitch = MathHelper.clamp(this.cameraPitch + pitchDelta, -90.0f, 90.0f);
    }
}
