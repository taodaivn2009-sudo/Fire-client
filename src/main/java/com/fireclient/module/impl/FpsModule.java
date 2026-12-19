package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Draggable FPS Counter HUD module rendering real-time framerate.
 */
public final class FpsModule extends HudModule {

    private final ColorSetting textColor;

    public FpsModule() {
        super(
                "fps_counter",
                "fireclient.module.fps.name",
                "fireclient.module.fps.desc",
                ModuleIcon.FPS,
                Keybind.none(),
                true,
                0.985,
                0.02
        );

        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.fps.text_color",
                255, 255, 255, 255
        ));
    }

    private String getLabel(MinecraftClient client, boolean editing) {
        int fps = client != null ? client.getCurrentFps() : 0;
        if (editing && fps <= 0) {
            fps = 240;
        }
        return FireClient.getInstance().getLanguageManager().tr("fireclient.hud.fps_format", fps);
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        String label = getLabel(client, true);
        int textW = client != null && client.textRenderer != null ? client.textRenderer.getWidth(label) : 48;
        return Math.max(56, textW + 14);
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
        String label = getLabel(client, editing);
        int textY = (h - client.textRenderer.fontHeight) / 2 + 1;
        context.drawCenteredTextWithShadow(client.textRenderer, label, w / 2, textY, resolveHudTextColor(textColor));
    }
}
