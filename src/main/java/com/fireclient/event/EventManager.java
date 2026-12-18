package com.fireclient.event;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Centralized lightweight client-side event bus for FireClient.
 * Dispatches mouse clicks (with rolling 1-second CPS tracking), entity attacks,
 * block mining start events, and world disconnect cleanup with zero duplicate hooks.
 */
public final class EventManager {

    @FunctionalInterface
    public interface MouseClickListener {
        void onMouseClick(int button, boolean pressed, long timestampMs);
    }

    @FunctionalInterface
    public interface EntityAttackListener {
        void onEntityAttack(MinecraftClient client, Entity target);
    }

    @FunctionalInterface
    public interface BlockAttackListener {
        void onBlockAttack(MinecraftClient client, BlockPos pos, Direction direction);
    }

    @FunctionalInterface
    public interface DisconnectListener {
        void onDisconnect(MinecraftClient client);
    }

    private final List<MouseClickListener> mouseClickListeners = new CopyOnWriteArrayList<>();
    private final List<EntityAttackListener> entityAttackListeners = new CopyOnWriteArrayList<>();
    private final List<BlockAttackListener> blockAttackListeners = new CopyOnWriteArrayList<>();
    private final List<DisconnectListener> disconnectListeners = new CopyOnWriteArrayList<>();

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();

    private volatile boolean leftMouseDown = false;
    private volatile boolean rightMouseDown = false;

    public void registerMouseClickListener(MouseClickListener listener) {
        if (listener != null && !mouseClickListeners.contains(listener)) {
            mouseClickListeners.add(listener);
        }
    }

    public void registerEntityAttackListener(EntityAttackListener listener) {
        if (listener != null && !entityAttackListeners.contains(listener)) {
            entityAttackListeners.add(listener);
        }
    }

    public void registerBlockAttackListener(BlockAttackListener listener) {
        if (listener != null && !blockAttackListeners.contains(listener)) {
            blockAttackListeners.add(listener);
        }
    }

    public void registerDisconnectListener(DisconnectListener listener) {
        if (listener != null && !disconnectListeners.contains(listener)) {
            disconnectListeners.add(listener);
        }
    }

    public void onMouseButton(int button, int action) {
        boolean pressed = action == GLFW.GLFW_PRESS;
        boolean released = action == GLFW.GLFW_RELEASE;
        if (!pressed && !released) {
            return;
        }
        long now = System.currentTimeMillis();
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            leftMouseDown = pressed;
            if (pressed) {
                synchronized (leftClicks) {
                    leftClicks.addLast(now);
                    pruneOldClicks(leftClicks, now);
                }
            }
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            rightMouseDown = pressed;
            if (pressed) {
                synchronized (rightClicks) {
                    rightClicks.addLast(now);
                    pruneOldClicks(rightClicks, now);
                }
            }
        }
        for (MouseClickListener listener : mouseClickListeners) {
            listener.onMouseClick(button, pressed, now);
        }
    }

    public void onEntityAttack(MinecraftClient client, Entity target) {
        if (client == null || target == null) {
            return;
        }
        for (EntityAttackListener listener : entityAttackListeners) {
            listener.onEntityAttack(client, target);
        }
    }

    public void onBlockAttack(MinecraftClient client, BlockPos pos, Direction direction) {
        if (client == null || pos == null) {
            return;
        }
        for (BlockAttackListener listener : blockAttackListeners) {
            listener.onBlockAttack(client, pos, direction);
        }
    }

    public void onDisconnect(MinecraftClient client) {
        clearClickHistory();
        for (DisconnectListener listener : disconnectListeners) {
            listener.onDisconnect(client);
        }
    }

    public int getLeftCps() {
        long now = System.currentTimeMillis();
        synchronized (leftClicks) {
            pruneOldClicks(leftClicks, now);
            return leftClicks.size();
        }
    }

    public int getRightCps() {
        long now = System.currentTimeMillis();
        synchronized (rightClicks) {
            pruneOldClicks(rightClicks, now);
            return rightClicks.size();
        }
    }

    public boolean isLeftMouseDown() {
        return leftMouseDown;
    }

    public boolean isRightMouseDown() {
        return rightMouseDown;
    }

    public void clearClickHistory() {
        leftMouseDown = false;
        rightMouseDown = false;
        synchronized (leftClicks) {
            leftClicks.clear();
        }
        synchronized (rightClicks) {
            rightClicks.clear();
        }
    }

    private static void pruneOldClicks(Deque<Long> deque, long nowMs) {
        long cutoff = nowMs - 1000L;
        while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
            deque.pollFirst();
        }
    }
}
