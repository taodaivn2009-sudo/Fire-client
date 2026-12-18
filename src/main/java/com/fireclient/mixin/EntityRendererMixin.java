package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.NametagModule;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hides the dark background box behind entity nametags inside Minecraft 1.21.4's
 * EntityRenderer#renderLabelIfPresent(EntityRenderState, Text, MatrixStack, VertexConsumerProvider, int).
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Redirect(
            method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/option/GameOptions;getTextBackgroundOpacity(F)F"
            )
    )
    private float fireclient$hideNametagBackground(GameOptions options, float fallback) {
        if (LicenseManager.isAuthorized()) {
            FireClient fc = FireClient.getInstance();
            if (fc != null && fc.getModuleManager() != null) {
                NametagModule nametag = fc.getModuleManager().getModule(NametagModule.class);
                if (nametag != null && nametag.shouldHideBackground()) {
                    return 0.0f;
                }
            }
        }
        return options.getTextBackgroundOpacity(fallback);
    }
}
