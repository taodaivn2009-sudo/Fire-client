package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draggable PvP Cooldowns HUD for Minecraft 1.21.4.
 * Tracks Ender Pearl, Shield, Chorus Fruit, and Wind Charge cooldowns via
 * player.getItemCooldownManager().getCooldownProgress(ItemStack, tickDelta).
 * Displays item icons + remaining seconds only while active (shows sample entries in HUD Editor).
 */
public final class CooldownsHudModule extends HudModule {

    private static final int ROW_W = 68;
    private static final int ROW_H = 20;
    private static final int ROW_GAP = 3;

    private final BooleanSetting trackEnderPearl;
    private final BooleanSetting trackShield;
    private final BooleanSetting trackChorusFruit;
    private final BooleanSetting trackWindCharge;
    private final ColorSetting textColor;

    private List<TrackedCooldown> trackedItems;

    public CooldownsHudModule() {
        super(
                "cooldowns_hud",
                "fireclient.module.cooldowns_hud.name",
                "fireclient.module.cooldowns_hud.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.COOLDOWNS,
                Keybind.none(),
                false,
                0.015,
                0.42
        );

        this.trackEnderPearl = addSetting(new BooleanSetting("track_ender_pearl", "fireclient.setting.cooldowns.ender_pearl", true));
        this.trackShield = addSetting(new BooleanSetting("track_shield", "fireclient.setting.cooldowns.shield", true));
        this.trackChorusFruit = addSetting(new BooleanSetting("track_chorus_fruit", "fireclient.setting.cooldowns.chorus_fruit", true));
        this.trackWindCharge = addSetting(new BooleanSetting("track_wind_charge", "fireclient.setting.cooldowns.wind_charge", true));
        this.textColor = addSetting(new ColorSetting("text_color", "fireclient.setting.cooldowns.text_color", 255, 255, 255, 255));
    }

    private void ensureTracked() {
        if (trackedItems == null) {
            trackedItems = List.of(
                    new TrackedCooldown(Items.ENDER_PEARL, 20.0f, 8.4f, trackEnderPearl),
                    new TrackedCooldown(Items.SHIELD, 100.0f, 3.2f, trackShield),
                    new TrackedCooldown(Items.CHORUS_FRUIT, 20.0f, 0.7f, trackChorusFruit),
                    new TrackedCooldown(Items.WIND_CHARGE, 10.0f, 0.4f, trackWindCharge)
            );
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled() || client == null || client.player == null || client.world == null) {
            return;
        }
        ensureTracked();
        ItemCooldownManager manager = client.player.getItemCooldownManager();
        if (manager == null) {
            return;
        }
        for (TrackedCooldown item : trackedItems) {
            float progress = manager.getCooldownProgress(item.stack, 0.0f);
            item.updateOnTick(progress);
        }
    }

    @Override
    public void onDisable() {
        resetTracking();
    }

    private void resetTracking() {
        if (trackedItems != null) {
            for (TrackedCooldown item : trackedItems) {
                item.reset();
            }
        }
    }

