package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.setting.ColorSetting;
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
import java.util.function.BiConsumer;

/**
 * Lunar Client-inspired 15x15 Custom Crosshair Pixel Editor for FireClient (Minecraft 1.21.4).
 *
 * - 15x15 interactive pixel canvas with center cell (7, 7) highlighted.
 * - PC & Mobile touch friendly: left tap/drag toggles/paints smoothly; right click/drag erases.
 * - Tools: 4-way Symmetry toggle, Clear, Reset, 1:1 Real-Size Live Preview, Color Swatches,
 *   Outline toggle, Opacity slider, and Scale slider (1x-4x).
 */
public final class CrosshairEditorScreen extends Screen {

    private static final int[] COLOR_PRESETS = new int[]{
            0xFFFFFF, // Pure White
            0xFF3B30, // PvP Red
            0xFF6A14, // Infernal Orange
            0xFFD43B, // Molten Gold
            0x3CE86A, // Neon Green
            0x22E5FF, // Cyber Cyan
            0x4C8DFF, // Cobalt Blue
            0xFF4FD8  // Neon Pink
    };

    private final @Nullable Screen parent;
    private final CrosshairModule crosshair;
    private final List<ClickZone> clickZones = new ArrayList<>();

    private int modalX, modalY, modalW, modalH;
    private int gridX, gridY, cellSize, gridPixelW;

    private boolean paintingLeft = false;
    private boolean paintingRight = false;
    private boolean leftPaintValue = true;
    private int lastPaintedCellX = -1;
    private int lastPaintedCellY = -1;

    private boolean draggingOpacity = false;
    private boolean draggingScale = false;
    private int activeSliderX = 0;
    private int activeSliderW = 1;
    private boolean backgroundRenderedThisFrame = false;

    public CrosshairEditorScreen(@Nullable Screen parent, CrosshairModule crosshair) {
        super(Text.literal("Custom Crosshair Editor"));
        this.parent = parent;
        this.crosshair = crosshair;
    }

    @Override
    protected void init() {
        super.init();
        // Automatically activate Custom Drawn mode when opening the 15x15 editor
        if (!crosshair.isCustomDrawnMode()) {
            crosshair.setCustomDrawnMode(true);
        }
        computeLayout();
    }

    private void computeLayout() {
        int marginX = this.width < 420 ? 8 : 18;
        int marginY = this.height < 260 ? 8 : 16;

        this.modalW = Math.min(540, Math.max(260, this.width - marginX * 2));
        this.modalH = Math.min(330, Math.max(196, this.height - marginY * 2));
        this.modalX = (this.width - this.modalW) / 2;
        this.modalY = (this.height - this.modalH) / 2;

        int headerH = 28;
        int footerH = 26;
        int bodyH = Math.max(120, this.modalH - headerH - footerH - 12);

        int maxGridByH = Math.max(90, bodyH - 18);
        int maxGridByW = Math.max(90, (int) (this.modalW * 0.50f));
        int maxGridPx = Math.min(maxGridByH, maxGridByW);

        this.cellSize = Math.max(6, Math.min(16, maxGridPx / CrosshairModule.GRID_SIZE));
        this.gridPixelW = this.cellSize * CrosshairModule.GRID_SIZE;
        this.gridX = this.modalX + 14;
        this.gridY = this.modalY + headerH + Math.max(8, (bodyH - this.gridPixelW) / 2);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.backgroundRenderedThisFrame) {
            return;
        }
        this.backgroundRenderedThisFrame = true;

