package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.autologin.AutoLoginStorage;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.ui.AutoLoginScreen;
import com.fireclient.ui.FireClientScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.ProgressScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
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
 * Automatic & semi-automatic (Ctrl + V / fallback KeyBinding) crack-server login module.
 *
 * Safeguards:
 * - Strictly gated on LicenseManager.isAuthorized(), module enabled, and Multiplayer server connection.
 * - Listens ONLY to server system messages (ClientReceiveMessageEvents.GAME), never player CHAT.
 * - Immediately cancels auto-send for the session if a server verification GUI or Captcha/Anti-Bot
 *   message is detected, displaying a client-side ActionBar prompt to use Ctrl + V once finished.
 * - Auto-send runs only within the first 20s with a 900ms-1400ms randomized delay and final GUI re-check.
 * - Manual Ctrl + V (and optional Minecraft KeyBinding for mobile/touch) works within 60s of join
 *   and strictly when client.currentScreen == null so paste inside chat/GUIs is never hijacked.
 * - Never prints passwords or login commands to any log or stdout.
 */
public final class AutoLoginModule extends Module {

    private static final long AUTO_WINDOW_MS = 20_000L;
    private static final long MANUAL_WINDOW_MS = 60_000L;
    private static final int AUTO_DELAY_MIN_MS = 900;
    private static final int AUTO_DELAY_MAX_MS = 1400;

    private static final String[] CAPTCHA_KEYWORDS = new String[]{
            "captcha",
            "xác minh",
            "mã xác nhận",
            "verify",
            "anti-bot",
            "antibot",
            "chọn vật phẩm"
    };

    private static final String[] LOGIN_PROMPT_KEYWORDS = new String[]{
            "/login",
            "/l ",
            "/dn",
            "đăng nhập",
            "please login",
            "vui lòng đăng nhập"
    };

