package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import net.minecraft.world.biome.Biome;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Unified draggable System HUD displaying real-time clock, session playtime,
 * JVM RAM usage, current biome name, and current Multiplayer server IP.
 */
public final class SystemHudModule extends HudModule {

    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final BooleanSetting showClock;
    private final BooleanSetting showPlaytime;
    private final BooleanSetting showRam;
    private final BooleanSetting showBiome;
    private final BooleanSetting showServerIp;
    private final ColorSetting textColor;

    private boolean eventsRegistered = false;
    private long sessionStartMs = 0L;

    public SystemHudModule() {
        super(
                "system_hud",
                "fireclient.module.system_hud.name",
                "fireclient.module.system_hud.desc",
                ModuleCategory.HUD,
                ModuleIcon.SYSTEM_HUD,
                Keybind.none(),
                false,
                0.015,
                0.22
        );

        this.showClock = addSetting(new BooleanSetting(
                "show_clock",
                "fireclient.setting.system_hud.show_clock",
                true
        ));
        this.showPlaytime = addSetting(new BooleanSetting(
                "show_playtime",
                "fireclient.setting.system_hud.show_playtime",
                true
        ));
        this.showRam = addSetting(new BooleanSetting(
                "show_ram",
                "fireclient.setting.system_hud.show_ram",
                true
        ));
        this.showBiome = addSetting(new BooleanSetting(
                "show_biome",
                "fireclient.setting.system_hud.show_biome",
                true
        ));
        this.showServerIp = addSetting(new BooleanSetting(
                "show_server_ip",
                "fireclient.setting.system_hud.show_server_ip",
                true
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.system_hud.text_color",
                255, 255, 255, 255
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (eventsRegistered) {
            return;
        }
        eventsRegistered = true;

        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) ->
                this.sessionStartMs = System.currentTimeMillis()
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) ->
                this.sessionStartMs = 0L
        );
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client != null && client.world != null && sessionStartMs == 0L) {
            sessionStartMs = System.currentTimeMillis();
        }
    }

    private List<String> buildLines(MinecraftClient client, boolean editing) {
        List<String> lines = new ArrayList<>(5);

        if (showClock.isEnabled()) {
            lines.add("Clock: " + LocalTime.now().format(CLOCK_FORMAT));
        }

        if (showPlaytime.isEnabled()) {
            long elapsedSec;
            if (editing && sessionStartMs == 0L) {
                elapsedSec = 5050L; // 01:24:10 preview
            } else {
                long start = sessionStartMs > 0L ? sessionStartMs : System.currentTimeMillis();
                elapsedSec = Math.max(0L, (System.currentTimeMillis() - start) / 1000L);
            }
            lines.add("Playtime: " + formatDuration(elapsedSec));
        }

        if (showRam.isEnabled()) {
            Runtime rt = Runtime.getRuntime();
            long maxBytes = Math.max(1L, rt.maxMemory());
            long usedBytes = Math.max(0L, rt.totalMemory() - rt.freeMemory());
            long usedMb = usedBytes / (1024L * 1024L);
            long maxMb = Math.max(1L, maxBytes / (1024L * 1024L));
            int pct = (int) Math.min(100L, Math.round((usedBytes * 100.0) / maxBytes));
            lines.add("RAM: " + usedMb + " / " + maxMb + " MB (" + pct + "%)");
        }

        if (showBiome.isEnabled()) {
            lines.add("Biome: " + resolveBiomeName(client, editing));
        }

        if (showServerIp.isEnabled()) {
            ServerInfo server = client != null ? client.getCurrentServerEntry() : null;
            boolean multiplayer = client != null && !client.isInSingleplayer()
                    && server != null && server.address != null && !server.address.isBlank();
            if (multiplayer) {
                lines.add("IP: " + server.address.trim());
            } else if (editing) {
                lines.add("IP: play.fireclient.vn");
            }
        }

        return lines;
    }

    private static String formatDuration(long totalSeconds) {
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    private static String resolveBiomeName(MinecraftClient client, boolean editing) {
        if (client == null || client.world == null || client.player == null) {
            return editing ? "Plains" : "-";
        }
        try {
            RegistryEntry<Biome> entry = client.world.getBiome(client.player.getBlockPos());
            Identifier id = entry.getKey().map(key -> key.getValue()).orElse(null);
            if (id == null) {
                return "Unknown";
            }
            String langKey = "biome." + id.getNamespace() + "." + id.getPath();
            Language language = Language.getInstance();
            if (language != null && language.hasTranslation(langKey)) {
                return language.get(langKey);
            }
            return formatIdentifierName(id.getPath());
        } catch (Throwable ignored) {
            return "Unknown";
        }
    }

    private static String formatIdentifierName(String path) {
        if (path == null || path.isEmpty()) {
            return "Unknown";
        }
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder(path.length());
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return sb.length() > 0 ? sb.toString() : path;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        List<String> lines = buildLines(client, true);
        if (lines.isEmpty()) {
            return 90;
        }
        int maxW = 84;
        if (client != null && client.textRenderer != null) {
            for (String line : lines) {
                maxW = Math.max(maxW, client.textRenderer.getWidth(line));
            }
        }
        return maxW + 14;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        List<String> lines = buildLines(client, false);
        int count = lines.isEmpty() ? 1 : lines.size();
        return count * 11 + 8;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null || client.textRenderer == null) {
            return;
        }
        List<String> lines = buildLines(client, editing);
        if (lines.isEmpty()) {
            if (!editing) {
                return;
            }
            lines = List.of("System HUD");
        }

        int w = 84;
        for (String line : lines) {
            w = Math.max(w, client.textRenderer.getWidth(line));
        }
        w += 14;
        int h = lines.size() * 11 + 8;

        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }

        int col = resolveHudTextColor(textColor);
        int y = 5;
        for (String line : lines) {
            context.drawTextWithShadow(client.textRenderer, line, 7, y, col);
            y += 11;
        }
    }
}