    private List<RenderRow> collectRows(MinecraftClient client, boolean editing) {
        ensureTracked();
        List<RenderRow> rows = new ArrayList<>(4);
        ItemCooldownManager manager = (client != null && client.player != null)
                ? client.player.getItemCooldownManager()
                : null;

        float tickDelta = (client != null && client.getRenderTickCounter() != null)
                ? client.getRenderTickCounter().getTickDelta(true)
                : 0.0f;

        if (manager != null) {
            for (TrackedCooldown item : trackedItems) {
                if (!item.setting.isEnabled()) {
                    continue;
                }
                float progress = manager.getCooldownProgress(item.stack, tickDelta);
                if (progress > 0.001f) {
                    float remainingSec = item.estimateRemainingSeconds(progress);
                    rows.add(new RenderRow(item.stack, progress, remainingSec));
                }
            }
        }

        if (rows.isEmpty() && editing) {
            for (TrackedCooldown item : trackedItems) {
                if (!item.setting.isEnabled()) {
                    continue;
                }
                float sampleProg = item.item == Items.ENDER_PEARL ? 0.65f
                        : (item.item == Items.SHIELD ? 0.45f : 0.70f);
                rows.add(new RenderRow(item.stack, sampleProg, item.sampleSeconds));
                if (rows.size() >= 3) {
                    break;
                }
            }
            if (rows.isEmpty()) {
                rows.add(new RenderRow(trackedItems.get(0).stack, 0.65f, 8.4f));
            }
        }
        return rows;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        return ROW_W;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        List<RenderRow> rows = collectRows(client, true);
        int count = Math.max(1, rows.size());
        return count * ROW_H + (count - 1) * ROW_GAP + 4;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null || client.textRenderer == null) {
            return;
        }
        List<RenderRow> rows = collectRows(client, editing);
        if (rows.isEmpty()) {
            return;
        }
        int totalH = rows.size() * ROW_H + (rows.size() - 1) * ROW_GAP + 4;
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, ROW_W, totalH, FireTheme.hudBg(), FireTheme.hudBorder());
        }

        int curY = 2;
        for (RenderRow row : rows) {
            context.drawItem(row.stack, 3, curY + 2);
            String secText = String.format(Locale.ROOT, "%.1fs", Math.max(0.1f, row.remainingSec));
            int textCol = row.remainingSec <= 1.0f ? FireTheme.statusWarning() : resolveHudTextColor(textColor);
            context.drawTextWithShadow(client.textRenderer, secText, 23, curY + 4, textCol);

            // Mini cooldown progress bar
            int barX = 23;
            int barY = curY + 15;
            int barW = ROW_W - 27;
            int fillW = Math.max(1, Math.round(barW * Math.max(0.0f, Math.min(1.0f, row.progress))));
            context.fill(barX, barY, barX + barW, barY + 2, FireTheme.withAlpha(FireTheme.borderSubtle(), 0x88));
            context.fill(barX, barY, barX + fillW, barY + 2, FireTheme.accentBright());

            curY += ROW_H + ROW_GAP;
        }
    }

    private static final class TrackedCooldown {
        final Item item;
        final ItemStack stack;
        final float defaultDurationTicks;
        final float sampleSeconds;
        final BooleanSetting setting;

        private boolean active = false;
        private float startProgress = 0.0f;
        private float lastProgress = 0.0f;
        private int elapsedTicks = 0;
        private float estimatedTotalTicks;

        TrackedCooldown(Item item, float defaultDurationTicks, float sampleSeconds, BooleanSetting setting) {
            this.item = item;
            this.stack = new ItemStack(item);
            this.defaultDurationTicks = defaultDurationTicks;
            this.sampleSeconds = sampleSeconds;
            this.setting = setting;
            this.estimatedTotalTicks = defaultDurationTicks;
        }

        void updateOnTick(float progress) {
            if (progress <= 0.0001f) {
                reset();
                return;
            }
            if (!active || progress > lastProgress + 0.05f) {
                // Cooldown freshly started or restarted (supports custom server plugin durations)
                active = true;
                startProgress = progress;
                lastProgress = progress;
                elapsedTicks = 0;
                estimatedTotalTicks = defaultDurationTicks;
                return;
            }
            elapsedTicks++;
            lastProgress = progress;
            float delta = startProgress - progress;
            if (elapsedTicks >= 1 && delta > 0.0005f) {
                float measured = elapsedTicks / delta;
                if (measured >= 2.0f && measured <= 12000.0f) {
                    estimatedTotalTicks = measured;
                }
            }
        }

        float estimateRemainingSeconds(float currentProgress) {
            float totalTicks = active ? estimatedTotalTicks : defaultDurationTicks;
            return Math.max(0.0f, (currentProgress * totalTicks) / 20.0f);
        }

        void reset() {
            active = false;
            startProgress = 0.0f;
            lastProgress = 0.0f;
            elapsedTicks = 0;
            estimatedTotalTicks = defaultDurationTicks;
        }
    }

    private record RenderRow(ItemStack stack, float progress, float remainingSec) {
    }
}
