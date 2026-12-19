package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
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
 * Toggle Sneak HUD module: tap the Sneak key once to toggle crouch, tap again to stand up.
 *
 * STRICT ANTI-BAN SAFEGUARD (GrimAC / Vulcan):
 * Whenever client.currentScreen != null (inventory, chest, crafting table, chat, or pause menu),
 * forced sneaking is immediately suppressed so no illegal sneak state is ever sent while inside a GUI.
 */
public final class ToggleSneakModule extends HudModule {

    private final BooleanSetting showHudText;
    private final ColorSetting textColor;

    private boolean sneakToggled = false;
    private boolean wasSneakKeyDown = false;

    public ToggleSneakModule() {
        super(
                "toggle_sneak",
                "fireclient.module.toggle_sneak.name",
                "fireclient.module.toggle_sneak.desc",
                ModuleCategory.HUD,
                ModuleIcon.TOGGLE_SNEAK,
                Keybind.none(),
                false,
                0.015,
                0.06
        );

        this.showHudText = addSetting(new BooleanSetting(
                "show_hud_text",
                "fireclient.setting.toggle_sneak.show_hud",
                true
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.toggle_sneak.text_color",
                255, 255, 255, 255
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerDisconnectListener(mc -> resetSneakState());
        }
    }

    @Override
    public void onDisable() {
        resetSneakState();
    }

    private void resetSneakState() {
        this.sneakToggled = false;
        this.wasSneakKeyDown = false;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled() || client == null || client.player == null || client.options == null) {
            resetSneakState();
            return;
        }
        // Strictly ignore sneak key toggling while any screen/GUI is open
        if (client.currentScreen != null) {
            wasSneakKeyDown = false;
            return;
        }
        // Do not latch sneak while flying or riding a mount/vehicle
        if (client.player.getAbilities().flying || client.player.hasVehicle()) {
            sneakToggled = false;
            wasSneakKeyDown = client.options.sneakKey.isPressed();
            return;
        }

        boolean keyDown = client.options.sneakKey.isPressed();
        if (keyDown && !wasSneakKeyDown) {
            sneakToggled = !sneakToggled;
        }
        wasSneakKeyDown = keyDown;
    }

    /**
     * Checked by KeyboardInputMixin#tick().
     * STRICTLY returns false whenever client.currentScreen != null to prevent GrimAC/Vulcan flags.
     */
    public boolean shouldForceSneak(MinecraftClient client) {
        if (!isEnabled() || !sneakToggled || client == null || client.player == null) {
            return false;
        }
        if (client.currentScreen != null) {
            return false;
        }
        if (client.player.getAbilities().flying || client.player.hasVehicle()) {
            return false;
        }
        return true;
    }

    public boolean isSneakToggled() {
        return sneakToggled;
    }

    private String getDisplayLabel(MinecraftClient client, boolean editing) {
        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc != null ? fc.getLanguageManager() : null;
        if (editing || shouldForceSneak(client)) {
            return lang != null ? lang.tr("fireclient.hud.sneaking_toggled") : "[Sneaking (Toggled)]";
        }
        if (sneakToggled && client != null && client.currentScreen != null) {
            return lang != null ? lang.tr("fireclient.hud.sneaking_paused") : "[Sneaking (GUI Paused)]";
        }
        return "";
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc != null ? fc.getLanguageManager() : null;
        String sample = lang != null ? lang.tr("fireclient.hud.sneaking_toggled") : "[Sneaking (Toggled)]";
        int textW = client != null && client.textRenderer != null ? client.textRenderer.getWidth(sample) : 108;
        return Math.max(96, textW + 14);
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
        if (!editing && !showHudText.isEnabled()) {
            return;
        }
        String label = getDisplayLabel(client, editing);
        if (!editing && label.isEmpty()) {
            return;
        }

        int w = getBaseWidth(client);
        int h = getBaseHeight(client);
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }
        int textY = (h - client.textRenderer.fontHeight) / 2 + 1;
        context.drawCenteredTextWithShadow(client.textRenderer, label, w / 2, textY, resolveHudTextColor(textColor));
    }
}
