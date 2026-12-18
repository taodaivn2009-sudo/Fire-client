package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.StringSetting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Automatic end-of-game GG messenger.
 * Strictly listens to server system messages (ClientReceiveMessageEvents.GAME) only,
 * ignores player chat and ActionBar overlays, enforces a 15-second cooldown,
 * and waits 800-1300ms randomly before sending the customizable chat message.
 */
public final class AutoGgModule extends Module {

    private static final long COOLDOWN_MS = 15_000L;
    private static final int DELAY_MIN_MS = 800;
    private static final int DELAY_MAX_MS = 1300;

    private static final String[] GAME_END_KEYWORDS = new String[]{
            "1st killer",
            "winner",
            "game over",
            "victory",
            "chiến thắng",
            "trận đấu kết thúc"
    };

    private final StringSetting ggMessage;
    private final AtomicLong sessionToken = new AtomicLong(0L);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "FireClient-AutoGG");
        thread.setDaemon(true);
        return thread;
    });

    private boolean eventsRegistered = false;
    private volatile long lastSentTimestampMs = 0L;
    private volatile boolean pendingSend = false;

    public AutoGgModule() {
        super(
                "auto_gg",
                "fireclient.module.auto_gg.name",
                "fireclient.module.auto_gg.desc",
                ModuleCategory.UTILITY,
                ModuleIcon.AUTO_GG,
                Keybind.none(),
                false
        );

        this.ggMessage = addSetting(new StringSetting(
                "gg_message",
                "fireclient.setting.auto_gg.message",
                "gg",
                48
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (eventsRegistered) {
            return;
        }
        eventsRegistered = true;

        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> resetSessionState());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> resetSessionState());

        // Strictly listen to server GAME system messages only — never player CHAT
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (message == null || overlay) {
                return;
            }
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null) {
                return;
            }
            onServerSystemMessage(mc, message);
        });
    }

    @Override
    public void onDisable() {
        resetSessionState();
    }

    @Override
    public void onShutdown(MinecraftClient client) {
        resetSessionState();
        scheduler.shutdownNow();
    }

    private void resetSessionState() {
        sessionToken.incrementAndGet();
        this.pendingSend = false;
    }

    private void onServerSystemMessage(MinecraftClient client, Text message) {
        if (!LicenseManager.isAuthorized() || !isEnabled()) {
            return;
        }
        if (client.player == null || client.getNetworkHandler() == null) {
            return;
        }
        if (pendingSend) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastSentTimestampMs < COOLDOWN_MS) {
            return;
        }

        String plain = stripFormattingLowercase(message.getString());
        if (plain.isEmpty() || !matchesGameEnd(plain)) {
            return;
        }

        scheduleAutoGg(client);
    }

    private void scheduleAutoGg(MinecraftClient client) {
        pendingSend = true;
        long expectedToken = sessionToken.get();
        int delayMs = ThreadLocalRandom.current().nextInt(DELAY_MIN_MS, DELAY_MAX_MS + 1);

        scheduler.schedule(() -> {
            if (sessionToken.get() != expectedToken) {
                return;
            }
            client.execute(() -> {
                pendingSend = false;
                if (sessionToken.get() != expectedToken) {
                    return;
                }
                if (!LicenseManager.isAuthorized() || !isEnabled()) {
                    return;
                }
                long now = System.currentTimeMillis();
                if (now - lastSentTimestampMs < COOLDOWN_MS) {
                    return;
                }
                ClientPlayNetworkHandler handler = client.getNetworkHandler();
                if (handler == null || client.player == null) {
                    return;
                }
                String textToSend = sanitizeOutgoingMessage(ggMessage.getNonBlankOrDefault());
                if (textToSend.isEmpty()) {
                    return;
                }
                lastSentTimestampMs = now;
                handler.sendChatMessage(textToSend);
            });
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private static String sanitizeOutgoingMessage(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1).trim();
        }
        return trimmed;
    }

    private static boolean matchesGameEnd(String plainLower) {
        for (String keyword : GAME_END_KEYWORDS) {
            if (plainLower.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static String stripFormattingLowercase(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String stripped = Formatting.strip(raw);
        if (stripped == null) {
            stripped = raw;
        }
        stripped = stripped.replaceAll("\u00A7[0-9a-fk-orA-FK-OR]", "");
        return stripped.toLowerCase(Locale.ROOT);
    }
}
