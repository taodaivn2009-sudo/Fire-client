package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.ui.FireButton;
import com.fireclient.ui.FireClientScreen;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects a FireClient-styled "FireClient Settings" button into the 1.21.4 pause menu.
 */
@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {

    protected GameMenuScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "initWidgets", at = @At("TAIL"))
    private void fireclient$addSettingsButton(CallbackInfo ci) {
        FireClient fc = FireClient.getInstance();
        if (fc == null) {
            return;
        }

        int maxBottomY = this.height / 4 + 120;
        for (Element child : this.children()) {
            if (child instanceof ClickableWidget widget) {
                int bottom = widget.getY() + widget.getHeight();
                if (bottom > maxBottomY) {
                    maxBottomY = bottom;
                }
            }
        }

        int buttonWidth = 204;
        int buttonHeight = 20;
        int buttonX = (this.width - buttonWidth) / 2;
        int buttonY = Math.min(this.height - buttonHeight - 8, maxBottomY + 8);

        this.addDrawableChild(new FireButton(
                buttonX,
                buttonY,
                buttonWidth,
                buttonHeight,
                fc.getLanguageManager().text("fireclient.pause.settings"),
                true,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new FireClientScreen(this));
                    }
                }
        ));
    }
}
