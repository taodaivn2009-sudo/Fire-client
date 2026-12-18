package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.module.impl.PerformanceModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-side Enchantment Glint suppression for PerformanceModule (Minecraft 1.21.4).
 * Strictly guarded to the client render thread so integrated server logic is never altered,
 * and avoids touching Sodium/ImmediatelyFast VertexConsumer or RenderLayer internals.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "hasGlint()Z", at = @At("HEAD"), cancellable = true)
    private void fireclient$hideEnchantGlint(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || !client.isOnThread()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        PerformanceModule perf = fc.getModuleManager().getModule(PerformanceModule.class);
        if (perf != null && perf.shouldHideEnchantGlint()) {
            cir.setReturnValue(false);
        }
    }
}
