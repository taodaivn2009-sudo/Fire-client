package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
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
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Extensible Feather Client-style Mod Menu & Settings Screen for FireClient (Minecraft 1.21.4).
 * Includes full top utility bar with live clock & player badge, floating crimson tab bar,
 * category filters, live search box, favorites filter, 4-column mod grid with green Enabled pills,
 * dedicated module settings view with live Crosshair preview, and Client Settings tab.
 */
public final class FireClientScreen extends Screen {

    public enum NavTab {
        MODS,
        SETTINGS
    }

    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd hh:mm a", Locale.ROOT);
    private static final int TOPBAR_H = 30;
    private static final int TAB_ROW_H = 26;
    private static final int CONTENT_PAD = 12;

    private final @Nullable Screen parent;

    private NavTab activeTab;
    private @Nullable Module activeSettingsModule;
    private ModuleCategory selectedCategory = ModuleCategory.ALL;
    private boolean favoritesOnly = false;
    private String searchQuery = "";
    private boolean searchFocused = false;

    private @Nullable Module listeningModule = null;
    private boolean listeningMenuKeybind = false;
    private boolean previewTargetColor = false;

    private double scrollOffset = 0.0;
    private int contentTotalHeight = 0;

    private @Nullable NumberSetting draggingNumberSetting = null;
    private @Nullable ColorSetting draggingColorSetting = null;
    private int draggingColorChannel = -1;
    private int draggingSliderX = 0;
    private int draggingSliderW = 1;

    private int modalX;
    private int modalY;
    private int modalW;
    private int modalH;

    private final List<ClickZone> clickZones = new ArrayList<>();

    public FireClientScreen(@Nullable Screen parent) {
        this(parent, NavTab.MODS, null);
    }

    public FireClientScreen(@Nullable Screen parent, NavTab initialTab, @Nullable Module initialModule) {
        super(Text.literal("FireClient"));
        this.parent = parent;
        this.activeTab = initialTab != null ? initialTab : NavTab.MODS;
        this.activeSettingsModule = initialModule;
    }