    private final AutoLoginStorage storage = new AutoLoginStorage();
    private final AtomicLong sessionToken = new AtomicLong(0L);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "FireClient-AutoLogin");
        thread.setDaemon(true);
        return thread;
    });

    private KeyBinding manualFallbackKeyBinding;
    private boolean eventsRegistered = false;

    private volatile long joinTimestamp = 0L;
    private volatile boolean hasLoggedInThisSession = false;
    private volatile boolean blockedByCaptchaOrGui = false;
    private volatile boolean pendingAutoSend = false;
    private volatile boolean captchaNotifiedThisSession = false;

    public AutoLoginModule() {
        super(
                "auto_login",
                "fireclient.module.auto_login.name",
                "fireclient.module.auto_login.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.AUTO_LOGIN,
                Keybind.none(),
                true
        );
    }

    public AutoLoginStorage getStorage() {
        return storage;
    }

    @Override
    public void onInit(FireClient client) {
        if (eventsRegistered) {
            return;
        }
        eventsRegistered = true;

        this.manualFallbackKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fireclient.autologin_manual",
                InputUtil.Type.KEYSYM,
                InputUtil.UNKNOWN_KEY.getCode(),
                "category.fireclient"
        ));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
            sessionToken.incrementAndGet();
            this.joinTimestamp = System.currentTimeMillis();
            this.hasLoggedInThisSession = false;
            this.blockedByCaptchaOrGui = false;
            this.pendingAutoSend = false;
            this.captchaNotifiedThisSession = false;
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> resetSessionState());

        // Strictly listen to server system messages (GAME), completely ignoring player CHAT
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (message == null) {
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
        this.joinTimestamp = 0L;
        this.hasLoggedInThisSession = false;
        this.blockedByCaptchaOrGui = false;
        this.pendingAutoSend = false;
        this.captchaNotifiedThisSession = false;
    }

    private boolean isRuntimeEligible(@Nullable MinecraftClient client) {
        if (client == null || !LicenseManager.isAuthorized() || !isEnabled()) {
            return false;
        }
        return client.getCurrentServerEntry() != null
                && client.getNetworkHandler() != null
                && this.joinTimestamp > 0L;
    }

    private @Nullable AutoLoginStorage.AutoLoginEntry getCurrentServerEntryCredential(@Nullable MinecraftClient client) {
        if (client == null) {
            return null;
        }
        ServerInfo serverInfo = client.getCurrentServerEntry();
        if (serverInfo == null || serverInfo.address == null || serverInfo.address.isBlank()) {
            return null;
        }
        String username = AutoLoginStorage.getCurrentAccountUsername();
        return storage.getEntry(serverInfo.address, username);
    }

    public static @Nullable String getCurrentNormalizedServerIp(@Nullable MinecraftClient client) {
        if (client == null) {
            return null;
        }
        ServerInfo info = client.getCurrentServerEntry();
        if (info == null || info.address == null || info.address.isBlank()) {
            return null;
        }
        String normalized = AutoLoginStorage.normalizeServerAddress(info.address);
        return normalized.isEmpty() ? null : normalized;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isRuntimeEligible(client)) {
            while (manualFallbackKeyBinding != null && manualFallbackKeyBinding.wasPressed()) {
                // Discard stale presses outside active multiplayer sessions
            }
            return;
        }

        // Check fallback Minecraft KeyBinding (useful on mobile/touch or custom key setup)
        while (manualFallbackKeyBinding != null && manualFallbackKeyBinding.wasPressed()) {
            tryManualLogin(client);
        }

        if (hasLoggedInThisSession) {
            return;
        }

        long elapsed = System.currentTimeMillis() - joinTimestamp;
        if (!blockedByCaptchaOrGui && elapsed <= AUTO_WINDOW_MS) {
            if (isServerBlockingScreen(client.currentScreen)) {
                AutoLoginStorage.AutoLoginEntry entry = getCurrentServerEntryCredential(client);
                if (entry != null) {
                    triggerCaptchaOrGuiBlock(client);
                }
            }
        }
    }

    /**
     * Triggered from KeyboardMixin/FireClient on Ctrl + V strictly when client.currentScreen == null.
     */
    public boolean handleCtrlV(MinecraftClient client) {
        return tryManualLogin(client);
    }

    /**
     * Manual login shortcut within the first 60 seconds after joining a server.
     * Strictly requires client.currentScreen == null so paste inside chat/GUIs is never hijacked.
     */
    public boolean tryManualLogin(@Nullable MinecraftClient client) {
        if (!isRuntimeEligible(client) || client.currentScreen != null) {
            return false;
        }
        if (hasLoggedInThisSession) {
            return false;
        }
        long elapsed = System.currentTimeMillis() - joinTimestamp;
        if (elapsed < 0L || elapsed > MANUAL_WINDOW_MS) {
            return false;
        }
        AutoLoginStorage.AutoLoginEntry entry = getCurrentServerEntryCredential(client);
        if (entry == null) {
            return false;
        }
        return sendLoginCommandNow(client, entry, false);
    }

    private void onServerSystemMessage(MinecraftClient client, Text message) {
        if (!isRuntimeEligible(client) || hasLoggedInThisSession) {
            return;
        }

        String plain = stripFormattingLowercase(message.getString());
        if (plain.isEmpty()) {
            return;
        }

        AutoLoginStorage.AutoLoginEntry entry = getCurrentServerEntryCredential(client);
        if (entry == null) {
            return;
        }

        // 1. Detect Captcha / Anti-Bot system messages first and halt auto-send for the session
        if (!blockedByCaptchaOrGui && containsAny(plain, CAPTCHA_KEYWORDS)) {
            triggerCaptchaOrGuiBlock(client);
            return;
        }

        // 2. If server opened a verification GUI, halt auto-send immediately
        if (!blockedByCaptchaOrGui && isServerBlockingScreen(client.currentScreen)) {
            triggerCaptchaOrGuiBlock(client);
            return;
        }

        // 3. Auto-send mode within the first 20 seconds when not blocked and autoSend is enabled
        long elapsed = System.currentTimeMillis() - joinTimestamp;
        if (elapsed > AUTO_WINDOW_MS || blockedByCaptchaOrGui || pendingAutoSend || !entry.isAutoSend()) {
            return;
        }

        if (matchesLoginPrompt(plain, entry.getCommand())) {
            scheduleAutoSend(client, entry);
        }
    }

    private void scheduleAutoSend(MinecraftClient client, AutoLoginStorage.AutoLoginEntry entry) {
        if (pendingAutoSend || hasLoggedInThisSession || blockedByCaptchaOrGui) {
            return;
        }
        pendingAutoSend = true;
        long expectedToken = sessionToken.get();
        int delayMs = ThreadLocalRandom.current().nextInt(AUTO_DELAY_MIN_MS, AUTO_DELAY_MAX_MS + 1);

        scheduler.schedule(() -> {
            if (sessionToken.get() != expectedToken) {
                return;
            }
            client.execute(() -> {
                pendingAutoSend = false;
                if (sessionToken.get() != expectedToken) {
                    return;
                }
                if (!isRuntimeEligible(client) || hasLoggedInThisSession || blockedByCaptchaOrGui) {
                    return;
                }
                // Final check that no GUI or Captcha screen opened during the random delay
                if (client.currentScreen != null) {
                    if (isServerBlockingScreen(client.currentScreen)) {
                        triggerCaptchaOrGuiBlock(client);
                    }
                    return;
                }
                AutoLoginStorage.AutoLoginEntry latest = getCurrentServerEntryCredential(client);
                if (latest == null || !latest.isAutoSend()) {
                    return;
                }
                sendLoginCommandNow(client, latest, true);
            });
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private boolean sendLoginCommandNow(
            MinecraftClient client,
            AutoLoginStorage.AutoLoginEntry entry,
            boolean automatic
    ) {
        ClientPlayNetworkHandler networkHandler = client.getNetworkHandler();
        if (networkHandler == null || hasLoggedInThisSession) {
            return false;
        }
        String command = AutoLoginStorage.sanitizeCommand(entry.getCommand());
        String password = AutoLoginStorage.sanitizePassword(entry.getPassword());
        if (command.isEmpty() || password.isEmpty()) {
            return false;
        }

        hasLoggedInThisSession = true;
        pendingAutoSend = false;
        // Never log command or password
        networkHandler.sendChatCommand(command + " " + password);

        FireClient fc = FireClient.getInstance();
        if (fc != null && fc.getLanguageManager() != null) {
            String key = automatic ? "fireclient.autologin.sent_auto" : "fireclient.autologin.sent_manual";
            showActionBar(client, fc.getLanguageManager().tr(key));
        }
        return true;
    }

    private void triggerCaptchaOrGuiBlock(MinecraftClient client) {
        this.blockedByCaptchaOrGui = true;
        this.pendingAutoSend = false;
        if (!this.captchaNotifiedThisSession) {
            this.captchaNotifiedThisSession = true;
            FireClient fc = FireClient.getInstance();
            String msg = (fc != null && fc.getLanguageManager() != null)
                    ? fc.getLanguageManager().tr("fireclient.autologin.captcha_detected")
                    : "Phát hiện GUI/Captcha - Xong hãy bấm Ctrl + V để đăng nhập";
            showActionBar(client, msg);
        }
    }

    private static void showActionBar(MinecraftClient client, String message) {
        Text text = Text.literal(message);
        if (client.player != null) {
            client.player.sendMessage(text, true);
        } else if (client.inGameHud != null) {
            client.inGameHud.setOverlayMessage(text, false);
        }
    }

    private static boolean isServerBlockingScreen(@Nullable Screen screen) {
        if (screen == null) {
            return false;
        }
        // Ignore transient Minecraft connection/terrain loading screens and FireClient's own settings screens
        if (screen instanceof DownloadingTerrainScreen
                || screen instanceof ProgressScreen
                || screen instanceof ConnectScreen
                || screen instanceof MessageScreen
                || screen instanceof FireClientScreen
                || screen instanceof AutoLoginScreen
                || screen.getClass().getSimpleName().contains("Reconfiguring")) {
            return false;
        }
        return true;
    }

    private static String stripFormattingLowercase(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String stripped = Formatting.strip(raw);
        if (stripped == null) {
            stripped = raw;
        }
        stripped = stripped.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
        return stripped.toLowerCase(Locale.ROOT);
    }

    private static boolean containsAny(String haystack, String[] needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesLoginPrompt(String plainLower, String savedCommand) {
        if (containsAny(plainLower, LOGIN_PROMPT_KEYWORDS)) {
            return true;
        }
        if (savedCommand != null && !savedCommand.isBlank()) {
            String customSlash = "/" + savedCommand.toLowerCase(Locale.ROOT);
            return plainLower.contains(customSlash + " ") || plainLower.endsWith(customSlash);
        }
        return false;
    }
}
