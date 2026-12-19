package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * AutoText quick command/chat macro module (Utility).
 *
 * - Supports up to 10 customizable macros (Keybind + Command or Chat message).
 * - Messages starting with '/' strip the leading '/' and call sendChatCommand();
 *   all other messages call sendChatMessage().
 * - Strictly activates only when client.currentScreen == null and enforces a mandatory
 *   minimum 1.5-second cooldown between any two sends to prevent server spam kicks.
 */
public final class AutoTextModule extends Module {

    public static final int MAX_MACROS = 10;
    public static final int MAX_MESSAGE_LENGTH = 120;
    private static final long MIN_COOLDOWN_MS = 1_500L;

    public static final class MacroEntry {
        private final String id;
        private Keybind keybind;
        private String message;
        private boolean enabled;

        public MacroEntry(@Nullable String id, @Nullable Keybind keybind, @Nullable String message, boolean enabled) {
            this.id = (id != null && !id.isBlank()) ? id : UUID.randomUUID().toString();
            this.keybind = keybind != null ? keybind : Keybind.none();
            this.message = sanitizeMessage(message);
            this.enabled = enabled;
        }

        public String getId() {
            return id;
        }

        public Keybind getKeybind() {
            return keybind;
        }

        public void setKeybind(@Nullable Keybind keybind) {
            this.keybind = keybind != null ? keybind : Keybind.none();
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(@Nullable String message) {
            this.message = sanitizeMessage(message);
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public void toggleEnabled() {
            this.enabled = !this.enabled;
        }
    }

    private final List<MacroEntry> macros = new ArrayList<>();
    private long lastSentTimestampMs = 0L;

    public AutoTextModule() {
        super(
                "auto_text",
                "fireclient.module.auto_text.name",
                "fireclient.module.auto_text.desc",
                ModuleCategory.UTILITY,
                ModuleIcon.AUTO_TEXT,
                Keybind.none(),
                false
        );
    }

    public List<MacroEntry> getMacros() {
        return Collections.unmodifiableList(macros);
    }

    public int getMacroCount() {
        return macros.size();
    }

    public boolean addMacro(Keybind keybind, String message) {
        if (macros.size() >= MAX_MACROS) {
            return false;
        }
        String clean = sanitizeMessage(message);
        if (clean.isEmpty()) {
            return false;
        }
        macros.add(new MacroEntry(UUID.randomUUID().toString(), keybind, clean, true));
        saveNow();
        return true;
    }

    public boolean updateMacro(String id, Keybind keybind, String message, boolean enabled) {
        String clean = sanitizeMessage(message);
        if (id == null || clean.isEmpty()) {
            return false;
        }
        for (MacroEntry entry : macros) {
            if (entry.getId().equals(id)) {
                entry.setKeybind(keybind);
                entry.setMessage(clean);
                entry.setEnabled(enabled);
                saveNow();
                return true;
            }
        }
        return false;
    }

    public boolean toggleMacro(String id) {
        if (id == null) {
            return false;
        }
        for (MacroEntry entry : macros) {
            if (entry.getId().equals(id)) {
                entry.toggleEnabled();
                saveNow();
                return true;
            }
        }
        return false;
    }

    public boolean deleteMacro(String id) {
        if (id == null) {
            return false;
        }
        boolean removed = macros.removeIf(e -> e.getId().equals(id));
        if (removed) {
            saveNow();
        }
        return removed;
    }

    public void loadMacrosSilent(List<MacroEntry> loaded) {
        macros.clear();
        if (loaded == null) {
            return;
        }
        for (MacroEntry entry : loaded) {
            if (macros.size() >= MAX_MACROS) {
                break;
            }
            if (entry != null && !entry.getMessage().isEmpty()) {
                macros.add(entry);
            }
        }
    }

    /**
     * Dispatched from FireClient#onKeyInput strictly on GLFW_PRESS when client.currentScreen == null.
     */
    public boolean handleKeyPress(MinecraftClient client, int keyCode) {
        if (!canTrigger(client)) {
            return false;
        }
        for (MacroEntry entry : macros) {
            if (entry.isEnabled() && entry.getKeybind().matchesKey(keyCode)) {
                return sendMacroNow(client, entry);
            }
        }
        return false;
    }

    /**
     * Dispatched from FireClient#onMouseButtonInput strictly on GLFW_PRESS when client.currentScreen == null.
     */
    public boolean handleMousePress(MinecraftClient client, int button) {
        if (!canTrigger(client)) {
            return false;
        }
        for (MacroEntry entry : macros) {
            if (entry.isEnabled() && entry.getKeybind().matchesMouse(button)) {
                return sendMacroNow(client, entry);
            }
        }
        return false;
    }

    private boolean canTrigger(@Nullable MinecraftClient client) {
        if (!LicenseManager.isAuthorized() || !isEnabled()) {
            return false;
        }
        if (client == null || client.currentScreen != null || client.player == null || client.world == null) {
            return false;
        }
        return client.getNetworkHandler() != null;
    }

    private boolean sendMacroNow(MinecraftClient client, MacroEntry entry) {
        long now = System.currentTimeMillis();
        if (now - lastSentTimestampMs < MIN_COOLDOWN_MS) {
            return false;
        }
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler == null) {
            return false;
        }
        String msg = entry.getMessage().trim();
        if (msg.isEmpty()) {
            return false;
        }

        lastSentTimestampMs = now;
        if (msg.startsWith("/")) {
            String cmd = msg.substring(1).trim();
            if (!cmd.isEmpty()) {
                handler.sendChatCommand(cmd);
                return true;
            }
            return false;
        } else {
            handler.sendChatMessage(msg);
            return true;
        }
    }

    public static String sanitizeMessage(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), MAX_MESSAGE_LENGTH));
        for (int i = 0; i < raw.length() && sb.length() < MAX_MESSAGE_LENGTH; i++) {
            char c = raw.charAt(i);
            if (!Character.isISOControl(c)) {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }
}
