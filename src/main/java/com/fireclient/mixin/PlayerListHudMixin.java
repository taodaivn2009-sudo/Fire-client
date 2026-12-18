package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.TabPingModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the vanilla 5-bar Tab list signal icon with an exact color-coded numeric ping readout.
 */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "renderLatencyIcon", at = @At("HEAD"), cancellable = true)
    private void fireclient$renderNumericTabPing(
            DrawContext context,
            int width,
            int x,
            int y,
            PlayerListEntry entry,
            CallbackInfo ci
    ) {
        if (context == null || entry == null || this.client == null || !LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        TabPingModule tabPing = fc.getModuleManager().getModule(TabPingModule.class);
        if (tabPing == null || !tabPing.isEnabled()) {
            return;
        }

        TextRenderer textRenderer = this.client.textRenderer;
        if (textRenderer == null) {
            return;
        }

        int latency = entry.getLatency();
        String pingText = tabPing.formatPing(latency);
        int color = tabPing.resolvePingColor(latency);
        int textWidth = textRenderer.getWidth(pingText);

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        try {
            // Compact 0.85x scale right-aligned inside the slot so long names never collide with ping text
            float scale = 0.85f;
            matrices.translate(x + width - 1.0f, y + 1.0f, 0.0f);
            matrices.scale(scale, scale, 1.0f);
            context.drawTextWithShadow(textRenderer, pingText, -textWidth, 0, color);
        } finally {
            matrices.pop();
        }
        ci.cancel();
    }
}
