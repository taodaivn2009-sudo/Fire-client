package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Draggable Armor HUD / Armor Status module displaying equipped armor pieces,
 * live durability (numeric or percentage), and low-durability warning alerts.
 */
public final class ArmorStatusModule extends HudModule {

    private static final int ROW_HEIGHT = 18;

    private final BooleanSetting showDurability;
    private final BooleanSetting showPercentage;
    private final BooleanSetting lowDurabilityWarning;
    private final NumberSetting warningThreshold;

    private List<ItemStack> previewArmor;

    public ArmorStatusModule() {
        super(
                "armor_status",
                "fireclient.module.armor_status.name",
                "fireclient.module.armor_status.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.ARMOR,
                Keybind.none(),
                true,
                0.985,
                0.86
        );

        this.showDurability = addSetting(new BooleanSetting(
                "show_durability",
                "fireclient.setting.armor.show_durability",
                true
        ));
        this.showPercentage = addSetting(new BooleanSetting(
                "show_percentage",
                "fireclient.setting.armor.percentage",
                false
        ));
        this.lowDurabilityWarning = addSetting(new BooleanSetting(
                "low_durability_warning",
                "fireclient.setting.armor.low_warning",
                true
        ));
        this.warningThreshold = addSetting(new NumberSetting(
                "warning_threshold",
                "fireclient.setting.armor.warning_threshold",
                25.0,
                5.0,
                50.0,
                5.0,
                true,
                "%"
        ));
    }

    private List<ItemStack> getPreviewArmor() {
        if (previewArmor == null) {
            previewArmor = List.of(
                    new ItemStack(Items.DIAMOND_HELMET),
                    new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS),
                    new ItemStack(Items.DIAMOND_BOOTS)
            );
        }
        return previewArmor;
    }

    private List<ItemStack> collectStacks(MinecraftClient client, boolean editing) {
        List<ItemStack> stacks = new ArrayList<>(4);
        if (client != null && client.player != null && client.player.getInventory() != null) {
            for (int slot = 3; slot >= 0; slot--) {
                ItemStack stack = client.player.getInventory().getArmorStack(slot);
                if (stack != null && !stack.isEmpty()) {
                    stacks.add(stack);
                }
            }
        }
        if (stacks.isEmpty() && editing) {
            return getPreviewArmor();
        }
        return stacks;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        return showDurability.isEnabled() ? 66 : 24;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        int count = Math.max(1, collectStacks(client, true).size());
        return count * ROW_HEIGHT + 6;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        List<ItemStack> stacks = collectStacks(client, editing);
        if (stacks.isEmpty()) {
            return;
        }
        int w = getBaseWidth(client);
        int h = stacks.size() * ROW_HEIGHT + 6;
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }

        double thresholdRatio = warningThreshold.getValue() / 100.0;
        boolean flashPhase = ((System.currentTimeMillis() / 350L) % 2L) == 0L;

        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            int rowY = 3 + i * ROW_HEIGHT;

            boolean isLow = false;
            int remaining = 0;
            float ratio = 1.0f;
            if (stack.isDamageable()) {
                int max = Math.max(1, stack.getMaxDamage());
                remaining = Math.max(0, max - stack.getDamage());
                ratio = (float) remaining / max;
                isLow = lowDurabilityWarning.isEnabled() && ratio <= thresholdRatio;
            }

            if (isLow) {
                int warnFill = flashPhase ? 0x55E83B48 : 0x26E83B48;
                context.fill(2, rowY, w - 2, rowY + ROW_HEIGHT - 1, warnFill);
            }

            context.drawItem(stack, 4, rowY + 1);

            if (showDurability.isEnabled() && stack.isDamageable()) {
                String label = showPercentage.isEnabled()
                        ? Math.round(ratio * 100.0f) + "%"
                        : Integer.toString(remaining);
                if (isLow) {
                    label = label + "!";
                }
                int color = isLow
                        ? (flashPhase ? 0xFFFF3B4E : 0xFFFF8894)
                        : (ratio > 0.6f ? FireTheme.textPrimary() : (ratio > 0.25f ? 0xFFFFD166 : 0xFFFF4D5A));
                context.drawTextWithShadow(client.textRenderer, label, 24, rowY + 5, color);
            }
        }
    }
}
