package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Draggable Armor Status HUD module displaying equipped armor icons and live durability.
 */
public final class ArmorStatusModule extends HudModule {

    private static final int ROW_HEIGHT = 18;

    private final BooleanSetting showDurability;
    private final BooleanSetting showPercentage;

    private List<ItemStack> previewArmor;

    public ArmorStatusModule() {
        super(
                "armor_status",
                "fireclient.module.armor_status.name",
                "fireclient.module.armor_status.desc",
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
        return showDurability.isEnabled() ? 58 : 24;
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
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.HUD_BG, FireTheme.HUD_BORDER);
        }

        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            int rowY = 3 + i * ROW_HEIGHT;
            context.drawItem(stack, 4, rowY + 1);

            if (showDurability.isEnabled() && stack.isDamageable()) {
                int max = Math.max(1, stack.getMaxDamage());
                int remaining = Math.max(0, max - stack.getDamage());
                float ratio = (float) remaining / max;
                String label = showPercentage.isEnabled()
                        ? Math.round(ratio * 100.0f) + "%"
                        : Integer.toString(remaining);
                int color = ratio > 0.6f
                        ? 0xFFE6EBF5
                        : (ratio > 0.25f ? 0xFFFFD166 : 0xFFFF4D5A);
                context.drawTextWithShadow(client.textRenderer, label, 24, rowY + 5, color);
            }
        }
    }
}
