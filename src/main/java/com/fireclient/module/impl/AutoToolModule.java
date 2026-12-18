package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Survival quality-of-life Auto Tool module:
 * Automatically selects the best mining tool already on the player's hotbar ONLY when
 * actively starting to break a block in Survival/Adventure mode. Never swaps outside mining.
 */
public final class AutoToolModule extends Module {

    private final BooleanSetting preserveLowDurability;
    private final BooleanSetting restorePreviousSlot;

    private int previousSlot = -1;
    private boolean swappedForMining = false;

    public AutoToolModule() {
        super(
                "auto_tool",
                "fireclient.module.auto_tool.name",
                "fireclient.module.auto_tool.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.AUTO_TOOL,
                Keybind.none(),
                false
        );

        this.preserveLowDurability = addSetting(new BooleanSetting(
                "preserve_low_durability",
                "fireclient.setting.auto_tool.preserve_low",
                true
        ));
        this.restorePreviousSlot = addSetting(new BooleanSetting(
                "restore_previous_slot",
                "fireclient.setting.auto_tool.restore_slot",
                false
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerBlockAttackListener(this::onStartBreakingBlock);
            client.getEventManager().registerDisconnectListener(mc -> resetSwapState());
        }
    }

    private void onStartBreakingBlock(MinecraftClient client, BlockPos pos, Direction direction) {
        if (!isEnabled() || client == null || client.player == null || client.world == null) {
            return;
        }
        if (client.currentScreen != null || client.player.isCreative() || client.player.isSpectator()) {
            return;
        }
        BlockState state = client.world.getBlockState(pos);
        if (state == null || state.isAir() || state.getHardness(client.world, pos) < 0.0f) {
            return;
        }

        PlayerInventory inv = client.player.getInventory();
        int currentSlot = inv.selectedSlot;
        int bestSlot = findBestHotbarSlot(inv, state, currentSlot);

        if (bestSlot != currentSlot && bestSlot >= 0 && bestSlot < 9) {
            if (!swappedForMining) {
                previousSlot = currentSlot;
            }
            inv.selectedSlot = bestSlot;
            swappedForMining = true;
        }
    }

    private int findBestHotbarSlot(PlayerInventory inv, BlockState state, int currentSlot) {
        int bestSlot = currentSlot;
        float bestScore = scoreStack(inv.getStack(currentSlot), state);

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inv.getStack(slot);
            float score = scoreStack(stack, state);
            if (score > bestScore + 0.01f) {
                bestScore = score;
                bestSlot = slot;
            }
        }
        return bestSlot;
    }

    private float scoreStack(ItemStack stack, BlockState state) {
        if (stack == null || stack.isEmpty()) {
            return 1.0f;
        }
        if (preserveLowDurability.isEnabled() && stack.isDamageable()) {
            int remaining = stack.getMaxDamage() - stack.getDamage();
            if (remaining <= 5) {
                return 0.1f;
            }
        }
        float speed = stack.getMiningSpeedMultiplier(state);
        if (stack.isSuitableFor(state)) {
            speed += 12.0f;
        }
        return speed;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!swappedForMining || !restorePreviousSlot.isEnabled()) {
            return;
        }
        if (client == null || client.player == null || client.interactionManager == null) {
            resetSwapState();
            return;
        }
        if (!client.interactionManager.isBreakingBlock() && !client.options.attackKey.isPressed()) {
            if (previousSlot >= 0 && previousSlot < 9) {
                client.player.getInventory().selectedSlot = previousSlot;
            }
            resetSwapState();
        }
    }

    @Override
    public void onDisable() {
        resetSwapState();
    }

    private void resetSwapState() {
        this.previousSlot = -1;
        this.swappedForMining = false;
    }
}