        FireClient fc = FireClient.getInstance();
        if (this.client != null && this.client.world == null) {
            if (fc != null && fc.getBackgroundManager() != null && fc.getBackgroundManager().isApplyToMenuScreen()) {
                if (fc.getBackgroundManager().renderCustomBackground(context, this.width, this.height, 0.35f)) {
                    return;
                }
            }
            FireTheme.drawMenuBackdrop(context, this.width, this.height);
            return;
        }
        context.fill(0, 0, this.width, this.height, FireTheme.bgBackdrop());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!LicenseManager.isModuleAllowed(crosshair.getId())) {
            close();
            return;
        }
        computeLayout();
        this.backgroundRenderedThisFrame = false;
        try {
            this.renderBackground(context, mouseX, mouseY, delta);
            clickZones.clear();

            FireClient fc = FireClient.getInstance();
            LanguageManager lang = fc.getLanguageManager();

        // Main Themed Modal Container
        FireTheme.drawChamferedPanel(
                context,
                modalX,
                modalY,
                modalW,
                modalH,
                FireTheme.bgPanel(),
                FireTheme.darken(FireTheme.bgPanel(), 0.84f),
                FireTheme.borderHover(),
                FireTheme.accentBright(),
                4
        );

        // Header Bar
        int headerY = modalY + 9;
        FireTheme.drawEmblem(context, modalX + 18, headerY + 4, 6);
        context.drawTextWithShadow(
                this.textRenderer,
                lang.tr("fireclient.crosshair_editor.title"),
                modalX + 30,
                headerY,
                FireTheme.textPrimary()
        );

        // Top-right Close / Done button
        int doneW = Math.max(58, this.textRenderer.getWidth(lang.tr("fireclient.crosshair_editor.done")) + 16);
        int doneH = 18;
        int doneX = modalX + modalW - doneW - 10;
        int doneY = modalY + 6;
        boolean doneHov = isInside(mouseX, mouseY, doneX, doneY, doneW, doneH);
        FireTheme.drawInfernalButton(context, doneX, doneY, doneW, doneH, doneHov ? 1.0f : 0.0f, true, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                lang.tr("fireclient.crosshair_editor.done"),
                doneX + doneW / 2,
                doneY + 5,
                FireTheme.textOnAccent()
        );
        addZone(doneX, doneY, doneW, doneH, this::close);

        context.fill(modalX + 8, modalY + 28, modalX + modalW - 8, modalY + 29, FireTheme.borderSubtle());

        // Left: 15x15 Interactive Pixel Grid
        renderPixelGrid(context, mouseX, mouseY, lang);

        // Right: Preview + Tools + Style Controls
        int rightX = gridX + gridPixelW + 14;
        int rightW = Math.max(110, (modalX + modalW - 12) - rightX);
        int curY = modalY + 36;

        // 1. Real-size Live Preview Card
        int previewH = Math.min(62, Math.max(46, this.modalH / 5));
        FireTheme.drawPanel(context, rightX, curY, rightW, previewH, FireTheme.bgCard(), FireTheme.border());
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.crosshair_editor.preview"), rightX + 7, curY + 5, FireTheme.textSecondary());

        int pBoxW = Math.min(90, Math.max(52, rightW / 2));
        int pBoxH = previewH - 12;
        int pBoxX = rightX + rightW - pBoxW - 6;
        int pBoxY = curY + 6;
        context.fill(pBoxX, pBoxY, pBoxX + pBoxW / 2, pBoxY + pBoxH, 0xFF475569);
        context.fill(pBoxX + pBoxW / 2, pBoxY, pBoxX + pBoxW, pBoxY + pBoxH, 0xFF140B0B);
        context.drawBorder(pBoxX, pBoxY, pBoxW, pBoxH, FireTheme.border());
        crosshair.renderAt(context, pBoxX + pBoxW / 2, pBoxY + pBoxH / 2, crosshair.getNormalColorArgb());

        // Enabled quick toggle on left side of preview card
        int modToggleW = Math.max(46, pBoxX - (rightX + 7) - 6);
        int modToggleY = curY + previewH - 22;
        boolean modOn = crosshair.isEnabled();
        boolean modHov = isInside(mouseX, mouseY, rightX + 7, modToggleY, modToggleW, 16);
        FireTheme.drawInfernalButton(context, rightX + 7, modToggleY, modToggleW, 16, modHov ? 1.0f : 0.0f, modOn, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr(modOn ? "fireclient.ui.on" : "fireclient.ui.off"), modToggleW - 4),
                rightX + 7 + modToggleW / 2,
                modToggleY + 4,
                modOn ? FireTheme.textOnAccent() : FireTheme.textPrimary()
        );
        addZone(rightX + 7, modToggleY, modToggleW, 16, crosshair::toggle);
        curY += previewH + 6;

        // 2. Symmetry + Clear + Reset row
        int toolH = 18;
        boolean symOn = crosshair.getSymmetrySetting().isEnabled();
        String symLabel = lang.tr("fireclient.crosshair_editor.symmetry") + ": " + lang.tr(symOn ? "fireclient.ui.on" : "fireclient.ui.off");
        boolean symHov = isInside(mouseX, mouseY, rightX, curY, rightW, toolH);
        FireTheme.drawInfernalButton(context, rightX, curY, rightW, toolH, symHov ? 1.0f : 0.0f, symOn, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(symLabel, rightW - 8),
                rightX + rightW / 2,
                curY + 5,
                symOn ? FireTheme.textOnAccent() : FireTheme.textPrimary()
        );
        addZone(rightX, curY, rightW, toolH, crosshair.getSymmetrySetting()::toggle);
        curY += toolH + 5;

        int halfW = (rightW - 5) / 2;
        boolean clearHov = isInside(mouseX, mouseY, rightX, curY, halfW, toolH);
        FireTheme.drawInfernalButton(context, rightX, curY, halfW, toolH, clearHov ? 1.0f : 0.0f, false, true, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.crosshair_editor.clear"), halfW - 6),
                rightX + halfW / 2,
                curY + 5,
                FireTheme.textPrimary()
        );
        addZone(rightX, curY, halfW, toolH, crosshair::clearCustomGrid);

        int resetX = rightX + halfW + 5;
        int resetW = rightW - halfW - 5;
        boolean resetHov = isInside(mouseX, mouseY, resetX, curY, resetW, toolH);
        FireTheme.drawInfernalButton(context, resetX, curY, resetW, toolH, resetHov ? 1.0f : 0.0f, false, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.crosshair_editor.reset"), resetW - 6),
                resetX + resetW / 2,
                curY + 5,
                FireTheme.textPrimary()
        );
        addZone(resetX, curY, resetW, toolH, crosshair::resetCustomGrid);
        curY += toolH + 6;

        // 3. Color Preset Swatches
        ColorSetting colorSetting = crosshair.getColorSetting();
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.crosshair_editor.color"), rightX, curY, FireTheme.textSecondary());
        curY += 11;
        int swGap = 4;
        int swSize = Math.max(12, Math.min(18, (rightW - swGap * (COLOR_PRESETS.length - 1)) / COLOR_PRESETS.length));
        int currentRgb = (colorSetting.getRed() << 16) | (colorSetting.getGreen() << 8) | colorSetting.getBlue();
        for (int i = 0; i < COLOR_PRESETS.length; i++) {
            int rgb = COLOR_PRESETS[i];
            int sx = rightX + i * (swSize + swGap);
            if (sx + swSize > rightX + rightW + 1) {
                break;
            }
            boolean selected = rgb == currentRgb;
            context.fill(sx, curY, sx + swSize, curY + swSize, 0xFF000000 | rgb);
            context.drawBorder(sx, curY, swSize, swSize, selected ? FireTheme.accentBright() : FireTheme.border());
            if (selected) {
                context.drawBorder(sx - 1, curY - 1, swSize + 2, swSize + 2, FireTheme.textPrimary());
            }
            final int chosenRgb = rgb;
            addZone(sx, curY, swSize, swSize, () -> colorSetting.setRgba(
                    (chosenRgb >>> 16) & 0xFF,
                    (chosenRgb >>> 8) & 0xFF,
                    chosenRgb & 0xFF,
                    colorSetting.getAlpha()
            ));
        }
        curY += swSize + 7;

        // 4. Outline Toggle
        boolean outOn = crosshair.getOutlineSetting().isEnabled();
        String outLabel = lang.tr("fireclient.setting.crosshair.outline") + ": " + lang.tr(outOn ? "fireclient.ui.on" : "fireclient.ui.off");
        boolean outHov = isInside(mouseX, mouseY, rightX, curY, rightW, toolH);
        FireTheme.drawInfernalButton(context, rightX, curY, rightW, toolH, outHov ? 1.0f : 0.0f, outOn, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(outLabel, rightW - 8),
                rightX + rightW / 2,
                curY + 5,
                outOn ? FireTheme.textOnAccent() : FireTheme.textPrimary()
        );
        addZone(rightX, curY, rightW, toolH, crosshair.getOutlineSetting()::toggle);
        curY += toolH + 6;

        // 5. Opacity Slider (10% - 100%)
        int opacityPct = Math.round((colorSetting.getAlpha() / 255.0f) * 100.0f);
        String opText = lang.tr("fireclient.crosshair_editor.opacity") + ": " + opacityPct + "%";
        double opNorm = (colorSetting.getAlpha() - 25.0) / 230.0;
        boolean opHov = isInside(mouseX, mouseY, rightX, curY, rightW, 16);
        FireTheme.drawInfernalSlider(context, rightX, curY, rightW, 16, opNorm, opHov || draggingOpacity, false);
        context.drawCenteredTextWithShadow(this.textRenderer, opText, rightX + rightW / 2, curY + 4, FireTheme.textPrimary());
        addClickZone(rightX, curY, rightW, 16, (cx, cy) -> {
            draggingOpacity = true;
            draggingScale = false;
            activeSliderX = rightX;
            activeSliderW = rightW;
            applyOpacityFromX(cx);
        });
        curY += 20;

        // 6. Scale Slider (1x - 4x)
        int scaleVal = crosshair.getCustomScaleSetting().getIntValue();
        String scaleText = lang.tr("fireclient.crosshair_editor.scale") + ": " + scaleVal + "x";
        double scaleNorm = crosshair.getCustomScaleSetting().getNormalized();
        boolean scHov = isInside(mouseX, mouseY, rightX, curY, rightW, 16);
        FireTheme.drawInfernalSlider(context, rightX, curY, rightW, 16, scaleNorm, scHov || draggingScale, false);
        context.drawCenteredTextWithShadow(this.textRenderer, scaleText, rightX + rightW / 2, curY + 4, FireTheme.textPrimary());
        addClickZone(rightX, curY, rightW, 16, (cx, cy) -> {
            draggingScale = true;
            draggingOpacity = false;
            activeSliderX = rightX;
            activeSliderW = rightW;
            applyScaleFromX(cx);
        });

        // Bottom touch/mouse help hint
        String hint = this.textRenderer.trimToWidth(lang.tr("fireclient.crosshair_editor.hint"), modalW - 24);
        context.drawCenteredTextWithShadow(this.textRenderer, hint, modalX + modalW / 2, modalY + modalH - 14, FireTheme.textMuted());

        super.render(context, mouseX, mouseY, delta);
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    private void renderPixelGrid(DrawContext context, int mouseX, int mouseY, LanguageManager lang) {
        // Frame around 15x15 canvas
        FireTheme.drawPanel(context, gridX - 3, gridY - 3, gridPixelW + 6, gridPixelW + 6, FireTheme.bgInput(), FireTheme.borderHover());

        int hoverGx = -1;
        int hoverGy = -1;
        if (isInside(mouseX, mouseY, gridX, gridY, gridPixelW, gridPixelW)) {
            hoverGx = Math.min(CrosshairModule.GRID_SIZE - 1, Math.max(0, (mouseX - gridX) / cellSize));
            hoverGy = Math.min(CrosshairModule.GRID_SIZE - 1, Math.max(0, (mouseY - gridY) / cellSize));
        }

        int pixelColor = crosshair.getNormalColorArgb();
        int opaquePixelColor = 0xFF000000 | (pixelColor & 0x00FFFFFF);
        boolean sym = crosshair.getSymmetrySetting().isEnabled();
        int mx = hoverGx >= 0 ? (CrosshairModule.GRID_SIZE - 1) - hoverGx : -1;
        int my = hoverGy >= 0 ? (CrosshairModule.GRID_SIZE - 1) - hoverGy : -1;

        for (int gy = 0; gy < CrosshairModule.GRID_SIZE; gy++) {
            int cy = gridY + gy * cellSize;
            for (int gx = 0; gx < CrosshairModule.GRID_SIZE; gx++) {
                int cx = gridX + gx * cellSize;
                boolean isCenter = (gx == CrosshairModule.GRID_CENTER && gy == CrosshairModule.GRID_CENTER);
                boolean isAxis = (gx == CrosshairModule.GRID_CENTER || gy == CrosshairModule.GRID_CENTER);
                boolean darkTile = ((gx + gy) & 1) == 0;

                int bg;
                if (isCenter) {
                    bg = FireTheme.accentSoftBg();
                } else if (isAxis) {
                    bg = darkTile ? FireTheme.bgCardHover() : FireTheme.bgControl();
                } else {
                    bg = darkTile ? FireTheme.bgCard() : FireTheme.bgInput();
                }
                context.fill(cx, cy, cx + cellSize, cy + cellSize, bg);

                if (crosshair.getCustomPixel(gx, gy)) {
                    if (crosshair.getOutlineSetting().isEnabled() && cellSize >= 8) {
                        context.fill(cx, cy, cx + cellSize, cy + cellSize, 0xFF080404);
                        context.fill(cx + 1, cy + 1, cx + cellSize - 1, cy + cellSize - 1, opaquePixelColor);
                    } else {
                        context.fill(cx, cy, cx + cellSize, cy + cellSize, opaquePixelColor);
                    }
                }

                // Subtle grid cell border
                int cellLine = FireTheme.withAlpha(FireTheme.border(), 0x44);
                context.fill(cx, cy, cx + cellSize, cy + 1, cellLine);
                context.fill(cx, cy, cx + 1, cy + cellSize, cellLine);

                // Center (7,7) alignment marker
                if (isCenter) {
                    context.drawBorder(cx, cy, cellSize, cellSize, FireTheme.accentBright());
                }

                // Hover + 4-way Symmetry mirror preview outline
                boolean isHoveredCell = (gx == hoverGx && gy == hoverGy);
                boolean isSymMirror = sym && hoverGx >= 0 && (
                        (gx == mx && gy == hoverGy) ||
                        (gx == hoverGx && gy == my) ||
                        (gx == mx && gy == my)
                );
                if (isHoveredCell) {
                    context.drawBorder(cx, cy, cellSize, cellSize, FireTheme.textPrimary());
                } else if (isSymMirror) {
                    context.drawBorder(cx, cy, cellSize, cellSize, FireTheme.withAlpha(FireTheme.accentBright(), 0xBB));
                }
            }
        }

        // Grid caption above canvas
        String coordInfo = hoverGx >= 0
                ? lang.tr("fireclient.crosshair_editor.grid_coord", hoverGx, hoverGy)
                : lang.tr("fireclient.crosshair_editor.grid_label");
        context.drawTextWithShadow(this.textRenderer, coordInfo, gridX, gridY - 13, FireTheme.textSecondary());
    }

    private void applyOpacityFromX(double mouseX) {
        double norm = Math.max(0.0, Math.min(1.0, (mouseX - activeSliderX) / (double) Math.max(1, activeSliderW)));
        int alpha = (int) Math.round(25.0 + norm * 230.0);
        crosshair.getColorSetting().setAlpha(alpha);
    }

    private void applyScaleFromX(double mouseX) {
        double norm = Math.max(0.0, Math.min(1.0, (mouseX - activeSliderX) / (double) Math.max(1, activeSliderW)));
        crosshair.getCustomScaleSetting().setFromNormalized(norm);
    }

    private boolean paintGridAt(double mouseX, double mouseY, boolean value, boolean forceSameCell) {
        if (!isInside(mouseX, mouseY, gridX, gridY, gridPixelW, gridPixelW)) {
            return false;
        }
        int gx = Math.min(CrosshairModule.GRID_SIZE - 1, Math.max(0, (int) ((mouseX - gridX) / cellSize)));
        int gy = Math.min(CrosshairModule.GRID_SIZE - 1, Math.max(0, (int) ((mouseY - gridY) / cellSize)));
        if (!forceSameCell && gx == lastPaintedCellX && gy == lastPaintedCellY) {
            return true;
        }
        lastPaintedCellX = gx;
        lastPaintedCellY = gy;
        crosshair.paintCustomPixel(gx, gy, value);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isInside(mouseX, mouseY, gridX, gridY, gridPixelW, gridPixelW)) {
            int gx = Math.min(CrosshairModule.GRID_SIZE - 1, Math.max(0, (int) ((mouseX - gridX) / cellSize)));
            int gy = Math.min(CrosshairModule.GRID_SIZE - 1, Math.max(0, (int) ((mouseY - gridY) / cellSize)));
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                paintingLeft = true;
                paintingRight = false;
                leftPaintValue = !crosshair.getCustomPixel(gx, gy);
                lastPaintedCellX = gx;
                lastPaintedCellY = gy;
                crosshair.paintCustomPixel(gx, gy, leftPaintValue);
                return true;
            }
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                paintingRight = true;
                paintingLeft = false;
                lastPaintedCellX = gx;
                lastPaintedCellY = gy;
                crosshair.paintCustomPixel(gx, gy, false);
                return true;
            }
        }

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (int i = clickZones.size() - 1; i >= 0; i--) {
                ClickZone zone = clickZones.get(i);
                if (isInside(mouseX, mouseY, zone.x, zone.y, zone.w, zone.h)) {
                    zone.action.accept(mouseX, mouseY);
                    playClick();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (draggingOpacity) {
                applyOpacityFromX(mouseX);
                return true;
            }
            if (draggingScale) {
                applyScaleFromX(mouseX);
                return true;
            }
            if (paintingLeft) {
                paintGridAt(mouseX, mouseY, leftPaintValue, false);
                return true;
            }
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && paintingRight) {
            paintGridAt(mouseX, mouseY, false, false);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        paintingLeft = false;
        paintingRight = false;
        draggingOpacity = false;
        draggingScale = false;
        lastPaintedCellX = -1;
        lastPaintedCellY = -1;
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

    private void addZone(int x, int y, int w, int h, Runnable action) {
        clickZones.add(new ClickZone(x, y, w, h, (mx, my) -> action.run()));
    }

    private void addClickZone(int x, int y, int w, int h, BiConsumer<Double, Double> action) {
        clickZones.add(new ClickZone(x, y, w, h, action));
    }

    private void playClick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private record ClickZone(int x, int y, int w, int h, BiConsumer<Double, Double> action) {
    }
}
