package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Toggle Sprint PvP & HUD module: automatically keeps the player sprinting
 * while moving forward and renders a draggable Feather-style status badge.
 */
public final class ToggleSprintModule extends HudModule {

    private final BooleanSetting showHudText;
    private final ColorSetting textColor;

    public ToggleSprintModule() {
        super(
                "toggle_sprint",
                "fireclient.module.toggle_sprint.name",
                "fireclient.module.toggle_sprint.desc",
                ModuleIcon.SPRINT,
                Keybind.none(),
                true,
                0.015,
                0.02
        );

        this.showHudText = addSetting(new BooleanSetting(
                "show_hud_text",
                "fireclient.setting.toggle_sprint.show_hud",
                true
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.toggle_sprint.text_color",
                255, 255, 255, 255
        ));
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled() || client == null || client.player == null || client.world == null) {
            return;
        }
        if (client.currentScreen != null) {
            return;
        }
        if (client.player.input != null
                && client.player.input.movementForward > 0.0f
                && !client.player.isSneaking()
                && !client.player.horizontalCollision) {
            client.player.setSprinting(true);
        }
    }

    private String getDisplayLabel(MinecraftClient client, boolean editing) {
        LanguageManager lang = FireClient.getInstance().getLanguageManager();
        if (editing || isEnabled()) {
            return lang.tr("fireclient.hud.sprinting_toggled");
        }
        return lang.tr("fireclient.hud.sprinting_idle");
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        String text = getDisplayLabel(client, true);
        int textW = client != null && client.textRenderer != null ? client.textRenderer.getWidth(text) : 96;
        return Math.max(88, textW + 14);
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        return 18;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (!editing && !showHudText.isEnabled()) {
            return;
        }
        int w = getBaseWidth(client);
        int h = getBaseHeight(client);
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }
        String label = getDisplayLabel(client, editing);
        int textY = (h - client.textRenderer.fontHeight) / 2 + 1;
        context.drawTextWithShadow(client.textRenderer, label, 7, textY, resolveHudTextColor(textColor));
    }
}
