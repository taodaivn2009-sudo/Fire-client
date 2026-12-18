package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.TntTimerModule;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.TntEntityRenderer;
import net.minecraft.client.render.entity.state.TntEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.TntEntity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders the live floating fuse countdown above primed TNT entities using Minecraft 1.21.4's
 * TntEntityRenderState#fuse (zero TntEntity reference retained during the render pass).
 * Fully compatible with Sodium 0.6.13 and MobileGlues (OpenGL ES).
 */
@Mixin(TntEntityRenderer.class)
public abstract class TntEntityRendererMixin extends EntityRenderer<TntEntity, TntEntityRenderState> {

    protected TntEntityRendererMixin(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/TntEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("TAIL"))
    private void fireclient$renderTntCountdown(
            TntEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        if (state == null || matrices == null || vertexConsumers == null || !LicenseManager.isAuthorized()) {
            return;
        }
        if (state.squaredDistanceToCamera > 4096.0) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        TntTimerModule tntTimer = fc.getModuleManager().getModule(TntTimerModule.class);
        if (tntTimer == null || !tntTimer.isEnabled()) {
            return;
        }

        TextRenderer textRenderer = this.getTextRenderer();
        if (textRenderer == null || this.dispatcher == null) {
            return;
        }

        String text = tntTimer.formatSeconds(state.fuse);
        int textColor = tntTimer.resolveColorArgb(state.fuse);
        boolean showBg = tntTimer.isShowBackground();
        int bgColor = showBg ? 0x66000000 : 0;

        matrices.push();
        matrices.translate(0.0, state.height + 0.5, 0.0);
        matrices.multiply(this.dispatcher.getRotation());
        matrices.scale(0.025f, -0.025f, 0.025f);

        Matrix4f matrix4f = matrices.peek().getPositionMatrix();
        float x = -textRenderer.getWidth(text) / 2.0f;
        textRenderer.draw(
                text,
                x,
                0.0f,
                textColor,
                !showBg,
                matrix4f,
                vertexConsumers,
                TextRenderer.TextLayerType.NORMAL,
                bgColor,
                LightmapTextureManager.MAX_LIGHT_COORDINATE
        );

        matrices.pop();
    }
}
