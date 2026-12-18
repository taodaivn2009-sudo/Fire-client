package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers the latest Multiplayer ServerInfo and powers 1-click reconnect
 * (plus an optional 5-second auto-reconnect countdown, OFF by default) on DisconnectedScreen.
 */
public final class QuickReconnectModule extends Module {

    private static final long AUTO_RECONNECT_DELAY_MS = 5_000L;

    private final BooleanSetting autoReconnect;

    private boolean eventsRegistered = false;
    private volatile @Nullable ServerInfo lastServerInfo;

    private @Nullable Screen trackedDisconnectedScreen;
    private @Nullable ButtonWidget trackedReconnectButton;
    private @Nullable ButtonWidget trackedCancelButton;
    private long countdownDeadlineMs = 0L;
    private boolean countdownCancelled = false;

    public QuickReconnectModule() {
        super(
                "quick_reconnect",
                "fireclient.module.quick_reconnect.name",
                "fireclient.module.quick_reconnect.desc",
                ModuleCategory.UTILITY,
                ModuleIcon.QUICK_RECONNECT,
                Keybind.none(),
                true
        );

        // Default OFF to prevent accidental reconnect loops on banned/kicked sessions
        this.autoReconnect = addSetting(new BooleanSetting(
                "auto_reconnect",
                "fireclient.setting.quick_reconnect.auto_reconnect",
                false
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (eventsRegistered) {
            return;
        }
        eventsRegistered = true;

        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
            clearCountdownState();
            if (mc != null && !mc.isInSingleplayer()) {
                ServerInfo current = mc.getCurrentServerEntry();
                if (current != null && current.address != null && !current.address.isBlank()) {
                    this.lastServerInfo = current;
                }
            }
        });
    }

    @Override
    public void onDisable() {
        clearCountdownState();
    }

    public boolean hasLastServer() {
        ServerInfo info = this.lastServerInfo;
        return info != null && info.address != null && !info.address.isBlank();
    }

    public boolean isAutoReconnectEnabled() {
        return autoReconnect.isEnabled();
    }

    public @Nullable ServerInfo getLastServerInfo() {
        return lastServerInfo;
    }

    public void attachDisconnectedScreen(
            Screen disconnectedScreen,
            ButtonWidget reconnectButton,
            @Nullable ButtonWidget cancelButton
    ) {
        clearCountdownState();
        this.trackedDisconnectedScreen = disconnectedScreen;
        this.trackedReconnectButton = reconnectButton;
        this.trackedCancelButton = cancelButton;
        this.countdownCancelled = false;
        if (isEnabled() && autoReconnect.isEnabled() && hasLastServer()) {
            this.countdownDeadlineMs = System.currentTimeMillis() + AUTO_RECONNECT_DELAY_MS;
            updateCountdownButtonText(5);
        }
    }

    public void cancelAutoReconnectCountdown() {
        this.countdownCancelled = true;
        this.countdownDeadlineMs = 0L;
        if (trackedReconnectButton != null) {
            trackedReconnectButton.setMessage(Text.literal(getReconnectNowLabel()));
        }
        if (trackedCancelButton != null) {
            trackedCancelButton.visible = false;
            trackedCancelButton.active = false;
        }
    }

    public void clearCountdownState() {
        this.trackedDisconnectedScreen = null;
        this.trackedReconnectButton = null;
        this.trackedCancelButton = null;
        this.countdownDeadlineMs = 0L;
        this.countdownCancelled = false;
    }

    public void reconnectNow(@Nullable MinecraftClient client) {
        clearCountdownState();
        if (client == null || !LicenseManager.isAuthorized() || !isEnabled()) {
            return;
        }
        ServerInfo target = this.lastServerInfo;
        if (target == null || target.address == null || target.address.isBlank()) {
            return;
        }
        ServerAddress address = ServerAddress.parse(target.address.trim());
        Screen parentScreen = new MultiplayerScreen(new TitleScreen());
        client.execute(() -> ConnectScreen.connect(parentScreen, client, address, target, false, null));
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client == null || trackedDisconnectedScreen == null) {
            return;
        }
        if (client.currentScreen != trackedDisconnectedScreen) {
            clearCountdownState();
            return;
        }
        if (!isEnabled() || !autoReconnect.isEnabled() || countdownCancelled || countdownDeadlineMs <= 0L) {
            return;
        }
        long remainingMs = countdownDeadlineMs - System.currentTimeMillis();
        if (remainingMs <= 0L) {
            reconnectNow(client);
            return;
        }
        int remainingSec = Math.max(1, (int) Math.ceil(remainingMs / 1000.0));
        updateCountdownButtonText(remainingSec);
    }

    private void updateCountdownButtonText(int seconds) {
        if (trackedReconnectButton == null) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc != null ? fc.getLanguageManager() : null;
        String label = lang != null
                ? lang.tr("fireclient.quick_reconnect.countdown", seconds)
                : ("Kết nối lại sau " + seconds + "s...");
        trackedReconnectButton.setMessage(Text.literal(label));
    }

    public String getReconnectNowLabel() {
        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc != null ? fc.getLanguageManager() : null;
        return lang != null ? lang.tr("fireclient.quick_reconnect.button") : "Kết nối lại ngay";
    }

    public String getCancelAutoLabel() {
        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc != null ? fc.getLanguageManager() : null;
        return lang != null ? lang.tr("fireclient.quick_reconnect.cancel_auto") : "Hủy tự kết nối lại";
    }
}
