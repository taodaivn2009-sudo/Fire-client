package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Draggable Item Counter HUD counting selected survival & PvP consumables
 * directly from the player's inventory (Arrows, Golden Apples, Pearls, Totems, Blocks, Potions, Torches).
 */
public final class ItemCounterModule extends HudModule {

    private static final int CELL_W = 24;
    private static final int CELL_H = 22;

    private final BooleanSetting trackArrows;
    private final BooleanSetting trackGoldenApples;
    private final BooleanSetting trackEnderPearls;
    private final BooleanSetting trackTotems;
    private final BooleanSetting trackBlocks;
    private final BooleanSetting trackPotions;
    private final BooleanSetting trackTorches;
    private final BooleanSetting hideZero;

    private ItemStack iconArrow;
    private ItemStack iconGapple;
    private ItemStack iconPearl;
    private ItemStack iconTotem;
    private ItemStack iconBlock;
    private ItemStack iconPotion;
    private ItemStack iconTorch;

    public ItemCounterModule() {
        super(
                "item_counter",
                "fireclient.module.item_counter.name",
                "fireclient.module.item_counter.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.ITEM_COUNTER,
                Keybind.none(),
                false,
                0.50,
                0.86
        );

        this.trackArrows = addSetting(new BooleanSetting("track_arrows", "fireclient.setting.item_counter.arrows", true));
        this.trackGoldenApples = addSetting(new BooleanSetting("track_gapples", "fireclient.setting.item_counter.gapples", true));
        this.trackEnderPearls = addSetting(new BooleanSetting("track_pearls", "fireclient.setting.item_counter.pearls", true));
        this.trackTotems = addSetting(new BooleanSetting("track_totems", "fireclient.setting.item_counter.totems", true));
        this.trackBlocks = addSetting(new BooleanSetting("track_blocks", "fireclient.setting.item_counter.blocks", true));
        this.trackPotions = addSetting(new BooleanSetting("track_potions", "fireclient.setting.item_counter.potions", false));
        this.trackTorches = addSetting(new BooleanSetting("track_torches", "fireclient.setting.item_counter.torches", true));
        this.hideZero = addSetting(new BooleanSetting("hide_zero", "fireclient.setting.item_counter.hide_zero", false));
    }

    private void ensureIcons() {
        if (iconArrow == null) {
            iconArrow = new ItemStack(Items.ARROW);
            iconGapple = new ItemStack(Items.GOLDEN_APPLE);
            iconPearl = new ItemStack(Items.ENDER_PEARL);
            iconTotem = new ItemStack(Items.TOTEM_OF_UNDYING);
            iconBlock = new ItemStack(Items.COBBLESTONE);
            iconPotion = new ItemStack(Items.SPLASH_POTION);
            iconTorch = new ItemStack(Items.TORCH);
        }
    }

    private List<TrackedEntry> collectEntries(MinecraftClient client, boolean editing) {
        ensureIcons();
        int arrows = 0;
        int gapples = 0;
        int pearls = 0;
        int totems = 0;
        int blocks = 0;
        int potions = 0;
        int torches = 0;

        if (client != null && client.player != null && client.player.getInventory() != null) {
            PlayerInventory inv = client.player.getInventory();
            int size = inv.size();
            for (int i = 0; i < size; i++) {
                ItemStack stack = inv.getStack(i);
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                Item item = stack.getItem();
                int cnt = stack.getCount();
                if (item == Items.ARROW || item == Items.SPECTRAL_ARROW || item == Items.TIPPED_ARROW) {
                    arrows += cnt;
                } else if (item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE) {
                    gapples += cnt;
                } else if (item == Items.ENDER_PEARL) {
                    pearls += cnt;
                } else if (item == Items.TOTEM_OF_UNDYING) {
                    totems += cnt;
                } else if (item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION) {
                    potions += cnt;
                } else if (item == Items.TORCH || item == Items.SOUL_TORCH) {
                    torches += cnt;
                } else if (item instanceof BlockItem) {
                    blocks += cnt;
                }
            }
        }

        List<TrackedEntry> entries = new ArrayList<>(7);
        if (trackArrows.isEnabled()) addEntry(entries, iconArrow, editing && arrows == 0 ? 48 : arrows, editing);
        if (trackGoldenApples.isEnabled()) addEntry(entries, iconGapple, editing && gapples == 0 ? 12 : gapples, editing);
        if (trackEnderPearls.isEnabled()) addEntry(entries, iconPearl, editing && pearls == 0 ? 16 : pearls, editing);
        if (trackTotems.isEnabled()) addEntry(entries, iconTotem, editing && totems == 0 ? 2 : totems, editing);
        if (trackBlocks.isEnabled()) addEntry(entries, iconBlock, editing && blocks == 0 ? 128 : blocks, editing);
        if (trackPotions.isEnabled()) addEntry(entries, iconPotion, editing && potions == 0 ? 6 : potions, editing);
        if (trackTorches.isEnabled()) addEntry(entries, iconTorch, editing && torches == 0 ? 64 : torches, editing);
        return entries;
    }

    private void addEntry(List<TrackedEntry> list, ItemStack icon, int count, boolean editing) {
        if (!editing && hideZero.isEnabled() && count <= 0) {
            return;
        }
        list.add(new TrackedEntry(icon, count));
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        int count = Math.max(1, collectEntries(client, true).size());
        return count * CELL_W + 6;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        return CELL_H + 6;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        List<TrackedEntry> entries = collectEntries(client, editing);
        if (entries.isEmpty() || client == null) {
            return;
        }
        int w = entries.size() * CELL_W + 6;
        int h = CELL_H + 6;
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }
        for (int i = 0; i < entries.size(); i++) {
            TrackedEntry entry = entries.get(i);
            int cx = 3 + i * CELL_W;
            context.drawItem(entry.icon, cx + 4, 3);
            String countStr = entry.count > 999 ? "999+" : Integer.toString(entry.count);
            int col = entry.count > 0 ? FireTheme.textPrimary() : FireTheme.textMuted();
            context.getMatrices().push();
            context.getMatrices().translate(cx + CELL_W / 2.0f, 19.0f, 0.0f);
            context.getMatrices().scale(0.75f, 0.75f, 1.0f);
            context.drawCenteredTextWithShadow(client.textRenderer, countStr, 0, 0, col);
            context.getMatrices().pop();
        }
    }

    private record TrackedEntry(ItemStack icon, int count) {
    }
}
