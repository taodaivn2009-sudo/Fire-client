package com.fireclient.ui;

import com.fireclient.FireClient;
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

/**
 * Feather Client-style in-game HUD Layout Editor Hub.
 * Responsive across all Minecraft GUI scales with safe minimum widget bounds so
 * corner Gear & Minus buttons never collide, and centered quick-action hub.
 */
public final class FireHudEditorScreen extends Screen {

    private final @Nullable Screen parent;
    private final List<ActionBox> actionBoxes = new ArrayList<>();

    private @Nullable HudModule draggingModule = null;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    public FireHudEditorScreen(@Nullable Screen parent) {
        super(Text.literal("FireClient HUD Editor"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x45080A10);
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
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        actionBoxes.clear();

        MinecraftClient mc = this.client;
        FireClient fc = FireClient.getInstance();
        if (mc == null || fc == null) {
            return;
        }
        LanguageManager lang = fc.getLanguageManager();

        // 1. Render every enabled HUD widget with interactive Feather-style drag frame
        for (HudModule hud : fc.getModuleManager().getHudModules()) {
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
                    ? FireTheme.CRIMSON_BRIGHT
                    : (hovered ? FireTheme.TEXT_PRIMARY : FireTheme.HUD_EDIT_BORDER);
            context.fill(bx, by, bx + boxW, by + boxH, hovered ? 0x38202A3E : 0x22101520);
            context.drawBorder(bx - 1, by - 1, boxW + 2, boxH + 2, borderCol);

            String title = lang.tr(hud.getNameKey());
            int labelY = by > 14 ? by - 11 : by + boxH + 3;
            context.drawTextWithShadow(this.textRenderer, title, bx, labelY,
                    hovered ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_SECONDARY);

            // Corner quick controls (Cyan gear bottom-left, Red minus bottom-right)
            int iconBtnSize = 11;
            int gearX = bx + 2;
            int gearY = by + boxH - iconBtnSize - 2;
            int minusX = bx + boxW - iconBtnSize - 2;
            int minusY = gearY;

            boolean gearHover = inside(mouseX, mouseY, gearX, gearY, iconBtnSize, iconBtnSize);
            FireTheme.drawPanel(context, gearX, gearY, iconBtnSize, iconBtnSize,
                    gearHover ? 0xFF143540 : 0xDD0E131B, FireTheme.HUD_GEAR_CYAN);
            context.fill(gearX + 4, gearY + 4, gearX + 7, gearY + 7, FireTheme.HUD_GEAR_CYAN);

            boolean minusHover = inside(mouseX, mouseY, minusX, minusY, iconBtnSize, iconBtnSize);
            FireTheme.drawPanel(context, minusX, minusY, iconBtnSize, iconBtnSize,
                    minusHover ? 0xFF47151C : 0xDD0E131B, FireTheme.HUD_REMOVE_RED);
            FireTheme.drawMinusIcon(context, minusX + iconBtnSize / 2, minusY + iconBtnSize / 2, FireTheme.HUD_REMOVE_RED);
        }

        // 2. Centered Feather-style Hub (adapts to small GUI scales cleanly)
        int cx = this.width / 2;
        int cy = this.height / 2;
        boolean compact = this.height < 230;

        FireTheme.drawEmblem(context, cx, cy - (compact ? 26 : 34), compact ? 10 : 12);

        int mainBtnW = Math.min(148, this.width - 36);
        int mainBtnH = compact ? 20 : 24;
        int mainBtnX = cx - mainBtnW / 2;
        int mainBtnY = cy - (mainBtnH / 2);
        boolean mainHover = inside(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH);
        FireTheme.drawPanel(
                context,
                mainBtnX,
                mainBtnY,
                mainBtnW,
                mainBtnH,
                mainHover ? FireTheme.CRIMSON : 0xF012151D,
                mainHover ? FireTheme.CRIMSON_BRIGHT : FireTheme.BORDER_HOVER
        );
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.ui.hud_hub_title"), mainBtnW - 10),
                cx,
                mainBtnY + (mainBtnH - this.textRenderer.fontHeight) / 2 + 1,
                FireTheme.TEXT_PRIMARY
        );
        actionBoxes.add(new ActionBox(mainBtnX, mainBtnY, mainBtnW, mainBtnH, () ->
                mc.setScreen(new FireClientScreen(parent, FireClientScreen.NavTab.MODS, null))
        ));

        // 5 square quick-action icon buttons underneath
        int sq = compact ? 19 : 22;
        int sqGap = compact ? 4 : 6;
        int count = 5;
        int rowW = count * sq + (count - 1) * sqGap;
        int rx = cx - rowW / 2;
        int ry = mainBtnY + mainBtnH + (compact ? 6 : 8);

        for (int i = 0; i < count; i++) {
            int bx = rx + i * (sq + sqGap);
            boolean hov = inside(mouseX, mouseY, bx, ry, sq, sq);
            boolean isClose = i == 4;
            int fill = hov
                    ? (isClose ? FireTheme.CRIMSON : FireTheme.BG_CARD_HOVER)
                    : 0xEE12151D;
            int border = hov
                    ? (isClose ? FireTheme.CRIMSON_BRIGHT : FireTheme.CRIMSON)
                    : FireTheme.BORDER;
            FireTheme.drawPanel(context, bx, ry, sq, sq, fill, border);

            int iconCx = bx + sq / 2;
            int iconCy = ry + sq / 2;
            int txtY = ry + (sq - this.textRenderer.fontHeight) / 2 + 1;
            switch (i) {
                case 0 -> {
                    FireTheme.drawGridIcon(context, iconCx, iconCy, FireTheme.TEXT_PRIMARY);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () ->
                            mc.setScreen(new FireClientScreen(parent, FireClientScreen.NavTab.MODS, null))));
                }
                case 1 -> {
                    FireTheme.drawGearIcon(context, iconCx, iconCy, FireTheme.TEXT_PRIMARY);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () ->
                            mc.setScreen(new FireClientScreen(parent, FireClientScreen.NavTab.SETTINGS, null))));
                }
                case 2 -> {
                    context.drawCenteredTextWithShadow(this.textRenderer, lang.getModeLabel(), iconCx, txtY, FireTheme.TEXT_PRIMARY);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () -> {
                        fc.getLanguageManager().cycleMode();
                        fc.saveConfig();
                    }));
                }
                case 3 -> {
                    FireTheme.drawResetIcon(context, iconCx, iconCy, FireTheme.TEXT_PRIMARY);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, () -> fc.getModuleManager().resetAllHudPositions()));
                }
                case 4 -> {
                    context.drawCenteredTextWithShadow(this.textRenderer, "X", iconCx, txtY, FireTheme.TEXT_PRIMARY);
                    actionBoxes.add(new ActionBox(bx, ry, sq, sq, this::close));
                }
                default -> {
                }
            }
        }

        // Trimmed helper hint at bottom
        String hint = this.textRenderer.trimToWidth(lang.tr("fireclient.ui.hud_drag_hint"), Math.max(100, this.width - 20));
        context.drawCenteredTextWithShadow(this.textRenderer, hint, cx, this.height - 15, FireTheme.TEXT_SECONDARY);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        // Check center hub buttons first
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

        // Check HUD widgets in reverse order (top-most first)
        List<HudModule> huds = fc.getModuleManager().getHudModules();
        for (int i = huds.size() - 1; i >= 0; i--) {
            HudModule hud = huds.get(i);
            if (!hud.isEnabled()) {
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
