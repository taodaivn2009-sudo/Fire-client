package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.QuickReconnectModule;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a 1-click "Reconnect Now" button (and optional 5-second auto-reconnect countdown
 * with a cancel button) to Minecraft's DisconnectedScreen when QuickReconnectModule is enabled.
 */
@Mixin(DisconnectedScreen.class)
public abstract class DisconnectedScreenMixin extends Screen {

    protected DisconnectedScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void fireclient$addQuickReconnectButtons(CallbackInfo ci) {
        if (!LicenseManager.isAuthorized()) {
            return;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return;
        }
        QuickReconnectModule module = fc.getModuleManager().getModule(QuickReconnectModule.class);
        if (module == null || !module.isEnabled() || !module.hasLastServer()) {
            return;
        }

        // Locate the lowest vanilla widget so our buttons sit cleanly beneath "Back to Server List"
        int lowestBottomY = this.height / 2 + 24;
        int matchedWidth = 200;
        for (Element child : this.children()) {
            if (child instanceof ClickableWidget widget) {
                int bottom = widget.getY() + widget.getHeight();
                if (bottom > lowestBottomY) {
                    lowestBottomY = bottom;
                    if (widget.getWidth() >= 140 && widget.getWidth() <= 260) {
                        matchedWidth = widget.getWidth();
                    }
                }
            }
        }

        int btnW = Math.min(matchedWidth, Math.max(140, this.width - 24));
        int btnH = 20;
        int btnX = (this.width - btnW) / 2;
        boolean autoEnabled = module.isAutoReconnectEnabled();
        int neededH = autoEnabled ? (btnH * 2 + 4) : btnH;
        int btnY = Math.min(this.height - neededH - 8, lowestBottomY + 5);
        btnY = Math.max(24, btnY);

        ButtonWidget reconnectBtn = ButtonWidget.builder(
                        Text.literal(module.getReconnectNowLabel()),
                        button -> module.reconnectNow(this.client)
                )
                .dimensions(btnX, btnY, btnW, btnH)
                .build();
        this.addDrawableChild(reconnectBtn);

        ButtonWidget cancelBtn = null;
        if (autoEnabled) {
            int cancelY = Math.min(this.height - btnH - 4, btnY + btnH + 4);
            cancelBtn = ButtonWidget.builder(
                            Text.literal(module.getCancelAutoLabel()),
                            button -> module.cancelAutoReconnectCountdown()
                    )
                    .dimensions(btnX, cancelY, btnW, btnH)
                    .build();
            this.addDrawableChild(cancelBtn);
        }

        module.attachDisconnectedScreen(this, reconnectBtn, cancelBtn);
    }
}
