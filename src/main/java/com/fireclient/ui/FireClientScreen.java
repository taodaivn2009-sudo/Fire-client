package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Lunar Client-inspired floating dark-glass modal menu for FireClient.
 * Supports Module Cards Grid, Client Settings, dedicated Module Settings View
 * with RGBA sliders & Live Crosshair Preview, instant EN/VI/Auto switching,
 * and keyboard + Mouse 4/5 keybind listening.
 */
public final class FireClientScreen extends Screen {

    private final @Nullable Screen parent;

    private @Nullable Module activeSettingsModule = null;
    private @Nullable Module listeningModule = null;
    private boolean listeningMenuKeybind = false;

    private boolean previewTargetColor = false;

    private double scrollOffset = 0.0;
    private int contentTotalHeight = 0;

    private @Nullable NumberSetting draggingNumberSetting = null;
    private @Nullable ColorSetting draggingColorSetting = null;
    private int draggingColorChannel = -1; // 0=R, 1=G, 2=B, 3=A
    private int draggingSliderX = 0;
    private int draggingSliderW = 1;

    private int modalX;
    private int modalY;
    private int modalW;
    private int modalH;
    private static final int HEADER_H = 38;
    private static final int CONTENT_PAD = 14;

    private final List<ClickZone> clickZones = new ArrayList<>();

    public FireClientScreen(@Nullable Screen parent) {
        super(Text.literal("FireClient"));
        this.parent = parent;
    }

    private void computeModalBounds() {
        this.modalW = Math.max(320, Math.min(640, this.width - 36));
        this.modalH = Math.max(240, Math.min(410, this.height - 36));
        this.modalX = (this.width - this.modalW) / 2;
        this.modalY = (this.height - this.modalH) / 2;
    }

    @Override
    protected void init() {
        super.init();
        computeModalBounds();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.client != null && this.client.world == null) {
            context.fillGradient(0, 0, this.width, this.height, 0xFF0A0A0E, 0xFF140C0B);
        } else {
            context.fill(0, 0, this.width, this.height, FireTheme.BG_BACKDROP);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        computeModalBounds();
        this.renderBackground(context, mouseX, mouseY, delta);
        clickZones.clear();

        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc.getLanguageManager();

        // Main dark-glass modal shell
        FireTheme.drawPanel(context, modalX, modalY, modalW, modalH, FireTheme.BG_PANEL, FireTheme.BORDER);
        FireTheme.drawFireAccentBar(context, modalX + 1, modalY + 1, modalW - 2, 2);

        // Header bar
        int headerY = modalY + 3;
        context.fill(modalX + 1, headerY, modalX + modalW - 1, modalY + HEADER_H, FireTheme.BG_HEADER);
        context.fill(modalX + 1, modalY + HEADER_H, modalX + modalW - 1, modalY + HEADER_H + 1, FireTheme.BORDER);

        // Left header: Brand logo + 1.21.4 tag
        String brand = lang.tr("fireclient.brand");
        int brandY = modalY + (HEADER_H - this.textRenderer.fontHeight) / 2 + 1;
        context.fill(modalX + 14, modalY + 13, modalX + 17, modalY + HEADER_H - 11, FireTheme.FIRE_START);
        context.drawTextWithShadow(this.textRenderer, brand, modalX + 23, brandY, FireTheme.TEXT_PRIMARY);
        int brandEnd = modalX + 23 + this.textRenderer.getWidth(brand) + 8;
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.version_badge"), brandEnd, brandY, FireTheme.FIRE_START);

        // Right header: Close (X) and Language Switcher (EN / VI / Auto)
        int closeSize = 20;
        int closeX = modalX + modalW - closeSize - 10;
        int closeY = modalY + (HEADER_H - closeSize) / 2 + 1;
        boolean closeHover = isInside(mouseX, mouseY, closeX, closeY, closeSize, closeSize);
        FireTheme.drawPanel(
                context,
                closeX,
                closeY,
                closeSize,
                closeSize,
                closeHover ? 0xEE3A1712 : FireTheme.BG_CONTROL,
                closeHover ? FireTheme.FIRE_START : FireTheme.BORDER
        );
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                lang.tr("fireclient.ui.close"),
                closeX + closeSize / 2,
                closeY + (closeSize - this.textRenderer.fontHeight) / 2 + 1,
                FireTheme.TEXT_PRIMARY
        );
        addZone(closeX, closeY, closeSize, closeSize, false, this::close);

