package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;

/**
 * Chat Customizer module:
 * - Stacks consecutive identical messages inside ChatHud with a trailing [x2], [x3] counter.
 *   (Operates strictly at ChatHud display level; NEVER cancels or alters ClientReceiveMessageEvents.GAME
 *   so AutoLoginModule continues receiving raw server system messages cleanly.)
 * - Optional transparent chat background (removes dark backdrop behind messages).
 * - Optional extended chat history limit (100 -> 500 lines).
 */
public final class ChatCustomizerModule extends Module {

    public static final int DEFAULT_HISTORY_LIMIT = 100;
    public static final int EXTENDED_HISTORY_LIMIT = 500;

    private final BooleanSetting stackMessages;
    private final BooleanSetting hideBackground;
    private final BooleanSetting extendedHistory;

    public ChatCustomizerModule() {
        super(
                "chat_customizer",
                "fireclient.module.chat_customizer.name",
                "fireclient.module.chat_customizer.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.CHAT_CUSTOMIZER,
                Keybind.none(),
                false
        );

        this.stackMessages = addSetting(new BooleanSetting(
                "stack_messages",
                "fireclient.setting.chat_customizer.stack_messages",
                true
        ));
        this.hideBackground = addSetting(new BooleanSetting(
                "hide_background",
                "fireclient.setting.chat_customizer.hide_background",
                false
        ));
        this.extendedHistory = addSetting(new BooleanSetting(
                "extended_history",
                "fireclient.setting.chat_customizer.extended_history",
                true
        ));
    }

    public boolean shouldStackMessages() {
        return isEnabled() && stackMessages.isEnabled();
    }

    public boolean shouldHideBackground() {
        return isEnabled() && hideBackground.isEnabled();
    }

    public int getHistoryLimit() {
        return (isEnabled() && extendedHistory.isEnabled())
                ? EXTENDED_HISTORY_LIMIT
                : DEFAULT_HISTORY_LIMIT;
    }
}
