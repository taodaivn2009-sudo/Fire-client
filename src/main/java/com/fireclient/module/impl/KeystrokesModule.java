package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.event.EventManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;

/**
 * Draggable Keystrokes HUD displaying live key press states for WASD, LMB/RMB, Space, and Shift.
 * Each key section can be independently toggled and recolored.
 */
public final class KeystrokesModule extends HudModule {

    private static final int KEY_SIZE = 20;
    private static final int GAP = 2;

    private final BooleanSetting showWasd;
    private final BooleanSetting showMouse;
    private final BooleanSetting showMouseCps;
    private final BooleanSetting showSpace;
    private final BooleanSetting showShift;
    private final ColorSetting pressedColor;
    private final ColorSetting textColor;

    public KeystrokesModule() {
        super(
                "keystrokes",
                "fireclient.module.keystrokes.name",
                "fireclient.module.keystrokes.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.KEYSTROKES,
                Keybind.none(),
                false,
                0.015,
                0.15
        );

        this.showWasd = addSetting(new BooleanSetting(
                "show_wasd",
                "fireclient.setting.keystrokes.wasd",
                true
        ));
        this.showMouse = addSetting(new BooleanSetting(
                "show_mouse",
                "fireclient.setting.keystrokes.mouse",
                true
        ));
        this.showMouseCps = addSetting(new BooleanSetting(
                "show_mouse_cps",
                "fireclient.setting.keystrokes.mouse_cps",
                true
        ));
        this.showSpace = addSetting(new BooleanSetting(
                "show_space",
                "fireclient.setting.keystrokes.space",
                true
        ));
        this.showShift = addSetting(new BooleanSetting(
                "show_shift",
                "fireclient.setting.keystrokes.shift",
                true
        ));
        this.pressedColor = addSetting(new ColorSetting(
                "pressed_color",
                "fireclient.setting.keystrokes.pressed_color",
                217, 43, 58, 220
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.keystrokes.text_color",
                255, 255, 255, 255
        ));
    }

    private int totalWidth() {
        return KEY_SIZE * 3 + GAP * 2;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        return totalWidth();
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        int h = 0;
        if (showWasd.isEnabled()) {
            h += KEY_SIZE * 2 + GAP;
        }
        if (showMouse.isEnabled()) {
            if (h > 0) h += GAP;
            h += showMouseCps.isEnabled() ? 22 : 18;
        }
        if (showSpace.isEnabled()) {
            if (h > 0) h += GAP;
            h += 14;
        }
        if (showShift.isEnabled()) {
            if (h > 0) h += GAP;
            h += 14;
        }
        return Math.max(18, h);
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null || client.options == null) {
            return;
        }
        GameOptions opts = client.options;
        int w = totalWidth();
        int curY = 0;

        boolean wDown = editing || opts.forwardKey.isPressed();
        boolean aDown = !editing && opts.leftKey.isPressed();
        boolean sDown = !editing && opts.backKey.isPressed();
        boolean dDown = !editing && opts.rightKey.isPressed();
        boolean spaceDown = !editing && opts.jumpKey.isPressed();
        boolean shiftDown = !editing && opts.sneakKey.isPressed();

        FireClient fc = FireClient.getInstance();
        EventManager em = fc != null ? fc.getEventManager() : null;
        boolean lmbDown = editing || (em != null && em.isLeftMouseDown()) || opts.attackKey.isPressed();
        boolean rmbDown = !editing && ((em != null && em.isRightMouseDown()) || opts.useKey.isPressed());
        int lmbCps = em != null ? em.getLeftCps() : 0;
        int rmbCps = em != null ? em.getRightCps() : 0;
        if (editing && lmbCps == 0) {
            lmbCps = 11;
            rmbCps = 7;
        }

        if (showWasd.isEnabled()) {
            drawKeyCap(context, client, KEY_SIZE + GAP, curY, KEY_SIZE, KEY_SIZE, "W", null, wDown);
            curY += KEY_SIZE + GAP;
            drawKeyCap(context, client, 0, curY, KEY_SIZE, KEY_SIZE, "A", null, aDown);
            drawKeyCap(context, client, KEY_SIZE + GAP, curY, KEY_SIZE, KEY_SIZE, "S", null, sDown);
            drawKeyCap(context, client, (KEY_SIZE + GAP) * 2, curY, KEY_SIZE, KEY_SIZE, "D", null, dDown);
            curY += KEY_SIZE + GAP;
        }

        if (showMouse.isEnabled()) {
            int btnW = (w - GAP) / 2;
            int btnH = showMouseCps.isEnabled() ? 22 : 18;
            String lSub = showMouseCps.isEnabled() ? (lmbCps + " CPS") : null;
            String rSub = showMouseCps.isEnabled() ? (rmbCps + " CPS") : null;
            drawKeyCap(context, client, 0, curY, btnW, btnH, "LMB", lSub, lmbDown);
            drawKeyCap(context, client, btnW + GAP, curY, w - btnW - GAP, btnH, "RMB", rSub, rmbDown);
            curY += btnH + GAP;
        }

        if (showSpace.isEnabled()) {
            drawSpaceCap(context, 0, curY, w, 14, spaceDown);
            curY += 14 + GAP;
        }

        if (showShift.isEnabled()) {
            drawKeyCap(context, client, 0, curY, w, 14, "SHIFT", null, shiftDown);
        }
    }

    private void drawKeyCap(
            DrawContext ctx,
            MinecraftClient client,
            int x,
            int y,
            int w,
            int h,
            String title,
            String subtitle,
            boolean pressed
    ) {
        int bg = pressed ? pressedColor.getArgb() : (isShowBackground() ? FireTheme.hudBg() : 0x5510131A);
        int border = pressed ? FireTheme.accentBright() : FireTheme.hudBorder();
        FireTheme.drawPanel(ctx, x, y, w, h, bg, border);

        int col = pressed ? 0xFFFFFFFF : resolveHudTextColor(textColor);
        if (subtitle == null) {
            int ty = y + (h - client.textRenderer.fontHeight) / 2 + 1;
            ctx.drawCenteredTextWithShadow(client.textRenderer, title, x + w / 2, ty, col);
        } else {
            ctx.drawCenteredTextWithShadow(client.textRenderer, title, x + w / 2, y + 3, col);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(x + w / 2.0f, y + 13.0f, 0.0f);
            ctx.getMatrices().scale(0.68f, 0.68f, 1.0f);
            ctx.drawCenteredTextWithShadow(client.textRenderer, subtitle, 0, 0, pressed ? 0xFFFFFFFF : FireTheme.textSecondary());
            ctx.getMatrices().pop();
        }
    }

    private void drawSpaceCap(DrawContext ctx, int x, int y, int w, int h, boolean pressed) {
        int bg = pressed ? pressedColor.getArgb() : (isShowBackground() ? FireTheme.hudBg() : 0x5510131A);
        int border = pressed ? FireTheme.accentBright() : FireTheme.hudBorder();
        FireTheme.drawPanel(ctx, x, y, w, h, bg, border);
        int barW = Math.max(14, w - 22);
        int barX = x + (w - barW) / 2;
        int barY = y + h / 2 - 1;
        ctx.fill(barX, barY, barX + barW, barY + 2, pressed ? 0xFFFFFFFF : resolveHudTextColor(textColor));
    }
}
