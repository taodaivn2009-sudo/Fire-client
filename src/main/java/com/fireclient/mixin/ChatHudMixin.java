package com.fireclient.mixin;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.module.impl.ChatCustomizerModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Chat Customizer Mixin (Minecraft 1.21.4):
 * - Stacks consecutive identical messages with [x2], [x3] purely inside ChatHud display.
 *   (Runs strictly after ClientReceiveMessageEvents.GAME so AutoLoginModule is never affected.)
 * - Removes dark chat background fills when hide_background is enabled.
 * - Expands chat history limit from 100 to 500 lines when extended_history is enabled.
 */
@Mixin(ChatHud.class)
public abstract class ChatHudMixin {

    @Shadow
    @Final
    private List<ChatHudLine> messages;

    @Shadow
    @Final
    private List<ChatHudLine.Visible> visibleMessages;

    @Unique
    private String fireclient$lastRawMessage = null;

    @Unique
    private int fireclient$duplicateCount = 1;

    @Unique
    private int fireclient$lastVisibleLineCount = 0;

    @Unique
    private ChatHudLine.Visible fireclient$prevVisibleHead = null;

    @Unique
    private static ChatCustomizerModule fireclient$getModule() {
        if (!LicenseManager.isAuthorized()) {
            return null;
        }
        FireClient fc = FireClient.getInstance();
        if (fc == null || fc.getModuleManager() == null) {
            return null;
        }
        return fc.getModuleManager().getModule(ChatCustomizerModule.class);
    }

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private Text fireclient$stackConsecutiveMessages(Text message) {
        this.fireclient$prevVisibleHead = this.visibleMessages.isEmpty() ? null : this.visibleMessages.get(0);

        ChatCustomizerModule mod = fireclient$getModule();
        if (mod == null || !mod.shouldStackMessages() || message == null) {
            this.fireclient$lastRawMessage = null;
            this.fireclient$duplicateCount = 1;
            this.fireclient$lastVisibleLineCount = 0;
            return message;
        }

        String raw = message.getString();
        if (raw == null || raw.isEmpty()) {
            this.fireclient$lastRawMessage = null;
            this.fireclient$duplicateCount = 1;
            this.fireclient$lastVisibleLineCount = 0;
            return message;
        }

        if (raw.equals(this.fireclient$lastRawMessage) && !this.messages.isEmpty()) {
            this.fireclient$duplicateCount++;
            this.messages.remove(0);

            int toRemove = Math.min(this.fireclient$lastVisibleLineCount, this.visibleMessages.size());
            for (int i = 0; i < toRemove; i++) {
                this.visibleMessages.remove(0);
            }
            this.fireclient$prevVisibleHead = this.visibleMessages.isEmpty() ? null : this.visibleMessages.get(0);

            return message.copy().append(
                    Text.literal(" [x" + this.fireclient$duplicateCount + "]").formatted(Formatting.GRAY)
            );
        }

        this.fireclient$lastRawMessage = raw;
        this.fireclient$duplicateCount = 1;
        return message;
    }

    @Inject(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("TAIL")
    )
    private void fireclient$recordAddedVisibleLines(
            Text message,
            @Nullable MessageSignatureData signatureData,
            @Nullable MessageIndicator indicator,
            CallbackInfo ci
    ) {
        if (this.visibleMessages.isEmpty()) {
            this.fireclient$lastVisibleLineCount = 0;
            return;
        }
        if (this.fireclient$prevVisibleHead == null) {
            this.fireclient$lastVisibleLineCount = this.visibleMessages.size();
            return;
        }
        int limit = Math.min(32, this.visibleMessages.size());
        int added = 1;
        for (int i = 0; i < limit; i++) {
            if (this.visibleMessages.get(i) == this.fireclient$prevVisibleHead) {
                added = i;
                break;
            }
        }
        this.fireclient$lastVisibleLineCount = Math.max(0, added);
        this.fireclient$prevVisibleHead = null;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void fireclient$resetStackStateOnClear(boolean clearHistory, CallbackInfo ci) {
        this.fireclient$lastRawMessage = null;
        this.fireclient$duplicateCount = 1;
        this.fireclient$lastVisibleLineCount = 0;
        this.fireclient$prevVisibleHead = null;
    }

    @ModifyConstant(
            method = {
                    "addVisibleMessage(Lnet/minecraft/client/gui/hud/ChatHudLine;)V",
                    "addMessage(Lnet/minecraft/client/gui/hud/ChatHudLine;)V"
            },
            constant = @Constant(intValue = 100),
            require = 0
    )
    private int fireclient$expandChatHistoryLimit(int originalLimit) {
        ChatCustomizerModule mod = fireclient$getModule();
        if (mod != null) {
            return mod.getHistoryLimit();
        }
        return originalLimit;
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"
            ),
            require = 0
    )
    private void fireclient$hideChatBackground(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        ChatCustomizerModule mod = fireclient$getModule();
        if (mod != null && mod.shouldHideBackground() && (color & 0x00FFFFFF) == 0) {
            return;
        }
        context.fill(x1, y1, x2, y2, color);
    }
}
