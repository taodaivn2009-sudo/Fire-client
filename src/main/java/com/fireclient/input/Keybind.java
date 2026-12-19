package com.fireclient.input;

import com.fireclient.i18n.LanguageManager;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.Objects;

/**
 * Represents a FireClient input binding supporting keyboard keys, mouse buttons
 * (including Mouse 4 and Mouse 5), and unbound (NONE) state.
 */
public final class Keybind {

    public static final int UNBOUND_CODE = -1;

    private final int code;
    private final boolean mouse;

    private Keybind(int code, boolean mouse) {
        this.code = code;
        this.mouse = mouse;
    }

    public static Keybind none() {
        return new Keybind(UNBOUND_CODE, false);
    }

    public static Keybind ofKey(int keyCode) {
        if (keyCode < 0 || keyCode == GLFW.GLFW_KEY_UNKNOWN) {
            return none();
        }
        return new Keybind(keyCode, false);
    }

    public static Keybind ofMouse(int mouseButton) {
        if (mouseButton < 0) {
            return none();
        }
        return new Keybind(mouseButton, true);
    }

    public int getCode() {
        return code;
    }

    public boolean isMouse() {
        return mouse;
    }

    public boolean isUnbound() {
        return code == UNBOUND_CODE;
    }

    public boolean matchesKey(int keyCode) {
        return !mouse && code != UNBOUND_CODE && code == keyCode;
    }

    public boolean matchesMouse(int mouseButton) {
        return mouse && code != UNBOUND_CODE && code == mouseButton;
    }

    public boolean isCurrentlyDown(long windowHandle) {
        if (windowHandle == 0L || isUnbound()) {
            return false;
        }
        if (mouse) {
            return GLFW.glfwGetMouseButton(windowHandle, code) == GLFW.GLFW_PRESS;
        }
        return GLFW.glfwGetKey(windowHandle, code) == GLFW.GLFW_PRESS;
    }

    public String getDisplayName(LanguageManager lang) {
        if (isUnbound()) {
            return lang != null ? lang.tr("fireclient.ui.key_none") : "NONE";
        }
        if (mouse) {
            return switch (code) {
                case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "LMB";
                case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "RMB";
                case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "MMB";
                default -> "MOUSE " + (code + 1);
            };
        }
        return switch (code) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "CAPS";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_BACKSPACE -> "BACKSPACE";
            case GLFW.GLFW_KEY_INSERT -> "INS";
            case GLFW.GLFW_KEY_HOME -> "HOME";
            case GLFW.GLFW_KEY_END -> "END";
            case GLFW.GLFW_KEY_PAGE_UP -> "PGUP";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PGDN";
            case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN";
            case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            case GLFW.GLFW_KEY_GRAVE_ACCENT -> "`";
            default -> {
                if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F25) {
                    yield "F" + (code - GLFW.GLFW_KEY_F1 + 1);
                }
                if (code >= GLFW.GLFW_KEY_KP_0 && code <= GLFW.GLFW_KEY_KP_9) {
                    yield "NUM " + (code - GLFW.GLFW_KEY_KP_0);
                }
                String glfwName = GLFW.glfwGetKeyName(code, 0);
                if (glfwName != null && !glfwName.isBlank()) {
                    yield glfwName.toUpperCase(Locale.ROOT);
                }
                yield "KEY " + code;
            }
        };
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Keybind other)) {
            return false;
        }
        return code == other.code && mouse == other.mouse;
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, mouse);
    }
}
