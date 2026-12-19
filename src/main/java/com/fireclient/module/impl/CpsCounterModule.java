package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.event.EventManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Draggable CPS Counter HUD module tracking live Left & Right Mouse Button clicks per second.
 */
public final class CpsCounterModule extends HudModule {

    private final BooleanSetting showRmb;
    private final BooleanSetting showLabel;
    private final ColorSetting textColor;

    public CpsCounterModule() {
        super(
                "cps_counter",
                "fireclient.module.cps_counter.name",
                "fireclient.module.cps_counter.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.CPS,
                Keybind.none(),
                true,
                0.015,
                0.08
        );

        this.showRmb = addSetting(new BooleanSetting(
                "show_rmb",
                "fireclient.setting.cps.show_rmb",
                true
        ));
        this.showLabel = addSetting(new BooleanSetting(
                "show_label",
                "fireclient.setting.cps.show_label",
                true
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.cps.text_color",
                255, 255, 255, 255
        ));
    }

    private String formatCps(boolean editing) {
        int lmb = 0;
        int rmb = 0;
        FireClient fc = FireClient.getInstance();
        if (fc != null && fc.getEventManager() != null) {
            EventManager em = fc.getEventManager();
            lmb = em.getLeftCps();
            rmb = em.getRightCps();
        }
        if (editing && lmb == 0 && rmb == 0) {
            lmb = 12;
            rmb = 8;
        }
        String nums = showRmb.isEnabled() ? (lmb + " | " + rmb) : Integer.toString(lmb);
        return showLabel.isEnabled() ? (nums + " CPS") : nums;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        String sample = showRmb.isEnabled()
                ? (showLabel.isEnabled() ? "18 | 18 CPS" : "18 | 18")
                : (showLabel.isEnabled() ? "18 CPS" : "18");
        int w = client != null && client.textRenderer != null ? client.textRenderer.getWidth(sample) : 64;
        return Math.max(54, w + 14);
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        return 18;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        int w = getBaseWidth(client);
        int h = getBaseHeight(client);
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }
        String label = formatCps(editing);
        int textY = (h - client.textRenderer.fontHeight) / 2 + 1;
        context.drawCenteredTextWithShadow(client.textRenderer, label, w / 2, textY, resolveHudTextColor(textColor));
    }
}
