package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Draggable Potion Effects / Potion HUD module rendering native 1.21.4 status sprites,
 * effect names, Roman numeral levels, customizable text colors, sorting order, and live countdown timers.
 */
public final class PotionEffectsModule extends HudModule {

    public static final String SORT_DEFAULT = "default";
    public static final String SORT_DURATION = "duration";
    public static final String SORT_NAME = "name";
    public static final String SORT_LEVEL = "level";

    private final BooleanSetting showName;
    private final BooleanSetting compact;
    private final ModeSetting sortMode;
    private final ColorSetting textColor;

    private List<StatusEffectInstance> previewEffects;

    public PotionEffectsModule() {
        super(
                "potion_effects",
                "fireclient.module.potion_effects.name",
                "fireclient.module.potion_effects.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.POTION,
                Keybind.none(),
                true,
                0.015,
                0.38
        );

        this.showName = addSetting(new BooleanSetting(
                "show_name",
                "fireclient.setting.potion.show_name",
                true
        ));
        this.compact = addSetting(new BooleanSetting(
                "compact",
                "fireclient.setting.potion.compact",
                false
        ));
        this.sortMode = addSetting(new ModeSetting(
                "sort_mode",
                "fireclient.setting.potion.sort_mode",
                "fireclient.setting.potion.sort_mode",
                SORT_DURATION,
                SORT_DEFAULT,
                SORT_DURATION,
                SORT_NAME,
                SORT_LEVEL
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.potion.text_color",
                255, 255, 255, 255
        ));
    }

    private List<StatusEffectInstance> getPreviewEffects() {
        if (previewEffects == null) {
            previewEffects = List.of(
                    new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 165, 1),
                    new StatusEffectInstance(StatusEffects.SPEED, 20 * 90, 1),
                    new StatusEffectInstance(StatusEffects.HASTE, 20 * 250, 0)
            );
        }
        return previewEffects;
    }

    private List<StatusEffectInstance> collectEffects(MinecraftClient client, boolean editing) {
        List<StatusEffectInstance> list = new ArrayList<>();
        if (client != null && client.player != null) {
            Collection<StatusEffectInstance> active = client.player.getStatusEffects();
            for (StatusEffectInstance inst : active) {
                if (inst != null && inst.shouldShowIcon()) {
                    list.add(inst);
                }
            }
        }
        if (list.isEmpty() && editing) {
            list.addAll(getPreviewEffects());
        }

        String mode = sortMode.getValue();
        if (SORT_DURATION.equals(mode)) {
            list.sort(Comparator.comparingInt(e -> e.isInfinite() ? Integer.MAX_VALUE : e.getDuration()));
        } else if (SORT_NAME.equals(mode)) {
            list.sort(Comparator.comparing(e -> e.getEffectType().value().getName().getString(), String.CASE_INSENSITIVE_ORDER));
        } else if (SORT_LEVEL.equals(mode)) {
            list.sort(Comparator.comparingInt(StatusEffectInstance::getAmplifier).reversed());
        }
        return list;
    }

    private int rowHeight() {
        return compact.isEnabled() ? 20 : 24;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        if (!showName.isEnabled()) {
            return 66;
        }
        return 126;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        int count = Math.max(1, collectEffects(client, true).size());
        return count * rowHeight() + 8;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        List<StatusEffectInstance> effects = collectEffects(client, editing);
        if (effects.isEmpty()) {
            return;
        }
        int rowH = rowHeight();
        int w = getBaseWidth(client);
        int h = effects.size() * rowH + 8;

        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }

        int primaryCol = resolveHudTextColor(textColor);

        for (int i = 0; i < effects.size(); i++) {
            StatusEffectInstance effect = effects.get(i);
            int y = 4 + i * rowH;

            if (client.getStatusEffectSpriteManager() != null) {
                Sprite sprite = client.getStatusEffectSpriteManager().getSprite(effect.getEffectType());
                if (sprite != null) {
                    context.drawSpriteStretched(RenderLayer::getGuiTextured, sprite, 5, y + (rowH - 16) / 2, 16, 16);
                }
            }

            String duration = formatDuration(effect);
            int timerCol = (!effect.isInfinite() && effect.getDuration() < 200) ? 0xFFFF4D5A : FireTheme.textSecondary();

            if (showName.isEnabled()) {
                String title = effect.getEffectType().value().getName().getString();
                if (effect.getAmplifier() > 0) {
                    title = title + " " + toRoman(effect.getAmplifier() + 1);
                }
                String trimmed = client.textRenderer.trimToWidth(title, w - 30);
                if (compact.isEnabled()) {
                    context.drawTextWithShadow(client.textRenderer, trimmed, 25, y + 2, primaryCol);
                    int durW = client.textRenderer.getWidth(duration);
                    context.drawTextWithShadow(client.textRenderer, duration, w - durW - 5, y + 10, timerCol);
                } else {
                    context.drawTextWithShadow(client.textRenderer, trimmed, 25, y + 2, primaryCol);
                    context.drawTextWithShadow(client.textRenderer, duration, 25, y + 12, timerCol);
                }
            } else {
                context.drawTextWithShadow(client.textRenderer, duration, 25, y + (rowH - client.textRenderer.fontHeight) / 2, primaryCol);
            }
        }
    }

    private static String formatDuration(StatusEffectInstance effect) {
        if (effect.isInfinite()) {
            return "∞";
        }
        int totalSeconds = Math.max(0, effect.getDuration() / 20);
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    private static String toRoman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> Integer.toString(level);
        };
    }
}
