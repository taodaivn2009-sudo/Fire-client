package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/**
 * Draggable Combo Counter HUD tracking consecutive landed hits on a combat target.
 * Resets automatically when timeout elapses, target switches, or the player takes damage.
 */
public final class ComboCounterModule extends HudModule {

    private final NumberSetting resetTimeoutSec;
    private final BooleanSetting resetOnDamage;
    private final ColorSetting textColor;

    private int comboCount = 0;
    private int lastTargetId = -1;
    private long lastHitTimeMs = 0L;
    private int lastPlayerHurtTime = 0;

    public ComboCounterModule() {
        super(
                "combo_counter",
                "fireclient.module.combo_counter.name",
                "fireclient.module.combo_counter.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.COMBO,
                Keybind.none(),
                false,
                0.015,
                0.29
        );

        this.resetTimeoutSec = addSetting(new NumberSetting(
                "reset_timeout",
                "fireclient.setting.combo.timeout",
                3.5,
                1.0,
                8.0,
                0.5,
                false,
                "s"
        ));
        this.resetOnDamage = addSetting(new BooleanSetting(
                "reset_on_damage",
                "fireclient.setting.combo.reset_on_damage",
                true
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.combo.text_color",
                255, 255, 255, 255
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerEntityAttackListener(this::onAttackEntity);
            client.getEventManager().registerDisconnectListener(mc -> resetCombo());
        }
    }

    private void onAttackEntity(MinecraftClient client, Entity target) {
        if (!isEnabled() || !(target instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        long now = System.currentTimeMillis();
        // Guard against duplicate hit registration within a single invulnerability window (~250ms)
        if (target.getId() == lastTargetId && (now - lastHitTimeMs) < 220L) {
            return;
        }
        if (target.getId() != lastTargetId) {
            comboCount = 1;
            lastTargetId = target.getId();
        } else {
            comboCount++;
        }
        lastHitTimeMs = now;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled() || client == null || client.player == null || client.world == null) {
            return;
        }
        long timeoutMs = Math.round(resetTimeoutSec.getValue() * 1000.0);
        if (comboCount > 0 && (System.currentTimeMillis() - lastHitTimeMs) > timeoutMs) {
            resetCombo();
        }
        int hurtTime = client.player.hurtTime;
        if (resetOnDamage.isEnabled() && hurtTime > 0 && lastPlayerHurtTime == 0 && comboCount > 0) {
            resetCombo();
        }
        lastPlayerHurtTime = hurtTime;
    }

    @Override
    public void onDisable() {
        resetCombo();
    }

    public void resetCombo() {
        this.comboCount = 0;
        this.lastTargetId = -1;
        this.lastHitTimeMs = 0L;
    }

    public int getComboCount() {
        return comboCount;
    }

    private String getLabel(boolean editing) {
        int val = (editing && comboCount == 0) ? 4 : comboCount;
        FireClient fc = FireClient.getInstance();
        if (val <= 0) {
            return fc != null ? fc.getLanguageManager().tr("fireclient.hud.combo_none") : "No Combo";
        }
        return fc != null ? fc.getLanguageManager().tr("fireclient.hud.combo_format", val) : (val + " Combo");
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        String sample = getLabel(true);
        int w = client != null && client.textRenderer != null ? client.textRenderer.getWidth(sample) : 64;
        return Math.max(66, w + 16);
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
        String label = getLabel(editing);
        int textY = (h - client.textRenderer.fontHeight) / 2 + 1;
        int col = (comboCount >= 3 || editing) ? FireTheme.accentBright() : resolveHudTextColor(textColor);
        context.drawCenteredTextWithShadow(client.textRenderer, label, w / 2, textY, col);
    }
}
