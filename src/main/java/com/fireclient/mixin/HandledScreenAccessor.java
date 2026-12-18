package com.fireclient.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read-only accessor for HandledScreen#focusedSlot so ScrollableTooltips resets cleanly
 * whenever the player moves the cursor onto a different inventory slot.
 */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {

    @Accessor("focusedSlot")
    @Nullable
    Slot fireclient$getFocusedSlot();
}