        String langText = lang.tr("fireclient.lang.switcher", lang.getModeLabel());
        int langW = Math.max(76, this.textRenderer.getWidth(langText) + 16);
        int langH = 20;
        int langX = closeX - langW - 8;
        int langY = closeY;
        boolean langHover = isInside(mouseX, mouseY, langX, langY, langW, langH);
        FireTheme.drawPanel(
                context,
                langX,
                langY,
                langW,
                langH,
                langHover ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL,
                langHover ? FireTheme.FIRE_START : FireTheme.BORDER
        );
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                langText,
                langX + langW / 2,
                langY + (langH - this.textRenderer.fontHeight) / 2 + 1,
                FireTheme.TEXT_PRIMARY
        );
        addZone(langX, langY, langW, langH, false, () -> {
            fc.getLanguageManager().cycleMode();
            fc.saveConfig();
        });

        // Scrollable body area
        int bodyX = modalX + 1;
        int bodyY = modalY + HEADER_H + 1;
        int bodyW = modalW - 2;
        int bodyH = modalH - HEADER_H - 2;

        context.enableScissor(bodyX, bodyY, bodyX + bodyW, bodyY + bodyH);
        if (activeSettingsModule == null) {
            renderMainView(context, mouseX, mouseY, bodyX, bodyY, bodyW, bodyH, fc, lang);
        } else {
            renderModuleSettingsView(context, mouseX, mouseY, bodyX, bodyY, bodyW, bodyH, activeSettingsModule, lang);
        }
        context.disableScissor();

        // Scrollbar indicator if content overflows
        int maxScroll = Math.max(0, contentTotalHeight - bodyH);
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }
        if (maxScroll > 0) {
            int trackH = bodyH - 12;
            int thumbH = Math.max(24, Math.round((float) bodyH / contentTotalHeight * trackH));
            int thumbY = bodyY + 6 + Math.round((float) (scrollOffset / maxScroll) * (trackH - thumbH));
            int barX = modalX + modalW - 6;
            context.fill(barX, bodyY + 6, barX + 3, bodyY + 6 + trackH, 0x552A2A32);
            context.fill(barX, thumbY, barX + 3, thumbY + thumbH, FireTheme.FIRE_START);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderMainView(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bodyX,
            int bodyY,
            int bodyW,
            int bodyH,
            FireClient fc,
            LanguageManager lang
    ) {
        int innerX = bodyX + CONTENT_PAD;
        int innerW = bodyW - CONTENT_PAD * 2 - 4;
        int curY = bodyY + CONTENT_PAD - (int) Math.round(scrollOffset);

        // Section heading: PvP Modules
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.modules_heading"), innerX, curY, FireTheme.TEXT_SECONDARY);
        curY += 16;

        List<Module> modules = fc.getModuleManager().getModules();
        int cols = innerW >= 540 ? 3 : 2;
        int colGap = 10;
        int cardW = (innerW - colGap * (cols - 1)) / cols;
        int cardH = 114;

        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = innerX + col * (cardW + colGap);
            int cy = curY + row * (cardH + colGap);

            renderModuleCard(context, mouseX, mouseY, cx, cy, cardW, cardH, module, lang);
        }

        int rows = (modules.size() + cols - 1) / cols;
        curY += rows * (cardH + colGap) + 8;

        // Client Settings Section
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.client_settings"), innerX, curY, FireTheme.TEXT_SECONDARY);
        curY += 16;

        int clientCardH = 74;
        FireTheme.drawPanel(context, innerX, curY, innerW, clientCardH, FireTheme.BG_CARD, FireTheme.BORDER);

        // Row 1: Custom Title Screen toggle
        int row1Y = curY + 12;
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.custom_title_screen"), innerX + 12, row1Y + 2, FireTheme.TEXT_PRIMARY);
        int toggleW = 46;
        int toggleH = 18;
        int toggleX = innerX + innerW - toggleW - 12;
        drawTogglePill(context, mouseX, mouseY, toggleX, row1Y - 2, toggleW, toggleH, fc.isCustomTitleScreenEnabled(), lang);
        addZone(toggleX, row1Y - 2, toggleW, toggleH, true, () -> fc.setCustomTitleScreenEnabled(!fc.isCustomTitleScreenEnabled()));

        // Subtle divider
        context.fill(innerX + 12, curY + 37, innerX + innerW - 12, curY + 38, FireTheme.BORDER_SUBTLE);

        // Row 2: Menu Keybind
        int row2Y = curY + 46;
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.menu_keybind"), innerX + 12, row2Y + 3, FireTheme.TEXT_PRIMARY);
        String menuKeyLabel = listeningMenuKeybind
                ? lang.tr("fireclient.ui.listening")
                : lang.tr("fireclient.ui.key_format", fc.getMenuKeybind().getDisplayName(lang));
        int keyBtnW = Math.max(88, this.textRenderer.getWidth(menuKeyLabel) + 16);
        int keyBtnH = 18;
        int keyBtnX = innerX + innerW - keyBtnW - 12;
        drawActionPill(context, mouseX, mouseY, keyBtnX, row2Y - 1, keyBtnW, keyBtnH, menuKeyLabel, listeningMenuKeybind);
        addZone(keyBtnX, row2Y - 1, keyBtnW, keyBtnH, true, () -> {
            listeningModule = null;
            listeningMenuKeybind = true;
        });

        curY += clientCardH + CONTENT_PAD;
        contentTotalHeight = curY - (bodyY - (int) Math.round(scrollOffset));
    }

    private void renderModuleCard(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            Module module,
            LanguageManager lang
    ) {
        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);
        boolean enabled = module.isEnabled();
        int border = enabled
                ? FireTheme.lerpColor(FireTheme.FIRE_START, FireTheme.BORDER, hovered ? 0.1f : 0.35f)
                : (hovered ? 0xFF3A3A46 : FireTheme.BORDER);
        FireTheme.drawPanel(context, x, y, w, h, hovered ? FireTheme.BG_CARD_HOVER : FireTheme.BG_CARD, border);

        if (enabled) {
            FireTheme.drawFireAccentBar(context, x + 1, y + 1, w - 2, 2);
        }

        // Top row: Module Name + ON/OFF pill
        int toggleW = 40;
        int toggleH = 16;
        int toggleX = x + w - toggleW - 10;
        int toggleY = y + 10;

        String name = lang.tr(module.getNameKey());
        int maxNameW = Math.max(40, toggleX - (x + 10) - 6);
        String trimmedName = this.textRenderer.trimToWidth(name, maxNameW);
        context.drawTextWithShadow(this.textRenderer, trimmedName, x + 10, y + 13, FireTheme.TEXT_PRIMARY);

        drawTogglePill(context, mouseX, mouseY, toggleX, toggleY, toggleW, toggleH, enabled, lang);
        addZone(toggleX, toggleY, toggleW, toggleH, true, module::toggle);

        // Description (up to 3 wrapped lines)
        List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(lang.tr(module.getDescriptionKey())), w - 20);
        int descY = y + 32;
        int maxLines = Math.min(3, lines.size());
        for (int i = 0; i < maxLines; i++) {
            context.drawTextWithShadow(this.textRenderer, lines.get(i), x + 10, descY + i * 11, FireTheme.TEXT_SECONDARY);
        }

        // Bottom controls: [Key: ...] and Settings button
        int btnH = 18;
        int btnY = y + h - btnH - 10;
        int btnGap = 6;

        String settingsLabel = lang.tr("fireclient.ui.settings");
        int settingsW = Math.max(54, this.textRenderer.getWidth(settingsLabel) + 14);
        int keyW = Math.max(58, w - 20 - settingsW - btnGap);

        boolean isListening = listeningModule == module;
        String keyLabel = isListening
                ? lang.tr("fireclient.ui.listening")
                : lang.tr("fireclient.ui.key_format", module.getKeybind().getDisplayName(lang));
        String fittedKeyLabel = this.textRenderer.trimToWidth(keyLabel, keyW - 8);

        drawActionPill(context, mouseX, mouseY, x + 10, btnY, keyW, btnH, fittedKeyLabel, isListening);
        addZone(x + 10, btnY, keyW, btnH, true, () -> {
            listeningMenuKeybind = false;
            listeningModule = module;
        });

        int settingsX = x + 10 + keyW + btnGap;
        drawActionPill(context, mouseX, mouseY, settingsX, btnY, settingsW, btnH, settingsLabel, false);
        addZone(settingsX, btnY, settingsW, btnH, true, () -> {
            activeSettingsModule = module;
            listeningModule = null;
            listeningMenuKeybind = false;
            scrollOffset = 0.0;
        });
    }

    private void renderModuleSettingsView(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bodyX,
            int bodyY,
            int bodyW,
            int bodyH,
            Module module,
            LanguageManager lang
    ) {
        int innerX = bodyX + CONTENT_PAD;
        int innerW = bodyW - CONTENT_PAD * 2 - 4;
        int curY = bodyY + CONTENT_PAD - (int) Math.round(scrollOffset);

        // Top action bar: < Back to Modules | Reset | Keybind | ON/OFF
        String backLabel = lang.tr("fireclient.ui.back");
        int backW = Math.max(96, this.textRenderer.getWidth(backLabel) + 16);
        int topH = 20;
        drawActionPill(context, mouseX, mouseY, innerX, curY, backW, topH, backLabel, false);
        addZone(innerX, curY, backW, topH, true, () -> {
            activeSettingsModule = null;
            listeningModule = null;
            scrollOffset = 0.0;
        });

        int toggleW = 46;
        int toggleX = innerX + innerW - toggleW;
        drawTogglePill(context, mouseX, mouseY, toggleX, curY + 1, toggleW, 18, module.isEnabled(), lang);
        addZone(toggleX, curY + 1, toggleW, 18, true, module::toggle);

        boolean isListening = listeningModule == module;
        String keyLabel = isListening
                ? lang.tr("fireclient.ui.listening")
                : lang.tr("fireclient.ui.key_format", module.getKeybind().getDisplayName(lang));
        int keyW = Math.max(76, this.textRenderer.getWidth(keyLabel) + 14);
        int keyX = toggleX - keyW - 6;
        drawActionPill(context, mouseX, mouseY, keyX, curY + 1, keyW, 18, keyLabel, isListening);
        addZone(keyX, curY + 1, keyW, 18, true, () -> {
            listeningMenuKeybind = false;
            listeningModule = module;
        });

        String resetLabel = lang.tr("fireclient.ui.reset_defaults");
        int resetW = Math.max(68, this.textRenderer.getWidth(resetLabel) + 14);
        int resetX = keyX - resetW - 6;
        if (resetX > innerX + backW + 8) {
            drawActionPill(context, mouseX, mouseY, resetX, curY + 1, resetW, 18, resetLabel, false);
            addZone(resetX, curY + 1, resetW, 18, true, module::resetSettings);
        }

        curY += 28;

        // Module header title + description
        context.drawTextWithShadow(this.textRenderer, lang.tr(module.getNameKey()), innerX, curY, FireTheme.TEXT_PRIMARY);
        curY += 13;
        context.drawTextWithShadow(this.textRenderer, lang.tr(module.getDescriptionKey()), innerX, curY, FireTheme.TEXT_SECONDARY);
        curY += 16;

        // Live Crosshair Preview box inside Crosshair settings view
        if (module instanceof CrosshairModule crosshair) {
            int previewH = 92;
            FireTheme.drawPanel(context, innerX, curY, innerW, previewH, FireTheme.BG_CARD, FireTheme.BORDER);
            context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.preview"), innerX + 12, curY + 10, FireTheme.TEXT_PRIMARY);

            String targetToggleLabel = lang.tr("fireclient.ui.preview_target");
            int ptW = Math.max(110, this.textRenderer.getWidth(targetToggleLabel) + 16);
            int ptX = innerX + 12;
            int ptY = curY + 28;
            drawActionPill(context, mouseX, mouseY, ptX, ptY, ptW, 18, targetToggleLabel, previewTargetColor);
            addZone(ptX, ptY, ptW, 18, true, () -> previewTargetColor = !previewTargetColor);

            // Preview viewport box on the right side
            int boxW = 148;
            int boxH = 72;
            int boxX = innerX + innerW - boxW - 10;
            int boxY = curY + 10;
            // Split sky/dark-stone backdrop so both light and dark crosshairs are clearly visible
            context.fill(boxX, boxY, boxX + boxW / 2, boxY + boxH, 0xFF28303D);
            context.fill(boxX + boxW / 2, boxY, boxX + boxW, boxY + boxH, 0xFF13151B);
            context.drawBorder(boxX, boxY, boxW, boxH, FireTheme.BORDER);

            int argb = previewTargetColor ? crosshair.getTargetColorArgb() : crosshair.getNormalColorArgb();
            crosshair.renderAt(context, boxX + boxW / 2, boxY + boxH / 2, argb);

            curY += previewH + 10;
        }

        // Render every setting in the module
        for (Setting<?> setting : module.getSettings()) {
            if (!setting.isVisible()) {
                continue;
            }
            if (setting instanceof BooleanSetting boolSetting) {
                curY = renderBooleanSetting(context, mouseX, mouseY, innerX, curY, innerW, boolSetting, lang);
            } else if (setting instanceof ModeSetting modeSetting) {
                curY = renderModeSetting(context, mouseX, mouseY, innerX, curY, innerW, modeSetting, lang);
            } else if (setting instanceof NumberSetting numSetting) {
                curY = renderNumberSetting(context, mouseX, mouseY, innerX, curY, innerW, numSetting, lang);
            } else if (setting instanceof ColorSetting colorSetting) {
                curY = renderColorSetting(context, mouseX, mouseY, innerX, curY, innerW, colorSetting, lang);
            }
            curY += 8;
        }

        curY += CONTENT_PAD;
        contentTotalHeight = curY - (bodyY - (int) Math.round(scrollOffset));
    }

    private int renderBooleanSetting(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            BooleanSetting setting,
            LanguageManager lang
    ) {
        int rowH = 30;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.BG_CARD, FireTheme.BORDER);
        context.drawTextWithShadow(this.textRenderer, lang.tr(setting.getNameKey()), x + 12, y + 11, FireTheme.TEXT_PRIMARY);

        int toggleW = 46;
        int toggleH = 18;
        int toggleX = x + w - toggleW - 10;
        int toggleY = y + 6;
        drawTogglePill(context, mouseX, mouseY, toggleX, toggleY, toggleW, toggleH, setting.isEnabled(), lang);
        addZone(toggleX, toggleY, toggleW, toggleH, true, setting::toggle);

        return y + rowH;
    }

    private int renderModeSetting(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            ModeSetting setting,
            LanguageManager lang
    ) {
        int rowH = 30;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.BG_CARD, FireTheme.BORDER);
        context.drawTextWithShadow(this.textRenderer, lang.tr(setting.getNameKey()), x + 12, y + 11, FireTheme.TEXT_PRIMARY);

        String modeLabel = lang.tr(setting.getCurrentModeTranslationKey());
        int btnW = Math.max(96, this.textRenderer.getWidth(modeLabel) + 20);
        int btnH = 18;
        int btnX = x + w - btnW - 10;
        int btnY = y + 6;
        drawActionPill(context, mouseX, mouseY, btnX, btnY, btnW, btnH, modeLabel, false);
        addZone(btnX, btnY, btnW, btnH, true, setting::cycle);

        return y + rowH;
    }

    private int renderNumberSetting(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            NumberSetting setting,
            LanguageManager lang
    ) {
        int rowH = 38;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.BG_CARD, FireTheme.BORDER);

        String label = lang.tr(setting.getNameKey());
        String valueStr = setting.getFormattedValue();
        context.drawTextWithShadow(this.textRenderer, label, x + 12, y + 7, FireTheme.TEXT_PRIMARY);
        int valW = this.textRenderer.getWidth(valueStr);
        context.drawTextWithShadow(this.textRenderer, valueStr, x + w - valW - 12, y + 7, FireTheme.FIRE_START);

        int sliderX = x + 12;
        int sliderY = y + 23;
        int sliderW = w - 24;
        int sliderH = 6;

        drawSliderTrack(context, sliderX, sliderY, sliderW, sliderH, setting.getNormalized(), FireTheme.FIRE_START);
        addZone(sliderX - 4, sliderY - 5, sliderW + 8, sliderH + 10, true, () -> {
            draggingNumberSetting = setting;
            draggingColorSetting = null;
            draggingSliderX = sliderX;
            draggingSliderW = sliderW;
            setting.setFromNormalized((mouseX - sliderX) / (double) sliderW);
        });

        return y + rowH;
    }

    private int renderColorSetting(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            ColorSetting setting,
            LanguageManager lang
    ) {
        int rowH = 98;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.BG_CARD, FireTheme.BORDER);

        // Header: label + color swatch + hex + alpha
        context.drawTextWithShadow(this.textRenderer, lang.tr(setting.getNameKey()), x + 12, y + 9, FireTheme.TEXT_PRIMARY);

        int swatchW = 28;
        int swatchH = 12;
        int swatchX = x + w - swatchW - 12;
        int swatchY = y + 7;
        context.fill(swatchX, swatchY, swatchX + swatchW, swatchY + swatchH, 0xFF202028);
        context.fill(swatchX, swatchY, swatchX + swatchW, swatchY + swatchH, setting.getArgb());
        context.drawBorder(swatchX, swatchY, swatchW, swatchH, FireTheme.BORDER);

        String hexText = setting.getHexString() + " (" + setting.getAlpha() + ")";
        int hexW = this.textRenderer.getWidth(hexText);
        context.drawTextWithShadow(this.textRenderer, hexText, swatchX - hexW - 8, y + 9, FireTheme.TEXT_SECONDARY);

        String[] channelLabels = {
                lang.tr("fireclient.ui.color_r"),
                lang.tr("fireclient.ui.color_g"),
                lang.tr("fireclient.ui.color_b"),
                lang.tr("fireclient.ui.color_a")
        };
        int[] channelValues = {setting.getRed(), setting.getGreen(), setting.getBlue(), setting.getAlpha()};
        int[] channelColors = {0xFFE84545, 0xFF3ECF6E, 0xFF4C8DFF, 0xFFE6E6EE};

        int sliderX = x + 40;
        int sliderW = w - 82;
        for (int ch = 0; ch < 4; ch++) {
            int sy = y + 27 + ch * 17;
            context.drawTextWithShadow(this.textRenderer, channelLabels[ch], x + 12, sy, FireTheme.TEXT_SECONDARY);
            drawSliderTrack(context, sliderX, sy + 2, sliderW, 5, channelValues[ch] / 255.0, channelColors[ch]);

            String numText = Integer.toString(channelValues[ch]);
            context.drawTextWithShadow(this.textRenderer, numText, sliderX + sliderW + 8, sy, FireTheme.TEXT_PRIMARY);

            final int channelIndex = ch;
            addZone(sliderX - 4, sy - 3, sliderW + 8, 12, true, () -> {
                draggingNumberSetting = null;
                draggingColorSetting = setting;
                draggingColorChannel = channelIndex;
                draggingSliderX = sliderX;
                draggingSliderW = sliderW;
                applyColorDrag(mouseX);
            });
        }

        return y + rowH;
    }

    private void drawSliderTrack(DrawContext context, int x, int y, int w, int h, double normalized, int fillColor) {
        double clamped = Math.max(0.0, Math.min(1.0, normalized));
        context.fill(x, y, x + w, y + h, 0xFF0E0E13);
        context.drawBorder(x, y, w, h, FireTheme.BORDER_SUBTLE);

        int filledW = (int) Math.round(w * clamped);
        if (filledW > 0) {
            context.fill(x, y, x + filledW, y + h, fillColor);
        }

        int knobX = x + filledW;
        context.fill(knobX - 2, y - 2, knobX + 3, y + h + 2, FireTheme.TEXT_PRIMARY);
    }

    private void drawTogglePill(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            boolean enabled,
            LanguageManager lang
    ) {
        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);
        int fill = enabled
                ? (hovered ? 0xFFFF661A : FireTheme.FIRE_ACTIVE_BG)
                : (hovered ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL);
        int border = enabled ? FireTheme.FIRE_START : (hovered ? 0xFF40404D : FireTheme.BORDER);
        FireTheme.drawPanel(context, x, y, w, h, fill, border);

        String label = lang.tr(enabled ? "fireclient.ui.on" : "fireclient.ui.off");
        int textColor = enabled ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_SECONDARY;
        context.drawCenteredTextWithShadow(this.textRenderer, label, x + w / 2, y + (h - this.textRenderer.fontHeight) / 2 + 1, textColor);
    }

    private void drawActionPill(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            String text,
            boolean highlighted
    ) {
        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);
        int fill = highlighted
                ? FireTheme.FIRE_SOFT_BG
                : (hovered ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL);
        int border = highlighted
                ? FireTheme.FIRE_START
                : (hovered ? FireTheme.FIRE_START : FireTheme.BORDER);
        FireTheme.drawPanel(context, x, y, w, h, fill, border);

        int textColor = highlighted ? 0xFFFFB28A : FireTheme.TEXT_PRIMARY;
        context.drawCenteredTextWithShadow(this.textRenderer, text, x + w / 2, y + (h - this.textRenderer.fontHeight) / 2 + 1, textColor);
    }

    private void addZone(int x, int y, int w, int h, boolean clippedToBody, Runnable action) {
        clickZones.add(new ClickZone(x, y, w, h, clippedToBody, action));
    }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private boolean isListeningForKeybind() {
        return listeningModule != null || listeningMenuKeybind;
    }

    private void assignListenedKeybind(Keybind keybind) {
        if (listeningModule != null) {
            listeningModule.setKeybind(keybind);
            listeningModule = null;
        } else if (listeningMenuKeybind) {
            FireClient.getInstance().setMenuKeybind(keybind);
            listeningMenuKeybind = false;
        }
        playClickSound();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isListeningForKeybind()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
                assignListenedKeybind(Keybind.none());
            } else {
                assignListenedKeybind(Keybind.ofKey(keyCode));
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (activeSettingsModule != null) {
                activeSettingsModule = null;
                scrollOffset = 0.0;
                playClickSound();
                return true;
            }
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isListeningForKeybind()) {
            // Support binding any mouse button including Mouse 4 (3) and Mouse 5 (4)
            assignListenedKeybind(Keybind.ofMouse(button));
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int bodyX = modalX + 1;
            int bodyY = modalY + HEADER_H + 1;
            int bodyW = modalW - 2;
            int bodyH = modalH - HEADER_H - 2;

            for (int i = clickZones.size() - 1; i >= 0; i--) {
                ClickZone zone = clickZones.get(i);
                if (zone.clippedToBody && !isInside(mouseX, mouseY, bodyX, bodyY, bodyW, bodyH)) {
                    continue;
                }
                if (isInside(mouseX, mouseY, zone.x, zone.y, zone.w, zone.h)) {
                    zone.action.run();
                    playClickSound();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (draggingNumberSetting != null) {
                double norm = (mouseX - draggingSliderX) / (double) draggingSliderW;
                draggingNumberSetting.setFromNormalized(norm);
                return true;
            }
            if (draggingColorSetting != null) {
                applyColorDrag(mouseX);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingNumberSetting = null;
        draggingColorSetting = null;
        draggingColorChannel = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int bodyH = modalH - HEADER_H - 2;
        int maxScroll = Math.max(0, contentTotalHeight - bodyH);
        if (maxScroll > 0 && verticalAmount != 0.0) {
            scrollOffset = Math.max(0.0, Math.min(maxScroll, scrollOffset - verticalAmount * 22.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void applyColorDrag(double mouseX) {
        if (draggingColorSetting == null) {
            return;
        }
        double norm = Math.max(0.0, Math.min(1.0, (mouseX - draggingSliderX) / (double) draggingSliderW));
        int val = (int) Math.round(norm * 255.0);
        switch (draggingColorChannel) {
            case 0 -> draggingColorSetting.setRed(val);
            case 1 -> draggingColorSetting.setGreen(val);
            case 2 -> draggingColorSetting.setBlue(val);
            case 3 -> draggingColorSetting.setAlpha(val);
            default -> {
            }
        }
    }

    private void playClickSound() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    @Override
    public void close() {
        FireClient fc = FireClient.getInstance();
        if (fc != null) {
            fc.saveConfig();
        }
        if (this.client == null) {
            return;
        }
        if (this.parent instanceof FireTitleScreen && fc != null && !fc.isCustomTitleScreenEnabled()) {
            this.client.setScreen(new TitleScreen());
        } else if (this.parent instanceof TitleScreen && fc != null && fc.isCustomTitleScreenEnabled()) {
            this.client.setScreen(new FireTitleScreen());
        } else {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return this.parent != null;
    }

    private record ClickZone(int x, int y, int w, int h, boolean clippedToBody, Runnable action) {
    }
}
