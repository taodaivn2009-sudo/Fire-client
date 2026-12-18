package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.Locale;

/**
 * Draggable Target HUD displaying strictly client-accessible stats (name, health bar, armor)
 * for the currently targeted or recently attacked living entity. Supports 3 visual styles.
 */
public final class TargetHudModule extends HudModule {

    public static final String STYLE_MODERN = "modern";
    public static final String STYLE_COMPACT = "compact";
    public static final String STYLE_CLASSIC = "classic";

    private final ModeSetting style;
    private final NumberSetting lingerSeconds;
    private final BooleanSetting showArmor;

    private LivingEntity activeTarget = null;
    private long lastTargetUpdateMs = 0L;
    private float animatedHealthRatio = 1.0f;

    public TargetHudModule() {
        super(
                "target_hud",
                "fireclient.module.target_hud.name",
                "fireclient.module.target_hud.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.TARGET_HUD,
                Keybind.none(),
                false,
                0.50,
                0.68
        );

        this.style = addSetting(new ModeSetting(
                "style",
                "fireclient.setting.target_hud.style",
                "fireclient.setting.target_hud.style",
                STYLE_MODERN,
                STYLE_MODERN,
                STYLE_COMPACT,
                STYLE_CLASSIC
        ));
        this.lingerSeconds = addSetting(new NumberSetting(
                "linger_seconds",
                "fireclient.setting.target_hud.linger",
                3.0,
                1.0,
                8.0,
                0.5,
                false,
                "s"
        ));
        this.showArmor = addSetting(new BooleanSetting(
                "show_armor",
                "fireclient.setting.target_hud.show_armor",
                true
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerEntityAttackListener((mc, entity) -> {
                if (isEnabled() && entity instanceof LivingEntity living && living.isAlive()) {
                    this.activeTarget = living;
                    this.lastTargetUpdateMs = System.currentTimeMillis();
                }
            });
            client.getEventManager().registerDisconnectListener(mc -> clearTarget());
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled() || client == null || client.world == null || client.player == null) {
            clearTarget();
            return;
        }
        HitResult hit = client.crosshairTarget;
        if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity living && living.isAlive() && !living.isInvisible()) {
            this.activeTarget = living;
            this.lastTargetUpdateMs = System.currentTimeMillis();
        }

        if (activeTarget != null) {
            long maxAge = Math.round(lingerSeconds.getValue() * 1000.0);
            if (!activeTarget.isAlive() || activeTarget.isRemoved() || (System.currentTimeMillis() - lastTargetUpdateMs) > maxAge) {
                clearTarget();
            }
        }
    }

    @Override
    public void onDisable() {
        clearTarget();
    }

    private void clearTarget() {
        this.activeTarget = null;
        this.lastTargetUpdateMs = 0L;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        return STYLE_COMPACT.equals(style.getValue()) ? 124 : 148;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        return STYLE_COMPACT.equals(style.getValue()) ? 30 : 42;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null) {
            return;
        }
        LivingEntity target = activeTarget;
        if (target == null && !editing) {
            return;
        }

        String name;
        float hp;
        float maxHp;
        int armor;
        if (target != null) {
            name = target.getDisplayName() != null ? target.getDisplayName().getString() : target.getName().getString();
            hp = Math.max(0.0f, target.getHealth());
            maxHp = Math.max(1.0f, target.getMaxHealth());
            armor = Math.max(0, target.getArmor());
        } else {
            name = "PvP Opponent";
            hp = 15.5f;
            maxHp = 20.0f;
            armor = 16;
        }

        float targetRatio = Math.max(0.0f, Math.min(1.0f, hp / maxHp));
        animatedHealthRatio += (targetRatio - animatedHealthRatio) * 0.22f;
        if (Math.abs(animatedHealthRatio - targetRatio) < 0.005f) {
            animatedHealthRatio = targetRatio;
        }

        int w = getBaseWidth(client);
        int h = getBaseHeight(client);
        int hpColor = targetRatio > 0.55f ? 0xFF2DB862 : (targetRatio > 0.25f ? 0xFFFFB703 : 0xFFE83B48);

        if (isShowBackground()) {
            int bg = STYLE_CLASSIC.equals(style.getValue()) ? 0xCC0D0F14 : FireTheme.hudBg();
            int border = STYLE_MODERN.equals(style.getValue()) ? FireTheme.accent() : FireTheme.hudBorder();
            FireTheme.drawPanel(context, 0, 0, w, h, bg, border);
        }

        String hpText = String.format(Locale.ROOT, "%.1f HP", hp);
        String armorText = (showArmor.isEnabled() && armor > 0) ? ("🛡 " + armor) : "";

        if (STYLE_COMPACT.equals(style.getValue())) {
            String trimmedName = client.textRenderer.trimToWidth(name, w - 50);
            context.drawTextWithShadow(client.textRenderer, trimmedName, 6, 5, FireTheme.textPrimary());
            int hpW = client.textRenderer.getWidth(hpText);
            context.drawTextWithShadow(client.textRenderer, hpText, w - hpW - 6, 5, hpColor);

            int barX = 6;
            int barY = 18;
            int barW = w - 12;
            context.fill(barX, barY, barX + barW, barY + 6, 0xAA0C0E14);
            context.fill(barX, barY, barX + Math.round(barW * animatedHealthRatio), barY + 6, hpColor);
            context.drawBorder(barX, barY, barW, 6, FireTheme.borderSubtle());
            return;
        }

        if (STYLE_MODERN.equals(style.getValue())) {
            // Left accent indicator bar + badge avatar
            context.fill(1, 1, 3, h - 1, FireTheme.accentBright());
            FireTheme.drawPlayerBadgeIcon(context, 8, 8, 16);

            int infoX = 29;
            String trimmedName = client.textRenderer.trimToWidth(name, w - infoX - 8);
            context.drawTextWithShadow(client.textRenderer, trimmedName, infoX, 7, FireTheme.textPrimary());

            String sub = armorText.isEmpty() ? hpText : (hpText + "  •  " + armorText);
            context.drawTextWithShadow(client.textRenderer, sub, infoX, 18, FireTheme.textSecondary());

            int barX = 8;
            int barY = 30;
            int barW = w - 16;
            context.fill(barX, barY, barX + barW, barY + 6, 0xBB0A0C12);
            int fillW = Math.round(barW * animatedHealthRatio);
            if (fillW > 0) {
                FireTheme.drawHorizontalGradient(context, barX, barY, fillW, 6, FireTheme.accent(), hpColor);
            }
            context.drawBorder(barX, barY, barW, 6, FireTheme.border());
            return;
        }

        // Classic style
        String trimmedName = client.textRenderer.trimToWidth(name, w - 14);
        context.drawTextWithShadow(client.textRenderer, trimmedName, 7, 6, FireTheme.textPrimary());
        String stats = armorText.isEmpty() ? hpText : (hpText + " | " + armorText);
        context.drawTextWithShadow(client.textRenderer, stats, 7, 17, FireTheme.textSecondary());
        int barX = 7;
        int barY = 30;
        int barW = w - 14;
        context.fill(barX, barY, barX + barW, barY + 6, 0xFF181B22);
        context.fill(barX, barY, barX + Math.round(barW * animatedHealthRatio), barY + 6, hpColor);
    }
}