    private void computeLayout() {
        this.modalW = Math.max(360, Math.min(680, this.width - 36));
        int topReserved = TOPBAR_H + TAB_ROW_H + 22;
        this.modalH = Math.max(210, Math.min(390, this.height - topReserved - 16));
        this.modalX = (this.width - this.modalW) / 2;
        this.modalY = topReserved;
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.client != null && this.client.world == null) {
            context.fillGradient(0, 0, this.width, this.height, 0xFF0A0C11, 0xFF130D11);
        } else {
            context.fill(0, 0, this.width, this.height, FireTheme.BG_BACKDROP);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        computeLayout();
        this.renderBackground(context, mouseX, mouseY, delta);
        clickZones.clear();

        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc.getLanguageManager();

        // 1. Full-width Feather Top Bar (Emblem + Page Title + Clock | Player + Quick Icons)
        renderTopBar(context, mouseX, mouseY, fc, lang);

        // 2. Floating Navigation Tab Strip above the main obsidian panel
        renderFloatingTabRow(context, mouseX, mouseY, fc, lang);

        // 3. Main Rounded Obsidian Panel
        FireTheme.drawPanel(context, modalX, modalY, modalW, modalH, FireTheme.BG_PANEL, FireTheme.BORDER);

        int bodyX = modalX + 1;
        int bodyY = modalY + 1;
        int bodyW = modalW - 2;
        int bodyH = modalH - 2;

        // If Mod Menu grid view, render sticky filter/search sub-toolbar at top of panel
        int scrollAreaY = bodyY;
        int scrollAreaH = bodyH;
        if (activeTab == NavTab.MODS && activeSettingsModule == null) {
            int subBarH = 36;
            renderModFilterBar(context, mouseX, mouseY, bodyX, bodyY, bodyW, subBarH, fc, lang);
            context.fill(bodyX, bodyY + subBarH, bodyX + bodyW, bodyY + subBarH + 1, FireTheme.BORDER_SUBTLE);
            scrollAreaY = bodyY + subBarH + 1;
            scrollAreaH = bodyH - subBarH - 1;
        }

        context.enableScissor(bodyX, scrollAreaY, bodyX + bodyW, scrollAreaY + scrollAreaH);
        if (activeTab == NavTab.SETTINGS) {
            renderClientSettingsView(context, mouseX, mouseY, bodyX, scrollAreaY, bodyW, scrollAreaH, fc, lang);
        } else if (activeSettingsModule != null) {
            renderModuleSettingsView(context, mouseX, mouseY, bodyX, scrollAreaY, bodyW, scrollAreaH, activeSettingsModule, lang);
        } else {
            renderModGridView(context, mouseX, mouseY, bodyX, scrollAreaY, bodyW, scrollAreaH, fc, lang);
        }
        context.disableScissor();

        // Scrollbar
        int maxScroll = Math.max(0, contentTotalHeight - scrollAreaH);
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }
        if (maxScroll > 0) {
            int trackH = scrollAreaH - 12;
            int thumbH = Math.max(24, Math.round((float) scrollAreaH / contentTotalHeight * trackH));
            int thumbY = scrollAreaY + 6 + Math.round((float) (scrollOffset / maxScroll) * (trackH - thumbH));
            int barX = modalX + modalW - 6;
            context.fill(barX, scrollAreaY + 6, barX + 3, scrollAreaY + 6 + trackH, 0x55252A36);
            context.fill(barX, thumbY, barX + 3, thumbY + thumbH, FireTheme.CRIMSON_BRIGHT);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderTopBar(DrawContext context, int mouseX, int mouseY, FireClient fc, LanguageManager lang) {
        context.fill(0, 0, this.width, TOPBAR_H, FireTheme.BG_TOPBAR);
        context.fill(0, TOPBAR_H, this.width, TOPBAR_H + 1, FireTheme.BORDER_SUBTLE);

        // Left: Emblem + Active Title + Live Clock pill
        FireTheme.drawEmblem(context, 18, TOPBAR_H / 2, 8);
        String pageTitle = activeTab == NavTab.SETTINGS
                ? lang.tr("fireclient.tab.settings")
                : lang.tr("fireclient.tab.mods");
        context.drawTextWithShadow(this.textRenderer, pageTitle, 34, 11, FireTheme.TEXT_PRIMARY);

        int titleEnd = 34 + this.textRenderer.getWidth(pageTitle) + 12;
        String clockText = LocalDateTime.now().format(CLOCK_FORMAT);
        int clockW = this.textRenderer.getWidth(clockText) + 14;
        FireTheme.drawPanel(context, titleEnd, 6, clockW, 18, FireTheme.BG_CONTROL, FireTheme.BORDER_SUBTLE);
        context.drawCenteredTextWithShadow(this.textRenderer, clockText, titleEnd + clockW / 2, 11, FireTheme.TEXT_SECONDARY);

        // Right: Player profile + Quick HUD Editor & Settings icons
        int rx = this.width - 10;
        int iconSq = 20;

        // HUD Editor shortcut
        int hudX = rx - iconSq;
        boolean hudHov = isInside(mouseX, mouseY, hudX, 5, iconSq, iconSq);
        FireTheme.drawPanel(context, hudX, 5, iconSq, iconSq, hudHov ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL, hudHov ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        FireTheme.drawHudLayoutIcon(context, hudX + iconSq / 2, 15, FireTheme.TEXT_PRIMARY);
        addZone(hudX, 5, iconSq, iconSq, false, () -> {
            if (this.client != null) {
                this.client.setScreen(new FireHudEditorScreen(parent));
            }
        });

        // Settings shortcut
        int setX = hudX - 5 - iconSq;
        boolean setHov = isInside(mouseX, mouseY, setX, 5, iconSq, iconSq);
        FireTheme.drawPanel(context, setX, 5, iconSq, iconSq, setHov ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL, setHov ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        FireTheme.drawGearIcon(context, setX + iconSq / 2, 15, FireTheme.TEXT_PRIMARY);
        addZone(setX, 5, iconSq, iconSq, false, () -> {
            activeTab = NavTab.SETTINGS;
            activeSettingsModule = null;
            searchFocused = false;
            scrollOffset = 0.0;
        });

        // Player name pill
        String username = fc.getPlayerDisplayName();
        int profW = this.textRenderer.getWidth(username) + 26;
        int profX = setX - 6 - profW;
        FireTheme.drawPanel(context, profX, 5, profW, iconSq, FireTheme.BG_CONTROL, FireTheme.BORDER);
        FireTheme.drawPlayerBadgeIcon(context, profX + 4, 8, 14);
        context.drawTextWithShadow(this.textRenderer, username, profX + 21, 11, FireTheme.TEXT_PRIMARY);
    }

    private void renderFloatingTabRow(DrawContext context, int mouseX, int mouseY, FireClient fc, LanguageManager lang) {
        int rowY = TOPBAR_H + 11;
        int curX = modalX;
        int gap = 6;

        // Tab 1: MOD MENU (Wide crimson active pill like Screenshot 1)
        String modsLabel = lang.tr("fireclient.tab.mods");
        int modsW = Math.max(82, this.textRenderer.getWidth(modsLabel) + 28);
        boolean modsActive = activeTab == NavTab.MODS;
        boolean modsHover = isInside(mouseX, mouseY, curX, rowY, modsW, TAB_ROW_H);
        if (modsActive) {
            FireTheme.drawCrimsonBar(context, curX + 1, rowY + 1, modsW - 2, TAB_ROW_H - 2);
            context.drawBorder(curX, rowY, modsW, TAB_ROW_H, FireTheme.CRIMSON_BRIGHT);
        } else {
            FireTheme.drawPanel(context, curX, rowY, modsW, TAB_ROW_H, modsHover ? FireTheme.BG_CARD_HOVER : FireTheme.BG_CARD, FireTheme.BORDER);
        }
        FireTheme.drawGridIcon(context, curX + 12, rowY + TAB_ROW_H / 2, FireTheme.TEXT_PRIMARY);
        context.drawTextWithShadow(this.textRenderer, modsLabel, curX + 22, rowY + 9, FireTheme.TEXT_PRIMARY);
        addZone(curX, rowY, modsW, TAB_ROW_H, false, () -> {
            activeTab = NavTab.MODS;
            activeSettingsModule = null;
            searchFocused = false;
            scrollOffset = 0.0;
        });
        curX += modsW + gap;

        // Tab 2: Client Settings (Gear icon square tab)
        int sqTabW = 30;
        boolean setActive = activeTab == NavTab.SETTINGS;
        boolean setHover = isInside(mouseX, mouseY, curX, rowY, sqTabW, TAB_ROW_H);
        if (setActive) {
            FireTheme.drawCrimsonBar(context, curX + 1, rowY + 1, sqTabW - 2, TAB_ROW_H - 2);
            context.drawBorder(curX, rowY, sqTabW, TAB_ROW_H, FireTheme.CRIMSON_BRIGHT);
        } else {
            FireTheme.drawPanel(context, curX, rowY, sqTabW, TAB_ROW_H, setHover ? FireTheme.BG_CARD_HOVER : FireTheme.BG_CARD, FireTheme.BORDER);
        }
        FireTheme.drawGearIcon(context, curX + sqTabW / 2, rowY + TAB_ROW_H / 2, FireTheme.TEXT_PRIMARY);
        addZone(curX, rowY, sqTabW, TAB_ROW_H, false, () -> {
            activeTab = NavTab.SETTINGS;
            activeSettingsModule = null;
            searchFocused = false;
            scrollOffset = 0.0;
        });
        curX += sqTabW + gap;

        // Tab 3: HUD Editor direct jump (HUD layout icon square tab)
        boolean hudHover = isInside(mouseX, mouseY, curX, rowY, sqTabW, TAB_ROW_H);
        FireTheme.drawPanel(context, curX, rowY, sqTabW, TAB_ROW_H, hudHover ? FireTheme.BG_CARD_HOVER : FireTheme.BG_CARD, hudHover ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        FireTheme.drawHudLayoutIcon(context, curX + sqTabW / 2, rowY + TAB_ROW_H / 2, FireTheme.TEXT_PRIMARY);
        addZone(curX, rowY, sqTabW, TAB_ROW_H, false, () -> {
            if (this.client != null) {
                this.client.setScreen(new FireHudEditorScreen(parent));
            }
        });
        curX += sqTabW + gap;

        // Tab 4: Language Switcher (EN / VI / Auto instant toggle)
        String langLabel = lang.tr("fireclient.lang.switcher", lang.getModeLabel());
        int langW = Math.max(66, this.textRenderer.getWidth(langLabel) + 16);
        boolean langHover = isInside(mouseX, mouseY, curX, rowY, langW, TAB_ROW_H);
        FireTheme.drawPanel(context, curX, rowY, langW, TAB_ROW_H, langHover ? FireTheme.BG_CARD_HOVER : FireTheme.BG_CARD, langHover ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        context.drawCenteredTextWithShadow(this.textRenderer, langLabel, curX + langW / 2, rowY + 9, FireTheme.TEXT_PRIMARY);
        addZone(curX, rowY, langW, TAB_ROW_H, false, () -> {
            fc.getLanguageManager().cycleMode();
            fc.saveConfig();
        });

        // Far-Right: Crimson-bordered Close (X) square button
        int closeSize = TAB_ROW_H;
        int closeX = modalX + modalW - closeSize;
        boolean closeHover = isInside(mouseX, mouseY, closeX, rowY, closeSize, closeSize);
        FireTheme.drawPanel(
                context,
                closeX,
                rowY,
                closeSize,
                closeSize,
                closeHover ? FireTheme.CRIMSON : 0xE6221116,
                FireTheme.CRIMSON_BRIGHT
        );
        context.drawCenteredTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.close"), closeX + closeSize / 2, rowY + 9, FireTheme.TEXT_PRIMARY);
        addZone(closeX, rowY, closeSize, closeSize, false, this::close);
    }

    private void renderModFilterBar(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bx,
            int by,
            int bw,
            int bh,
            FireClient fc,
            LanguageManager lang
    ) {
        int cy = by + 8;
        int pillH = 20;
        int cx = bx + CONTENT_PAD;

        // Left: Dynamic category pills (All, PvP, HUD, Visual, Misc)
        for (ModuleCategory cat : ModuleCategory.values()) {
            String label = lang.tr(cat.getTranslationKey());
            int pillW = Math.max(38, this.textRenderer.getWidth(label) + 16);
            boolean active = selectedCategory == cat;
            boolean hov = isInside(mouseX, mouseY, cx, cy, pillW, pillH);
            if (active) {
                FireTheme.drawCrimsonBar(context, cx + 1, cy + 1, pillW - 2, pillH - 2);
                context.drawBorder(cx, cy, pillW, pillH, FireTheme.CRIMSON_BRIGHT);
            } else {
                FireTheme.drawPanel(context, cx, cy, pillW, pillH, hov ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL, FireTheme.BORDER_SUBTLE);
            }
            context.drawCenteredTextWithShadow(this.textRenderer, label, cx + pillW / 2, cy + 6, active ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_SECONDARY);
            addZone(cx, cy, pillW, pillH, false, () -> {
                selectedCategory = cat;
                scrollOffset = 0.0;
            });
            cx += pillW + 5;
        }

        // Right: Grid layout toggle | Favorites Heart filter | Search Box
        int rightX = bx + bw - CONTENT_PAD;

        // Grid toggle
        int gridX = rightX - pillH;
        boolean gridHov = isInside(mouseX, mouseY, gridX, cy, pillH, pillH);
        FireTheme.drawPanel(context, gridX, cy, pillH, pillH, fc.isCompactGrid() ? FireTheme.CRIMSON_SOFT_BG : (gridHov ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL), fc.isCompactGrid() ? FireTheme.CRIMSON : FireTheme.BORDER);
        FireTheme.drawGridIcon(context, gridX + pillH / 2, cy + pillH / 2, FireTheme.TEXT_PRIMARY);
        addZone(gridX, cy, pillH, pillH, false, () -> fc.setCompactGrid(!fc.isCompactGrid()));

        // Favorites heart toggle
        int favX = gridX - 5 - pillH;
        boolean favHov = isInside(mouseX, mouseY, favX, cy, pillH, pillH);
        FireTheme.drawPanel(context, favX, cy, pillH, pillH, favoritesOnly ? FireTheme.CRIMSON_SOFT_BG : (favHov ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL), favoritesOnly ? FireTheme.CRIMSON : FireTheme.BORDER);
        FireTheme.drawHeartIcon(context, favX + pillH / 2, cy + pillH / 2, favoritesOnly ? FireTheme.CRIMSON_BRIGHT : FireTheme.TEXT_SECONDARY, favoritesOnly);
        addZone(favX, cy, pillH, pillH, false, () -> {
            favoritesOnly = !favoritesOnly;
            scrollOffset = 0.0;
        });

        // Search input box
        int searchW = Math.max(92, Math.min(150, favX - cx - 10));
        int searchX = favX - 6 - searchW;
        if (searchW >= 68) {
            FireTheme.drawPanel(context, searchX, cy, searchW, pillH, FireTheme.BG_INPUT, searchFocused ? FireTheme.CRIMSON_BRIGHT : FireTheme.BORDER);
            boolean showCaret = searchFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
            String display = searchQuery.isEmpty() && !searchFocused
                    ? lang.tr("fireclient.ui.search_placeholder")
                    : (searchQuery + (showCaret ? "_" : ""));
            int col = searchQuery.isEmpty() && !searchFocused ? FireTheme.TEXT_MUTED : FireTheme.TEXT_PRIMARY;
            String trimmed = this.textRenderer.trimToWidth(display, searchW - 12);
            context.drawTextWithShadow(this.textRenderer, trimmed, searchX + 6, cy + 6, col);
            addZone(searchX, cy, searchW, pillH, false, () -> searchFocused = true);
        }
    }

    private void renderModGridView(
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

        List<Module> filtered = getFilteredModules(fc, lang);
        if (filtered.isEmpty()) {
            String empty = lang.tr("fireclient.ui.no_modules_match");
            context.drawCenteredTextWithShadow(this.textRenderer, empty, bodyX + bodyW / 2, bodyY + 48, FireTheme.TEXT_SECONDARY);
            contentTotalHeight = 100;
            return;
        }

        int cols = fc.isCompactGrid()
                ? (innerW >= 460 ? 3 : 2)
                : (innerW >= 540 ? 4 : (innerW >= 380 ? 3 : 2));
        int colGap = 9;
        int cardW = (innerW - colGap * (cols - 1)) / cols;
        int cardH = 102;

        for (int i = 0; i < filtered.size(); i++) {
            Module module = filtered.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = innerX + col * (cardW + colGap);
            int cy = curY + row * (cardH + colGap);
            renderFeatherModuleCard(context, mouseX, mouseY, cx, cy, cardW, cardH, module, lang);
        }

        int rows = (filtered.size() + cols - 1) / cols;
        curY += rows * (cardH + colGap) + CONTENT_PAD;
        contentTotalHeight = curY - (bodyY - (int) Math.round(scrollOffset));
    }

    private List<Module> getFilteredModules(FireClient fc, LanguageManager lang) {
        List<Module> out = new ArrayList<>();
        String q = searchQuery.trim().toLowerCase(Locale.ROOT);
        for (Module m : fc.getModuleManager().getModules()) {
            if (selectedCategory != ModuleCategory.ALL && m.getCategory() != selectedCategory) {
                continue;
            }
            if (favoritesOnly && !m.isFavorite()) {
                continue;
            }
            if (!q.isEmpty()) {
                String name = lang.tr(m.getNameKey()).toLowerCase(Locale.ROOT);
                String desc = lang.tr(m.getDescriptionKey()).toLowerCase(Locale.ROOT);
                if (!name.contains(q) && !desc.contains(q) && !m.getId().toLowerCase(Locale.ROOT).contains(q)) {
                    continue;
                }
            }
            out.add(m);
        }
        return out;
    }

    private void renderFeatherModuleCard(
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

        int cardBg = hovered ? FireTheme.BG_CARD_HOVER : FireTheme.BG_CARD;
        int cardBorder = hovered ? FireTheme.BORDER_HOVER : FireTheme.BORDER;
        FireTheme.drawPanel(context, x, y, w, h, cardBg, cardBorder);

        // Top row: Module Title left + Favorite Heart icon right
        int heartX = x + w - 14;
        int heartY = y + 12;
        boolean heartHov = isInside(mouseX, mouseY, heartX - 6, heartY - 6, 12, 12);
        int heartCol = module.isFavorite()
                ? FireTheme.CRIMSON_BRIGHT
                : (heartHov ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_MUTED);
        FireTheme.drawHeartIcon(context, heartX, heartY, heartCol, module.isFavorite());
        addZone(heartX - 6, heartY - 6, 12, 12, true, module::toggleFavorite);

        String title = lang.tr(module.getNameKey());
        String trimmedTitle = this.textRenderer.trimToWidth(title, Math.max(40, w - 30));
        context.drawTextWithShadow(
                this.textRenderer,
                trimmedTitle,
                x + 9,
                y + 9,
                enabled || hovered ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_SECONDARY
        );

        // Center: Large crisp 2D vector icon
        int iconColor = enabled ? FireTheme.TEXT_PRIMARY : (hovered ? 0xFFB0B8C8 : 0xFF6B7386);
        module.getIcon().render(context, x + w / 2, y + h / 2 - 4, iconColor);

        // Bottom row: Square Gear Settings button + Green Enabled / Dark Disabled pill
        int btnH = 20;
        int btnY = y + h - btnH - 8;
        int gearW = 20;
        int gearX = x + 8;
        boolean gearHov = isInside(mouseX, mouseY, gearX, btnY, gearW, btnH);
        FireTheme.drawPanel(
                context,
                gearX,
                btnY,
                gearW,
                btnH,
                gearHov ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL,
                gearHov ? FireTheme.BORDER_HOVER : FireTheme.BORDER_SUBTLE
        );
        FireTheme.drawGearIcon(context, gearX + gearW / 2, btnY + btnH / 2, gearHov ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_SECONDARY);
        addZone(gearX, btnY, gearW, btnH, true, () -> {
            activeSettingsModule = module;
            listeningModule = null;
            listeningMenuKeybind = false;
            searchFocused = false;
            scrollOffset = 0.0;
        });

        int toggleX = gearX + gearW + 5;
        int toggleW = Math.max(40, (x + w - 8) - toggleX);
        drawEnabledTogglePill(context, mouseX, mouseY, toggleX, btnY, toggleW, btnH, enabled, lang);
        addZone(toggleX, btnY, toggleW, btnH, true, module::toggle);
    }

    private void renderClientSettingsView(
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

        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.client_settings"), innerX, curY, FireTheme.TEXT_PRIMARY);
        curY += 13;
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.client_settings_desc"), innerX, curY, FireTheme.TEXT_SECONDARY);
        curY += 18;

        // 1. Custom Title Screen
        curY = renderSettingRowToggle(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.ui.custom_title_screen"),
                fc.isCustomTitleScreenEnabled(),
                () -> fc.setCustomTitleScreenEnabled(!fc.isCustomTitleScreenEnabled()),
                lang);
        curY += 8;

        // 2. Default Menu View (HUD Editor Hub vs Mod Menu)
        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.ui.default_menu_view"),
                lang.tr(fc.getDefaultMenuView().getTranslationKey()),
                false,
                () -> fc.setDefaultMenuView(fc.getDefaultMenuView().next()));
        curY += 8;

        // 3. Menu Keybind
        String menuKeyLabel = listeningMenuKeybind
                ? lang.tr("fireclient.ui.listening")
                : lang.tr("fireclient.ui.key_format", fc.getMenuKeybind().getDisplayName(lang));
        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.ui.menu_keybind"),
                menuKeyLabel,
                listeningMenuKeybind,
                () -> {
                    listeningModule = null;
                    listeningMenuKeybind = true;
                });
        curY += 8;

        // 4. Language Mode
        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.lang.switcher", ""),
                lang.getModeLabel(),
                false,
                () -> {
                    fc.getLanguageManager().cycleMode();
                    fc.saveConfig();
                });
        curY += 8;

        // 5. Reset HUD Positions
        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.tab.hud"),
                lang.tr("fireclient.ui.reset_hud"),
                false,
                () -> fc.getModuleManager().resetAllHudPositions());

        curY += CONTENT_PAD + 10;
        contentTotalHeight = curY - (bodyY - (int) Math.round(scrollOffset));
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

        // Top action row: < Back | Reset Defaults | [Key: ...] | Enabled/Disabled
        String backLabel = lang.tr("fireclient.ui.back");
        int backW = Math.max(96, this.textRenderer.getWidth(backLabel) + 16);
        int topH = 20;
        drawActionPill(context, mouseX, mouseY, innerX, curY, backW, topH, backLabel, false);
        addZone(innerX, curY, backW, topH, true, () -> {
            activeSettingsModule = null;
            listeningModule = null;
            scrollOffset = 0.0;
        });

        int toggleW = 64;
        int toggleX = innerX + innerW - toggleW;
        drawEnabledTogglePill(context, mouseX, mouseY, toggleX, curY, toggleW, topH, module.isEnabled(), lang);
        addZone(toggleX, curY, toggleW, topH, true, module::toggle);

        boolean isListening = listeningModule == module;
        String keyLabel = isListening
                ? lang.tr("fireclient.ui.listening")
                : lang.tr("fireclient.ui.key_format", module.getKeybind().getDisplayName(lang));
        int keyW = Math.max(76, this.textRenderer.getWidth(keyLabel) + 14);
        int keyX = toggleX - keyW - 6;
        drawActionPill(context, mouseX, mouseY, keyX, curY, keyW, topH, keyLabel, isListening);
        addZone(keyX, curY, keyW, topH, true, () -> {
            listeningMenuKeybind = false;
            listeningModule = module;
        });

        String resetLabel = lang.tr("fireclient.ui.reset_defaults");
        int resetW = Math.max(68, this.textRenderer.getWidth(resetLabel) + 14);
        int resetX = keyX - resetW - 6;
        if (resetX > innerX + backW + 8) {
            drawActionPill(context, mouseX, mouseY, resetX, curY, resetW, topH, resetLabel, false);
            addZone(resetX, curY, resetW, topH, true, module::resetSettings);
        }

        curY += 28;

        context.drawTextWithShadow(this.textRenderer, lang.tr(module.getNameKey()), innerX, curY, FireTheme.TEXT_PRIMARY);
        curY += 13;
        context.drawTextWithShadow(this.textRenderer, lang.tr(module.getDescriptionKey()), innerX, curY, FireTheme.TEXT_SECONDARY);
        curY += 16;

        // Live Crosshair Preview box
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

            int boxW = 148;
            int boxH = 72;
            int boxX = innerX + innerW - boxW - 10;
            int boxY = curY + 10;
            context.fill(boxX, boxY, boxX + boxW / 2, boxY + boxH, 0xFF28303D);
            context.fill(boxX + boxW / 2, boxY, boxX + boxW, boxY + boxH, 0xFF13151B);
            context.drawBorder(boxX, boxY, boxW, boxH, FireTheme.BORDER);

            int argb = previewTargetColor ? crosshair.getTargetColorArgb() : crosshair.getNormalColorArgb();
            crosshair.renderAt(context, boxX + boxW / 2, boxY + boxH / 2, argb);

            curY += previewH + 10;
        }

        for (Setting<?> setting : module.getSettings()) {
            if (!setting.isVisible()) {
                continue;
            }
            if (setting instanceof BooleanSetting boolSetting) {
                curY = renderSettingRowToggle(context, mouseX, mouseY, innerX, curY, innerW,
                        lang.tr(boolSetting.getNameKey()), boolSetting.isEnabled(), boolSetting::toggle, lang);
            } else if (setting instanceof ModeSetting modeSetting) {
                curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                        lang.tr(modeSetting.getNameKey()), lang.tr(modeSetting.getCurrentModeTranslationKey()), false, modeSetting::cycle);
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

    private int renderSettingRowToggle(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            String label,
            boolean enabled,
            Runnable onToggle,
            LanguageManager lang
    ) {
        int rowH = 30;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.BG_CARD, FireTheme.BORDER);
        context.drawTextWithShadow(this.textRenderer, label, x + 12, y + 11, FireTheme.TEXT_PRIMARY);

        int toggleW = 64;
        int toggleH = 18;
        int toggleX = x + w - toggleW - 10;
        int toggleY = y + 6;
        drawEnabledTogglePill(context, mouseX, mouseY, toggleX, toggleY, toggleW, toggleH, enabled, lang);
        addZone(toggleX, toggleY, toggleW, toggleH, true, onToggle);

        return y + rowH;
    }

    private int renderSettingRowAction(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            String label,
            String buttonText,
            boolean highlighted,
            Runnable onAction
    ) {
        int rowH = 30;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.BG_CARD, FireTheme.BORDER);
        context.drawTextWithShadow(this.textRenderer, label, x + 12, y + 11, FireTheme.TEXT_PRIMARY);

        int btnW = Math.max(96, this.textRenderer.getWidth(buttonText) + 20);
        int btnH = 18;
        int btnX = x + w - btnW - 10;
        int btnY = y + 6;
        drawActionPill(context, mouseX, mouseY, btnX, btnY, btnW, btnH, buttonText, highlighted);
        addZone(btnX, btnY, btnW, btnH, true, onAction);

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
        context.drawTextWithShadow(this.textRenderer, valueStr, x + w - valW - 12, y + 7, FireTheme.CRIMSON_BRIGHT);

        int sliderX = x + 12;
        int sliderY = y + 23;
        int sliderW = w - 24;
        int sliderH = 6;

        drawSliderTrack(context, sliderX, sliderY, sliderW, sliderH, setting.getNormalized(), FireTheme.CRIMSON_BRIGHT);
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
        context.fill(x, y, x + w, y + h, 0xFF0C0E14);
        context.drawBorder(x, y, w, h, FireTheme.BORDER_SUBTLE);

        int filledW = (int) Math.round(w * clamped);
        if (filledW > 0) {
            context.fill(x, y, x + filledW, y + h, fillColor);
        }

        int knobX = x + filledW;
        context.fill(knobX - 2, y - 2, knobX + 3, y + h + 2, FireTheme.TEXT_PRIMARY);
    }

