package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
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
 * Draggable Durability HUD tracking held main-hand (and optional off-hand) damageable tool/item durability.
 */
public final class DurabilityHudModule extends HudModule {

    private final BooleanSetting showOffhand;
    private final BooleanSetting showPercentage;
    private final BooleanSetting showMaxDurability;

    private ItemStack previewTool;

    public DurabilityHudModule() {
        super(
                "durability_hud",
                "fireclient.module.durability_hud.name",
                "fireclient.module.durability_hud.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.DURABILITY,
                Keybind.none(),
                false,
                0.985,
                0.70
        );

        this.showOffhand = addSetting(new BooleanSetting(
                "show_offhand",
                "fireclient.setting.durability.show_offhand",
                true
        ));
        this.showPercentage = addSetting(new BooleanSetting(
                "show_percentage",
                "fireclient.setting.durability.show_percentage",
                true
        ));
        this.showMaxDurability = addSetting(new BooleanSetting(
                "show_max",
                "fireclient.setting.durability.show_max",
                false
        ));
    }

    private ItemStack getPreviewTool() {
        if (previewTool == null) {
            previewTool = new ItemStack(Items.NETHERITE_PICKAXE);
        }
        return previewTool;
    }

    private List<ItemStack> collectHeldTools(MinecraftClient client, boolean editing) {
        List<ItemStack> list = new ArrayList<>(2);
        if (client != null && client.player != null) {
            ItemStack main = client.player.getMainHandStack();
            if (main != null && !main.isEmpty() && main.isDamageable()) {
                list.add(main);
            }
            if (showOffhand.isEnabled()) {
                ItemStack off = client.player.getOffHandStack();
                if (off != null && !off.isEmpty() && off.isDamageable()) {
                    list.add(off);
                }
            }
        }
        if (list.isEmpty() && editing) {
            list.add(getPreviewTool());
        }
        return list;
    }

    private String formatStack(ItemStack stack) {
        int max = Math.max(1, stack.getMaxDamage());
        int rem = Math.max(0, max - stack.getDamage());
        int pct = Math.round((rem * 100.0f) / max);
        if (showPercentage.isEnabled() && showMaxDurability.isEnabled()) {
            return rem + "/" + max + " (" + pct + "%)";
        }
        if (showMaxDurability.isEnabled()) {
            return rem + "/" + max;
        }
        if (showPercentage.isEnabled()) {
            return rem + " (" + pct + "%)";
        }
        return Integer.toString(rem);
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        if (showMaxDurability.isEnabled() && showPercentage.isEnabled()) {
            return 112;
        }
        if (showMaxDurability.isEnabled() || showPercentage.isEnabled()) {
            return 84;
        }
        return 58;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        int count = Math.max(1, collectHeldTools(client, true).size());
        return count * 20 + 6;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        List<ItemStack> tools = collectHeldTools(client, editing);
        if (tools.isEmpty() || client == null) {
            return;
        }
        int w = getBaseWidth(client);
        int h = tools.size() * 20 + 6;
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }
        for (int i = 0; i < tools.size(); i++) {
            ItemStack stack = tools.get(i);
            int rowY = 3 + i * 20;
            context.drawItem(stack, 4, rowY + 2);

            int max = Math.max(1, stack.getMaxDamage());
            int rem = Math.max(0, max - stack.getDamage());
            float ratio = (float) rem / max;
            int color = ratio > 0.5f ? 0xFF2DB862 : (ratio > 0.2f ? 0xFFFFD166 : 0xFFFF4D5A);

            String label = formatStack(stack);
            context.drawTextWithShadow(client.textRenderer, label, 24, rowY + 6, color);
        }
    }
}
