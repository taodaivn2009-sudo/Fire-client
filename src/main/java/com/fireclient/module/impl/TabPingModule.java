package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;

/**
 * Tab List Ping module: replaces the vanilla 5-bar signal icon in PlayerListHud
 * with an exact numeric ping readout (e.g. 45ms) color-coded by latency:
 * - Green  (< 80ms)
 * - Yellow (< 180ms)
 * - Red    (>= 180ms)
 */
public final class TabPingModule extends Module {

    private final BooleanSetting showSuffix;
    private final BooleanSetting colorCoded;

    public TabPingModule() {
        super(
                "tab_ping",
                "fireclient.module.tab_ping.name",
                "fireclient.module.tab_ping.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.TAB_PING,
                Keybind.none(),
                false
        );

        this.showSuffix = addSetting(new BooleanSetting(
                "show_suffix",
                "fireclient.setting.tab_ping.show_suffix",
                true
        ));
        this.colorCoded = addSetting(new BooleanSetting(
                "color_coded",
                "fireclient.setting.tab_ping.color_coded",
                true
        ));
    }

    public String formatPing(int latencyMs) {
        int safe = Math.max(0, latencyMs);
        return showSuffix.isEnabled() ? (safe + "ms") : String.valueOf(safe);
    }

    public int resolvePingColor(int latencyMs) {
        if (!colorCoded.isEnabled()) {
            return 0xFFFFFFFF;
        }
        int safe = Math.max(0, latencyMs);
        if (safe < 80) {
            return 0xFF55FF55; // Green
        }
        if (safe < 180) {
            return 0xFFFFFF55; // Yellow
        }
        return 0xFFFF5555; // Red
    }
}