    private void drawEnabledTogglePill(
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
                ? (hovered ? FireTheme.ENABLED_HOVER : FireTheme.ENABLED_BG)
                : (hovered ? FireTheme.DISABLED_HOVER : FireTheme.DISABLED_BG);
        int border = enabled
                ? FireTheme.ENABLED_BORDER
                : (hovered ? FireTheme.BORDER_HOVER : FireTheme.BORDER_SUBTLE);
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
                ? FireTheme.CRIMSON_SOFT_BG
                : (hovered ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL);
        int border = highlighted
                ? FireTheme.CRIMSON_BRIGHT
                : (hovered ? FireTheme.CRIMSON : FireTheme.BORDER);
        FireTheme.drawPanel(context, x, y, w, h, fill, border);

        int textColor = highlighted ? 0xFFFFB2BA : FireTheme.TEXT_PRIMARY;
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
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && !isListeningForKeybind() && activeTab == NavTab.MODS && activeSettingsModule == null) {
            if (!Character.isISOControl(chr) && searchQuery.length() < 32) {
                searchQuery += chr;
                scrollOffset = 0.0;
                return true;
            }
        }
        return super.charTyped(chr, modifiers);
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
        if (searchFocused && activeTab == NavTab.MODS && activeSettingsModule == null) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                scrollOffset = 0.0;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchFocused = false;
                if (!searchQuery.isEmpty()) {
                    searchQuery = "";
                    return true;
                }
            }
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
            assignListenedKeybind(Keybind.ofMouse(button));
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            searchFocused = false;
            int bodyX = modalX + 1;
            int bodyY = modalY + 1 + ((activeTab == NavTab.MODS && activeSettingsModule == null) ? 37 : 0);
            int bodyW = modalW - 2;
            int bodyH = modalH - 2 - ((activeTab == NavTab.MODS && activeSettingsModule == null) ? 37 : 0);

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
        int scrollAreaH = modalH - 2 - ((activeTab == NavTab.MODS && activeSettingsModule == null) ? 37 : 0);
        int maxScroll = Math.max(0, contentTotalHeight - scrollAreaH);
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
