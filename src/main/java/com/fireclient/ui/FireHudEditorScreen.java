package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.module.HudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Feather Client-style in-game HUD Layout Editor Hub.
 * Supports drag-drop positioning, mouse-wheel widget scaling, per-widget quick settings/hide,
 * live X/Y & scale readout while dragging, and one-click Reset Layout.
 */
public final class FireHudEditorScreen extends Screen {

    private final @Nullable Screen parent;
    private final List<ActionBox> actionBoxes = new ArrayList<>();

    private @Nullable HudModule draggingModule = null;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;
    private boolean backgroundRenderedThisFrame = false;

    public FireHudEditorScreen(@Nullable Screen parent) {
        super(Text.literal("FireClient HUD Editor"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.backgroundRenderedThisFrame) {
            return;
        }
        this.backgroundRenderedThisFrame = true;

        if (this.client != null && this.client.world == null) {
            if (FireTheme.isDark()) {
                context.fillGradient(0, 0, this.width, this.height, 0xFF0C0204, 0xFF210706);
                context.fillGradient(0, this.height / 2, this.width, this.height, 0x00FF4D08, 0x36FF4D08);
            } else {
                context.fillGradient(0, 0, this.width, this.height, 0xFFF5ECE4, 0xFFEBDDD2);
            }
            return;
        }
        context.fill(0, 0, this.width, this.height, FireTheme.isDark() ? 0x45080A10 : 0x45CBD5E1);
    }

    private int[] computeWidgetBox(HudModule hud, MinecraftClient mc) {
        int rawW = hud.getScaledWidth(mc);
        int rawH = hud.getScaledHeight(mc);
        int boxW = Math.max(42, rawW);
        int boxH = Math.max(24, rawH + (rawH < 24 ? 10 : 0));
        int bx = hud.getHudPixelX(this.width, rawW);
        int by = hud.getHudPixelY(this.height, rawH);
        if (bx + boxW > this.width - 2) {
            bx = Math.max(2, this.width - boxW - 2);
        }
        if (by + boxH > this.height - 2) {
            by = Math.max(2, this.height - boxH - 2);
        }
        return new int[]{bx, by, boxW, boxH};
    }

    @Override
    protected void init() {
        super.init();
        if (!LicenseManager.isAuthorized() && this.client != null) {
            this.client.setScreen(new FireClientScreen(this.parent));
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!LicenseManager.isAuthorized()) {
            if (this.client != null) {
                this.client.setScreen(new FireClientScreen(this.parent));
            }
            return;
        }
        this.backgroundRenderedThisFrame = false;
        try {
            this.renderBackground(context, mouseX, mouseY, delta);
            actionBoxes.clear();

            MinecraftClient mc = this.client;
            FireClient fc = FireClient.getInstance();
            if (mc == null || fc == null) {
                return;
            }
            LanguageManager lang = fc.getLanguageManager();

        // 1. Render every allowed & enabled HUD widget with interactive Feather-style drag frame
        boolean hasAnyAllowedHud = false;
        for (HudModule hud : fc.getModuleManager().getHudModules()) {
            if (!LicenseManager.isModuleAllowed(hud.getId())) {
                continue;
            }
            hasAnyAllowedHud = true;
            if (!hud.isEnabled()) {
                continue;
            }
            int[] box = computeWidgetBox(hud, mc);
            int bx = box[0];
            int by = box[1];
            int boxW = box[2];
            int boxH = box[3];
            boolean hovered = inside(mouseX, mouseY, bx, by, boxW, boxH) || draggingModule == hud;

            hud.renderHud(context, mc, true);

            int borderCol = draggingModule == hud
                    ? FireTheme.accentBright()
                    : (hovered ? FireTheme.textPrimary() : FireTheme.withAlpha(FireTheme.accent(), 0xCC));
            context.fill(bx, by, bx + boxW, by + boxH,
                    FireTheme.withAlpha(hovered ? FireTheme.bgCardHover() : FireTheme.bgCard(), hovered ? 0x58 : 0x34));
            context.drawBorder(bx - 1, by - 1, boxW + 2, boxH + 2, borderCol);

            String title = lang.tr(hud.getNameKey());
            if (hovered) {
                title = title + String.format(Locale.ROOT, " (%.1fx | %d,%d)", hud.getHudScale(), bx, by);
            }
            int labelY = by > 14 ? by - 11 : by + boxH + 3;
            context.drawTextWithShadow(this.textRenderer, title, bx, labelY,
                    hovered ? FireTheme.textPrimary() : FireTheme.textSecondary());

            // Corner quick controls (Accent gear bottom-left, Error minus bottom-right)
            int iconBtnSize = 11;
            int gearX = bx + 2;
            int gearY = by + boxH - iconBtnSize - 2;
            int minusX = bx + boxW - iconBtnSize - 2;
            int minusY = gearY;

            boolean gearHover = inside(mouseX, mouseY, gearX, gearY, iconBtnSize, iconBtnSize);
            FireTheme.drawPanel(context, gearX, gearY, iconBtnSize, iconBtnSize,
                    gearHover ? FireTheme.accentSoftBg() : FireTheme.bgControl(), FireTheme.accentBright());
            context.fill(gearX + 4, gearY + 4, gearX + 7, gearY + 7, FireTheme.accentBright());

            boolean minusHover = inside(mouseX, mouseY, minusX, minusY, iconBtnSize, iconBtnSize);
            FireTheme.drawPanel(context, minusX, minusY, iconBtnSize, iconBtnSize,
                    minusHover ? FireTheme.withAlpha(FireTheme.statusError(), 0x66) : FireTheme.bgControl(), FireTheme.statusError());
            FireTheme.drawMinusIcon(context, minusX + iconBtnSize / 2, minusY + iconBtnSize / 2, FireTheme.statusError());
        }

        // 2. Centered Feather-style Hub
        int cx = this.width / 2;
        int cy = this.height / 2;
        boolean compact = this.height < 230;

        FireTheme.drawEmblem(context, cx, cy - (compact ? 26 : 34), compact ? 10 : 12);

        int mainBtnW = Math.min(148, this.width - 36);
        int mainBtnH = compact ? 20 : 24;
        int mainBtnX = cx - mainBtnW / 2;
        int mainBtnY = cy - (mainBtnH / 2);
        boolean mainHover = inside(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH);
        FireTheme.drawInfernalButton(context, mainBtnX, mainBtnY, mainBtnW, mainBtnH, mainHover ? 1.0f : 0.0f, true, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.ui.hud_hub_title"), mainBtnW - 10),
                cx,
                mainBtnY + (mainBtnH - this.textRenderer.fontHeight) / 2 + 1,
                FireTheme.textOnAccent()
        );
        actionBoxes.add(new ActionBox(mainBtnX, mainBtnY, mainBtnW, mainBtnH, () ->
                mc.setScreen(new FireClientScreen(parent, FireClientScreen.NavTab.MODS, null))
        ));

        int sq = compact ? 19 : 22;
        int sqGap = compact ? 4 : 6;
        int count = 6;
        int rowW = count * sq + (count - 1) * sqGap;
        int rx = cx - rowW / 2;
        int ry = mainBtnY + mainBtnH + (compact ? 6 : 8);

        for (int i = 0; i < count; i++) {
            int bx = rx + i * (sq + sqGap);
            boolean hov = inside(mouseX, mouseY, bx, ry, sq, sq);
            boolean isClose = i == 5;
            FireTheme.drawInfernalButton(context, bx, ry, sq, sq, hov ? 1.0f : 0.0f, false, isClose, false);

            int iconCx = bx + sq / 2;
            int iconCy = ry + sq / 2;
            int txtY = ry + (sq - this.textRenderer.fontHeight) / 2 + 1;
            int iconCol = (hov && isClose) ? FireTheme.statusError() : FireTheme.textPrimary();
            switch (i) {
                case 0 -> {
                    FireTheme.drawGridIcon(context, iconCx, iconCy, iconCol);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () ->
                            mc.setScreen(new FireClientScreen(parent, FireClientScreen.NavTab.MODS, null))));
                }
                case 1 -> {
                    FireTheme.drawPaletteIcon(context, iconCx, iconCy, iconCol);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () ->
                            mc.setScreen(new FireClientScreen(parent, FireClientScreen.NavTab.THEME, null))));
                }
                case 2 -> {
                    FireTheme.drawProfilesIcon(context, iconCx, iconCy, iconCol);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () ->
                            mc.setScreen(new FireClientScreen(parent, FireClientScreen.NavTab.PROFILES, null))));
                }
                case 3 -> {
                    context.drawCenteredTextWithShadow(this.textRenderer, lang.getModeLabel(), iconCx, txtY, iconCol);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () -> {
                        fc.getLanguageManager().cycleMode();
                        fc.saveConfig();
                    }));
                }
                case 4 -> {
                    FireTheme.drawResetIcon(context, iconCx, iconCy, iconCol);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () -> fc.getModuleManager().resetAllHudPositions()));
                }
                case 5 -> {
                    context.drawCenteredTextWithShadow(this.textRenderer, "X", iconCx, txtY, iconCol);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, this::close));
                }
                default -> {
                }
            }
        }

        String hintKey = hasAnyAllowedHud ? "fireclient.ui.hud_drag_hint" : "fireclient.license.no_hud_modules";
        String hint = this.textRenderer.trimToWidth(lang.tr(hintKey), Math.max(100, this.width - 20));
        context.drawCenteredTextWithShadow(this.textRenderer, hint, cx, this.height - 15,
                hasAnyAllowedHud ? FireTheme.textSecondary() : FireTheme.statusWarning());

        super.render(context, mouseX, mouseY, delta);
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        MinecraftClient mc = this.client;
        FireClient fc = FireClient.getInstance();
        if (mc != null && fc != null && verticalAmount != 0.0) {
            List<HudModule> huds = fc.getModuleManager().getHudModules();
            for (int i = huds.size() - 1; i >= 0; i--) {
                HudModule hud = huds.get(i);
                if (!LicenseManager.isModuleAllowed(hud.getId()) || !hud.isEnabled()) {
                    continue;
                }
                int[] box = computeWidgetBox(hud, mc);
                if (inside(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
                    hud.adjustHudScale(verticalAmount > 0 ? 0.1 : -0.1);
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        for (ActionBox box : actionBoxes) {
            if (inside(mouseX, mouseY, box.x, box.y, box.w, box.h)) {
                playClick();
                box.action.run();
                return true;
            }
        }

        MinecraftClient mc = this.client;
        FireClient fc = FireClient.getInstance();
        if (mc == null || fc == null) {
            return false;
        }

        List<HudModule> huds = fc.getModuleManager().getHudModules();
        for (int i = huds.size() - 1; i >= 0; i--) {
            HudModule hud = huds.get(i);
            if (!LicenseManager.isModuleAllowed(hud.getId()) || !hud.isEnabled()) {
                continue;
            }
            int[] box = computeWidgetBox(hud, mc);
            int bx = box[0];
            int by = box[1];
            int boxW = box[2];
            int boxH = box[3];

            int iconBtnSize = 11;
            int gearX = bx + 2;
            int gearY = by + boxH - iconBtnSize - 2;
            int minusX = bx + boxW - iconBtnSize - 2;
            int minusY = gearY;

            if (inside(mouseX, mouseY, gearX, gearY, iconBtnSize, iconBtnSize)) {
                playClick();
                mc.setScreen(new FireClientScreen(this, FireClientScreen.NavTab.MODS, hud));
                return true;
            }
            if (inside(mouseX, mouseY, minusX, minusY, iconBtnSize, iconBtnSize)) {
                playClick();
                hud.setEnabled(false);
                return true;
            }
            if (inside(mouseX, mouseY, bx, by, boxW, boxH)) {
                this.draggingModule = hud;
                int rawW = hud.getScaledWidth(mc);
                int rawH = hud.getScaledHeight(mc);
                this.dragOffsetX = (int) Math.round(mouseX) - hud.getHudPixelX(this.width, rawW);
                this.dragOffsetY = (int) Math.round(mouseY) - hud.getHudPixelY(this.height, rawH);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && draggingModule != null && this.client != null) {
            int boxW = draggingModule.getScaledWidth(this.client);
            int boxH = draggingModule.getScaledHeight(this.client);
            int nextX = (int) Math.round(mouseX) - dragOffsetX;
            int nextY = (int) Math.round(mouseY) - dragOffsetY;
            draggingModule.setHudPixelPosition(nextX, nextY, this.width, this.height, boxW, boxH);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingModule != null) {
            draggingModule = null;
            FireClient fc = FireClient.getInstance();
            if (fc != null) {
                fc.saveConfig();
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        FireClient fc = FireClient.getInstance();
        if (fc != null) {
            fc.saveConfig();
        }
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void playClick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private record ActionBox(int x, int y, int w, int h, Runnable action) {
    }
}
