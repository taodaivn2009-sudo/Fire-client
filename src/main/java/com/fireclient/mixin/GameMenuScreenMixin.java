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

        int maxBottomY = 0;
        for (Element child : this.children()) {
            if (child instanceof ClickableWidget widget) {
                int bottom = widget.getY() + widget.getHeight();
                if (bottom > maxBottomY) {
                    maxBottomY = bottom;
                }
            }
        }
        if (maxBottomY == 0) {
            maxBottomY = this.height / 4 + 120;
        }

        int buttonHeight = 20;
        int buttonWidth;
        int buttonX;
        int buttonY;

        if (maxBottomY + 6 + buttonHeight <= this.height - 4) {
            buttonWidth = Math.min(204, this.width - 24);
            buttonX = (this.width - buttonWidth) / 2;
            buttonY = maxBottomY + 6;
        } else {
            // High GUI scales (4/5): place cleanly at top-right so it never overlaps vanilla buttons
            Text label = fc.getLanguageManager().text("fireclient.pause.settings");
            buttonWidth = Math.min(136, Math.max(96, this.textRenderer.getWidth(label) + 18));
            buttonX = Math.max(6, this.width - buttonWidth - 8);
            buttonY = 8;
        }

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
