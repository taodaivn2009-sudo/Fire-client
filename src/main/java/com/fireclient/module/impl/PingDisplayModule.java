package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

/**
 * Draggable HUD displaying current player network latency from PlayerListEntry#getLatency().
 * Shows "Ping: 45 ms" in Multiplayer and "Ping: Local" (or hides) in Singleplayer.
 */
public final class PingDisplayModule extends HudModule {

    private final BooleanSetting hideInSingleplayer;
    private final BooleanSetting colorCoded;
    private final ColorSetting textColor;

    public PingDisplayModule() {
        super(
                "ping_display",
                "fireclient.module.ping_display.name",
                "fireclient.module.ping_display.desc",
                ModuleCategory.HUD,
                ModuleIcon.PING_DISPLAY,
                Keybind.none(),
                false,
                0.015,
                0.14
        );

        this.hideInSingleplayer = addSetting(new BooleanSetting(
                "hide_in_singleplayer",
                "fireclient.setting.ping_display.hide_in_singleplayer",
                false
        ));
        this.colorCoded = addSetting(new BooleanSetting(
                "color_coded",
                "fireclient.setting.ping_display.color_coded",
                true
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.ping_display.text_color",
                255, 255, 255, 255
        ));
    }

    private boolean isSingleplayerSession(MinecraftClient client) {
        return client == null || client.isInSingleplayer() || client.getCurrentServerEntry() == null;
    }

    private int readPlayerPing(MinecraftClient client) {
        if (client == null || client.player == null) {
            return -1;
        }
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler == null) {
            return -1;
        }
        PlayerListEntry entry = handler.getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : -1;
    }

    private int getLatencyColor(int pingMs) {
        if (!colorCoded.isEnabled()) {
            return resolveHudTextColor(textColor);
        }
        if (pingMs < 0) {
            return FireTheme.textSecondary();
        }
        if (pingMs < 80) {
            return 0xFF55FF55;
        }
        if (pingMs <= 150) {
            return 0xFFFFFF55;
        }
        if (pingMs <= 250) {
            return 0xFFFFAA33;
        }
        return 0xFFFF5555;
    }

    private String resolveDisplayText(MinecraftClient client, boolean editing) {
        if (editing && (client == null || client.player == null || isSingleplayerSession(client))) {
            return "Ping: 45 ms";
        }
        if (isSingleplayerSession(client)) {
            return "Ping: Local";
        }
        int ping = readPlayerPing(client);
        return ping >= 0 ? ("Ping: " + ping + " ms") : "Ping: ...";
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        String sample = "Ping: 120 ms";
        String live = resolveDisplayText(client, false);
        if (client != null && client.textRenderer != null) {
            int w = Math.max(client.textRenderer.getWidth(sample), client.textRenderer.getWidth(live));
            return Math.max(68, w + 16);
        }
        return 76;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        return 18;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null || client.textRenderer == null) {
            return;
        }
        boolean singleplayer = isSingleplayerSession(client);
        if (!editing && singleplayer && hideInSingleplayer.isEnabled()) {
            return;
        }

        int w = getBaseWidth(client);
        int h = getBaseHeight(client);
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }

        int textY = (h - client.textRenderer.fontHeight) / 2 + 1;
        String prefix = "Ping: ";
        String valueText;
        int valueColor;

        if (editing && (client.player == null || singleplayer)) {
            valueText = "45 ms";
            valueColor = getLatencyColor(45);
        } else if (singleplayer) {
            valueText = "Local";
            valueColor = colorCoded.isEnabled() ? 0xFF55FFAA : resolveHudTextColor(textColor);
        } else {
            int ping = readPlayerPing(client);
            valueText = ping >= 0 ? (ping + " ms") : "...";
            valueColor = getLatencyColor(ping);
        }

        int prefixW = client.textRenderer.getWidth(prefix);
        int totalW = prefixW + client.textRenderer.getWidth(valueText);
        int startX = (w - totalW) / 2;

        context.drawTextWithShadow(client.textRenderer, prefix, startX, textY, resolveHudTextColor(textColor));
        context.drawTextWithShadow(client.textRenderer, valueText, startX + prefixW, textY, valueColor);
    }
}
