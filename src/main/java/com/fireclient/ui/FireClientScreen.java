package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.impl.AutoLoginModule;
import com.fireclient.module.impl.AutoTextModule;
import com.fireclient.module.impl.CrosshairModule;
import com.fireclient.module.impl.WaypointsModule;
import com.fireclient.profile.ProfileManager;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import com.fireclient.setting.Setting;
import com.fireclient.setting.StringSetting;
import com.fireclient.theme.ThemeManager;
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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Extensible Feather Client-style Mod Menu, Theme Settings, Profile System, and Client Settings Screen.
 * Fully responsive across all Minecraft GUI scales with draggable scrollbar, live search,
 * category filters (Combat, Survival, Visual, Performance, HUD), Dark/Light theme, and JSON profiles.
 */
public final class FireClientScreen extends Screen {

    public enum NavTab {
        MODS,
        THEME,
        PROFILES,
        SETTINGS
    }

    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd hh:mm a", Locale.ROOT);

    private final @Nullable Screen parent;

    private NavTab activeTab;
    private @Nullable Module activeSettingsModule;
    private ModuleCategory selectedCategory = ModuleCategory.ALL;
    private boolean favoritesOnly = false;
    private String searchQuery = "";
    private boolean searchFocused = false;

    private String newProfileInput = "";
    private boolean profileInputFocused = false;
    private @Nullable StringSetting focusedStringSetting = null;

    private @Nullable Module listeningModule = null;
    private boolean listeningMenuKeybind = false;
    private boolean previewTargetColor = false;

    private double scrollOffset = 0.0;
    private int contentTotalHeight = 0;

    private int topBarH = 28;
    private int tabRowH = 24;
    private int tabRowY = 36;
    private int contentPad = 10;
    private int modalX;
    private int modalY;
    private int modalW;
    private int modalH;

    private int scrollAreaX;
    private int scrollAreaY;
    private int scrollAreaW;
    private int scrollAreaH;
    private int lastMaxScroll = 0;
    private int scrollbarHitX;
    private int scrollbarHitW = 12;
    private int scrollbarTrackY;
    private int scrollbarTrackH;
    private int scrollbarThumbY;
    private int scrollbarThumbH;
    private boolean draggingScrollbar = false;
    private double scrollbarGrabOffsetY = 0.0;

    // Slider dragging state
    private @Nullable NumberSetting draggingNumberSetting = null;
    private @Nullable ColorSetting draggingColorSetting = null;
    private boolean draggingThemeOpacity = false;
    private boolean draggingBgDim = false;
    private int draggingColorChannel = -1;
    private int draggingSliderX = 0;
    private int draggingSliderW = 1;

    private final List<ClickZone> clickZones = new ArrayList<>();

    private FireButton lockCopyUuidButton;
    private FireButton lockRetryButton;
    private FireButton lockCloseButton;
    private long lockCopiedUntilMs = 0L;
    private boolean backgroundRenderedThisFrame = false;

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
        boolean shortScreen = this.height < 280;
        boolean narrowScreen = this.width < 440;

        this.topBarH = shortScreen ? 22 : 28;
        this.tabRowH = shortScreen ? 20 : 24;
        this.contentPad = narrowScreen ? 8 : 11;

        int topGap = shortScreen ? 5 : 9;
        int bottomMargin = shortScreen ? 6 : 14;
        int sideMargin = narrowScreen ? 8 : 18;

        int maxAvailW = Math.max(200, this.width - sideMargin * 2);
        this.modalW = Math.min(680, maxAvailW);
        this.modalX = Math.max(4, (this.width - this.modalW) / 2);

        this.tabRowY = this.topBarH + topGap;
        this.modalY = this.tabRowY + this.tabRowH + topGap;

        int availH = this.height - this.modalY - bottomMargin;
        this.modalH = Math.max(84, Math.min(410, availH));
        if (this.modalY + this.modalH > this.height - 4) {
            this.modalH = Math.max(64, this.height - this.modalY - 4);
        }
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();

        LanguageManager lang = FireClient.getInstance().getLanguageManager();
        this.lockCopyUuidButton = addDrawableChild(new FireButton(
                0, 0, 110, 22,
                lang.text("fireclient.license.copy_uuid"),
                FireButton.Style.DEFAULT,
                () -> {
                    if (LicenseManager.copyUuidToClipboard(this.client)) {
                        this.lockCopiedUntilMs = System.currentTimeMillis() + 2000L;
                    }
                }
        ));
        this.lockRetryButton = addDrawableChild(new FireButton(
                0, 0, 110, 22,
                lang.text("fireclient.license.retry"),
                FireButton.Style.CRIMSON,
                LicenseManager::verifyAsync
        ));
        this.lockCloseButton = addDrawableChild(new FireButton(
                0, 0, 96, 20,
                lang.text("fireclient.license.close"),
                FireButton.Style.SUBTLE_DANGER,
                this::close
        ));
        setLockButtonsVisible(false);
    }

    private void setLockButtonsVisible(boolean visible) {
        if (lockCopyUuidButton != null) {
            lockCopyUuidButton.visible = visible;
            lockCopyUuidButton.active = visible;
        }
        if (lockRetryButton != null) {
            lockRetryButton.visible = visible;
            lockRetryButton.active = visible && !LicenseManager.isVerifying();
        }
        if (lockCloseButton != null) {
            lockCloseButton.visible = visible;
            lockCloseButton.active = visible;
        }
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
            if (FireTheme.isDark()) {
                context.fillGradient(0, 0, this.width, this.height, 0xFF0C0204, 0xFF210706);
                context.fillGradient(0, this.height / 2, this.width, this.height, 0x00FF4D08, 0x36FF4D08);
            } else {
                context.fillGradient(0, 0, this.width, this.height, 0xFFF5ECE4, 0xFFEBDDD2);
            }
        } else {
            context.fill(0, 0, this.width, this.height, FireTheme.bgBackdrop());
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        computeLayout();
        this.backgroundRenderedThisFrame = false;
        try {
            this.renderBackground(context, mouseX, mouseY, delta);
            clickZones.clear();

            FireClient fc = FireClient.getInstance();
            LanguageManager lang = fc.getLanguageManager();

            if (!LicenseManager.isAuthorized()) {
                renderLicenseLockedView(context, mouseX, mouseY, delta, fc, lang);
                return;
            }

            setLockButtonsVisible(false);

            if (activeSettingsModule != null && !LicenseManager.isModuleAllowed(activeSettingsModule.getId())) {
                activeSettingsModule = null;
                listeningModule = null;
                scrollOffset = 0.0;
            }

        renderTopBar(context, mouseX, mouseY, fc, lang);
        renderFloatingTabRow(context, mouseX, mouseY, fc, lang);

        FireTheme.drawPanel(context, modalX, modalY, modalW, modalH, FireTheme.bgPanel(), FireTheme.border());

        int bodyX = modalX + 1;
        int bodyY = modalY + 1;
        int bodyW = Math.max(100, modalW - 2);
        int bodyH = Math.max(40, modalH - 2);

        int subBarH = 0;
        if (activeTab == NavTab.MODS && activeSettingsModule == null) {
            subBarH = renderModFilterBar(context, mouseX, mouseY, bodyX, bodyY, bodyW, fc, lang);
            context.fill(bodyX, bodyY + subBarH, bodyX + bodyW, bodyY + subBarH + 1, FireTheme.borderSubtle());
            subBarH += 1;
        }

        this.scrollAreaX = bodyX;
        this.scrollAreaY = bodyY + subBarH;
        this.scrollAreaW = bodyW;
        this.scrollAreaH = Math.max(24, bodyH - subBarH);

        context.enableScissor(scrollAreaX, scrollAreaY, scrollAreaX + scrollAreaW, scrollAreaY + scrollAreaH);
        if (activeTab == NavTab.THEME) {
            renderThemeSettingsView(context, mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, fc, lang);
        } else if (activeTab == NavTab.PROFILES) {
            renderProfilesView(context, mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, fc, lang);
        } else if (activeTab == NavTab.SETTINGS) {
            renderClientSettingsView(context, mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, fc, lang);
        } else if (activeSettingsModule != null) {
            renderModuleSettingsView(context, mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, activeSettingsModule, lang);
        } else {
            renderModGridView(context, mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, fc, lang);
        }
        context.disableScissor();

        // Interactive Draggable Scrollbar
        this.lastMaxScroll = Math.max(0, contentTotalHeight - scrollAreaH);
        if (scrollOffset > lastMaxScroll) {
            scrollOffset = lastMaxScroll;
        }
        if (scrollOffset < 0.0) {
            scrollOffset = 0.0;
        }

        if (lastMaxScroll > 0 && scrollAreaH > 20) {
            int trackMargin = 4;
            this.scrollbarTrackY = scrollAreaY + trackMargin;
            this.scrollbarTrackH = Math.max(16, scrollAreaH - trackMargin * 2);
            this.scrollbarThumbH = Math.max(20, Math.min(scrollbarTrackH,
                    Math.round((float) scrollAreaH / Math.max(1, contentTotalHeight) * scrollbarTrackH)));
            int travel = Math.max(1, scrollbarTrackH - scrollbarThumbH);
            this.scrollbarThumbY = scrollbarTrackY + Math.round((float) (scrollOffset / lastMaxScroll) * travel);

            int barW = 5;
            int barX = modalX + modalW - barW - 4;
            this.scrollbarHitX = barX - 4;
            this.scrollbarHitW = barW + 8;

            boolean hoverThumb = isInside(mouseX, mouseY, scrollbarHitX, scrollbarThumbY, scrollbarHitW, scrollbarThumbH);
            boolean hoverTrack = isInside(mouseX, mouseY, scrollbarHitX, scrollbarTrackY, scrollbarHitW, scrollbarTrackH);

            context.fill(barX, scrollbarTrackY, barX + barW, scrollbarTrackY + scrollbarTrackH,
                    hoverTrack || draggingScrollbar ? 0x99381510 : 0x66220B09);
            int thumbCol = draggingScrollbar
                    ? FireTheme.accentBright()
                    : (hoverThumb ? FireTheme.accentBright() : FireTheme.accent());
            context.fill(barX, scrollbarThumbY, barX + barW, scrollbarThumbY + scrollbarThumbH, thumbCol);
        } else {
            this.scrollbarTrackH = 0;
            this.scrollbarThumbH = 0;
            this.draggingScrollbar = false;
        }

        super.render(context, mouseX, mouseY, delta);
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    private void renderLicenseLockedView(
            DrawContext context,
            int mouseX,
            int mouseY,
            float delta,
            FireClient fc,
            LanguageManager lang
    ) {
        // Minimal top bar with FireClient emblem + language switcher so user can switch EN/VI anytime
        context.fill(0, 0, this.width, topBarH, FireTheme.bgTopbar());
        context.fill(0, topBarH, this.width, topBarH + 1, FireTheme.borderSubtle());
        int topTextY = (topBarH - this.textRenderer.fontHeight) / 2 + 1;
        FireTheme.drawEmblem(context, 15, topBarH / 2, topBarH >= 26 ? 7 : 6);
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.brand"), 29, topTextY, FireTheme.textPrimary());

        String langLabel = lang.tr("fireclient.lang.switcher", lang.getModeLabel());
        int langBtnW = Math.max(54, this.textRenderer.getWidth(langLabel) + 12);
        int langBtnH = topBarH >= 26 ? 18 : 16;
        int langBtnX = this.width - 8 - langBtnW;
        int langBtnY = (topBarH - langBtnH) / 2;
        boolean langHov = isInside(mouseX, mouseY, langBtnX, langBtnY, langBtnW, langBtnH);
        FireTheme.drawPanel(context, langBtnX, langBtnY, langBtnW, langBtnH,
                langHov ? FireTheme.bgControlHover() : FireTheme.bgControl(),
                langHov ? FireTheme.borderHover() : FireTheme.border());
        context.drawCenteredTextWithShadow(this.textRenderer, langLabel, langBtnX + langBtnW / 2, topTextY, FireTheme.textPrimary());
        addZone(langBtnX, langBtnY, langBtnW, langBtnH, false, () -> {
            fc.getLanguageManager().cycleMode();
            fc.saveConfig();
        });

        boolean checking = LicenseManager.getStatus() == LicenseManager.Status.CHECKING;
        int cardW = Math.min(370, Math.max(220, this.width - 24));
        int cardH = Math.min(212, Math.max(154, this.height - topBarH - 22));
        int cardX = (this.width - cardW) / 2;
        int cardY = topBarH + Math.max(10, (this.height - topBarH - cardH) / 2);
        int pad = 14;
        int innerW = Math.max(120, cardW - pad * 2);

        FireTheme.drawPanel(context, cardX, cardY, cardW, cardH, FireTheme.bgPanel(),
                checking ? 0xFF8C5B12 : FireTheme.CRIMSON);
        FireTheme.drawHorizontalGradient(context, cardX + 1, cardY + 1, cardW - 2, 3,
                checking ? 0xFFF59E0B : FireTheme.CRIMSON_BRIGHT,
                checking ? 0xFFD97706 : FireTheme.CRIMSON_DARK);

        int curY = cardY + 14;
        FireTheme.drawEmblem(context, cardX + pad + 9, curY + 7, 9);
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.license.locked_heading"), innerW - 26),
                cardX + pad + 24, curY + 3,
                checking ? 0xFFF59E0B : FireTheme.CRIMSON_BRIGHT);
        curY += 24;

        String reasonLine = lang.tr(LicenseManager.getReasonTranslationKey());
        List<OrderedText> wrapped = this.textRenderer.wrapLines(Text.literal(reasonLine), innerW);
        int maxReasonLines = cardH < 175 ? 2 : 3;
        for (int i = 0; i < Math.min(maxReasonLines, wrapped.size()); i++) {
            context.drawTextWithShadow(this.textRenderer, wrapped.get(i), cardX + pad, curY, FireTheme.textPrimary());
            curY += 11;
        }
        curY += 4;

        String codeLine = lang.tr("fireclient.license.code_label", LicenseManager.getReason());
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(codeLine, innerW),
                cardX + pad, curY, FireTheme.textMuted());
        curY += 13;

        // UUID box (lowercase, hyphenless)
        int uuidH = 20;
        FireTheme.drawPanel(context, cardX + pad, curY, innerW, uuidH, FireTheme.bgControl(), FireTheme.border());
        String uuidText = lang.tr("fireclient.license.uuid_inline", LicenseManager.getDisplayUuid());
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(uuidText, innerW - 10),
                cardX + cardW / 2,
                curY + (uuidH - this.textRenderer.fontHeight) / 2 + 1,
                FireTheme.textPrimary()
        );

        // Position FireButton actions cleanly at bottom of lock card
        boolean showCopied = System.currentTimeMillis() < lockCopiedUntilMs;
        boolean verifying = LicenseManager.isVerifying();
        int closeH = 18;
        int closeW = Math.min(110, innerW);
        int closeY = cardY + cardH - closeH - 10;

        int actionH = 21;
        int actionGap = 8;
        int actionW = (innerW - actionGap) / 2;
        int actionY = closeY - actionH - 7;

        setLockButtonsVisible(true);
        if (lockCopyUuidButton != null) {
            lockCopyUuidButton.setX(cardX + pad);
            lockCopyUuidButton.setY(actionY);
            lockCopyUuidButton.setWidth(actionW);
            lockCopyUuidButton.setHeight(actionH);
            lockCopyUuidButton.setMessage(lang.text(showCopied ? "fireclient.license.copied" : "fireclient.license.copy_uuid"));
        }
        if (lockRetryButton != null) {
            lockRetryButton.setX(cardX + pad + actionW + actionGap);
            lockRetryButton.setY(actionY);
            lockRetryButton.setWidth(actionW);
            lockRetryButton.setHeight(actionH);
            lockRetryButton.active = !verifying;
            lockRetryButton.setMessage(lang.text(verifying ? "fireclient.license.checking_short" : "fireclient.license.retry"));
        }
        if (lockCloseButton != null) {
            lockCloseButton.setX(cardX + (cardW - closeW) / 2);
            lockCloseButton.setY(closeY);
            lockCloseButton.setWidth(closeW);
            lockCloseButton.setHeight(closeH);
            lockCloseButton.setMessage(lang.text("fireclient.license.close"));
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderTopBar(DrawContext context, int mouseX, int mouseY, FireClient fc, LanguageManager lang) {
        context.fill(0, 0, this.width, topBarH, FireTheme.bgTopbar());
        context.fill(0, topBarH, this.width, topBarH + 1, FireTheme.borderSubtle());

        int textY = (topBarH - this.textRenderer.fontHeight) / 2 + 1;

        FireTheme.drawEmblem(context, 15, topBarH / 2, topBarH >= 26 ? 7 : 6);
        String pageTitle = switch (activeTab) {
            case THEME -> lang.tr("fireclient.tab.theme");
            case PROFILES -> lang.tr("fireclient.tab.profiles");
            case SETTINGS -> lang.tr("fireclient.tab.settings");
            default -> lang.tr("fireclient.tab.mods");
        };
        context.drawTextWithShadow(this.textRenderer, pageTitle, 29, textY, FireTheme.textPrimary());

        int iconSq = topBarH >= 26 ? 18 : 16;
        int iconY = (topBarH - iconSq) / 2;
        int rx = this.width - 8;

        int hudX = rx - iconSq;
        boolean hudHov = isInside(mouseX, mouseY, hudX, iconY, iconSq, iconSq);
        FireTheme.drawPanel(context, hudX, iconY, iconSq, iconSq,
                hudHov ? FireTheme.bgControlHover() : FireTheme.bgControl(),
                hudHov ? FireTheme.borderHover() : FireTheme.border());
        FireTheme.drawHudLayoutIcon(context, hudX + iconSq / 2, iconY + iconSq / 2, FireTheme.textPrimary());
        addZone(hudX, iconY, iconSq, iconSq, false, () -> {
            if (this.client != null) {
                this.client.setScreen(new FireHudEditorScreen(parent));
            }
        });

        int setX = hudX - 4 - iconSq;
        boolean setHov = isInside(mouseX, mouseY, setX, iconY, iconSq, iconSq);
        FireTheme.drawPanel(context, setX, iconY, iconSq, iconSq,
                setHov ? FireTheme.bgControlHover() : FireTheme.bgControl(),
                setHov ? FireTheme.borderHover() : FireTheme.border());
        FireTheme.drawGearIcon(context, setX + iconSq / 2, iconY + iconSq / 2, FireTheme.textPrimary());
        addZone(setX, iconY, iconSq, iconSq, false, () -> switchTab(NavTab.SETTINGS));

        int rightUsedLeft = setX;
        if (this.width >= 340) {
            String username = this.textRenderer.trimToWidth(fc.getPlayerDisplayName(), 90);
            int profW = this.textRenderer.getWidth(username) + 24;
            int profX = setX - 5 - profW;
            if (profX > 29 + this.textRenderer.getWidth(pageTitle) + 12) {
                FireTheme.drawPanel(context, profX, iconY, profW, iconSq, FireTheme.bgControl(), FireTheme.border());
                FireTheme.drawPlayerBadgeIcon(context, profX + 3, iconY + (iconSq - 12) / 2, 12);
                context.drawTextWithShadow(this.textRenderer, username, profX + 19, textY, FireTheme.textPrimary());
                rightUsedLeft = profX;
            }
        }

        int titleEnd = 29 + this.textRenderer.getWidth(pageTitle) + 10;
        String clockText = LocalDateTime.now().format(CLOCK_FORMAT);
        int clockW = this.textRenderer.getWidth(clockText) + 12;
        if (titleEnd + clockW + 10 < rightUsedLeft) {
            FireTheme.drawPanel(context, titleEnd, iconY, clockW, iconSq, FireTheme.bgControl(), FireTheme.borderSubtle());
            context.drawCenteredTextWithShadow(this.textRenderer, clockText, titleEnd + clockW / 2, textY, FireTheme.textSecondary());
        }
    }

    private void switchTab(NavTab tab) {
        this.activeTab = tab;
        this.activeSettingsModule = null;
        this.searchFocused = false;
        this.profileInputFocused = false;
        this.scrollOffset = 0.0;
    }

    private void renderFloatingTabRow(DrawContext context, int mouseX, int mouseY, FireClient fc, LanguageManager lang) {
        int curX = modalX;
        int gap = modalW < 380 ? 4 : 6;
        int textY = tabRowY + (tabRowH - this.textRenderer.fontHeight) / 2 + 1;
        boolean compact = modalW < 420;

        int closeSize = tabRowH;
        int closeX = modalX + modalW - closeSize;
        boolean closeHover = isInside(mouseX, mouseY, closeX, tabRowY, closeSize, closeSize);
        FireTheme.drawPanel(
                context,
                closeX,
                tabRowY,
                closeSize,
                closeSize,
                closeHover ? FireTheme.accent() : 0xE6221116,
                FireTheme.accentBright()
        );
        context.drawCenteredTextWithShadow(this.textRenderer, lang.tr("fireclient.ui.close"), closeX + closeSize / 2, textY, 0xFFFFFFFF);
        addZone(closeX, tabRowY, closeSize, closeSize, false, this::close);

        int maxRight = closeX - gap;

        // Tab 1: MOD MENU
        String modsLabel = lang.tr("fireclient.tab.mods");
        final int mx = curX;
        int modsW = Math.min(maxRight - mx, Math.max(compact ? 62 : 78, this.textRenderer.getWidth(modsLabel) + 24));
        drawNavTabButton(context, mouseX, mouseY, mx, tabRowY, modsW, tabRowH, activeTab == NavTab.MODS, () -> {
            FireTheme.drawGridIcon(context, mx + 10, tabRowY + tabRowH / 2, activeTab == NavTab.MODS ? 0xFFFFFFFF : FireTheme.textPrimary());
            context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(modsLabel, Math.max(20, modsW - 22)),
                    mx + 19, textY, activeTab == NavTab.MODS ? 0xFFFFFFFF : FireTheme.textPrimary());
        });
        addZone(mx, tabRowY, modsW, tabRowH, false, () -> switchTab(NavTab.MODS));
        curX += modsW + gap;

        int sqTabW = compact ? 24 : 28;

        // Tab 2: Theme Settings (Palette icon)
        if (curX + sqTabW <= maxRight) {
            final int tx = curX;
            drawNavTabButton(context, mouseX, mouseY, tx, tabRowY, sqTabW, tabRowH, activeTab == NavTab.THEME, () ->
                    FireTheme.drawPaletteIcon(context, tx + sqTabW / 2, tabRowY + tabRowH / 2, activeTab == NavTab.THEME ? 0xFFFFFFFF : FireTheme.textPrimary())
            );
            addZone(tx, tabRowY, sqTabW, tabRowH, false, () -> switchTab(NavTab.THEME));
            curX += sqTabW + gap;
        }

        // Tab 3: Profiles (Layers icon)
        if (curX + sqTabW <= maxRight) {
            final int px = curX;
            drawNavTabButton(context, mouseX, mouseY, px, tabRowY, sqTabW, tabRowH, activeTab == NavTab.PROFILES, () ->
                    FireTheme.drawProfilesIcon(context, px + sqTabW / 2, tabRowY + tabRowH / 2, activeTab == NavTab.PROFILES ? 0xFFFFFFFF : FireTheme.textPrimary())
            );
            addZone(px, tabRowY, sqTabW, tabRowH, false, () -> switchTab(NavTab.PROFILES));
            curX += sqTabW + gap;
        }

        // Tab 4: Client Settings (Gear icon)
        if (curX + sqTabW <= maxRight) {
            final int sx = curX;
            drawNavTabButton(context, mouseX, mouseY, sx, tabRowY, sqTabW, tabRowH, activeTab == NavTab.SETTINGS, () ->
                    FireTheme.drawGearIcon(context, sx + sqTabW / 2, tabRowY + tabRowH / 2, activeTab == NavTab.SETTINGS ? 0xFFFFFFFF : FireTheme.textPrimary())
            );
            addZone(sx, tabRowY, sqTabW, tabRowH, false, () -> switchTab(NavTab.SETTINGS));
            curX += sqTabW + gap;
        }

        // Tab 5: HUD Editor jump
        if (curX + sqTabW <= maxRight) {
            final int hx = curX;
            drawNavTabButton(context, mouseX, mouseY, hx, tabRowY, sqTabW, tabRowH, false, () ->
                    FireTheme.drawHudLayoutIcon(context, hx + sqTabW / 2, tabRowY + tabRowH / 2, FireTheme.textPrimary())
            );
            addZone(hx, tabRowY, sqTabW, tabRowH, false, () -> {
                if (this.client != null) {
                    this.client.setScreen(new FireHudEditorScreen(parent));
                }
            });
            curX += sqTabW + gap;
        }

        // Tab 6: Active Profile quick badge (only when space permits)
        if (!compact && fc.getProfileManager() != null) {
            String profBadge = lang.tr("fireclient.profile.badge", fc.getProfileManager().getActiveProfile().toUpperCase(Locale.ROOT));
            int pbW = Math.min(110, Math.max(54, this.textRenderer.getWidth(profBadge) + 12));
            if (curX + pbW + 64 <= maxRight) {
                boolean hov = isInside(mouseX, mouseY, curX, tabRowY, pbW, tabRowH);
                FireTheme.drawPanel(context, curX, tabRowY, pbW, tabRowH,
                        hov ? FireTheme.bgCardHover() : FireTheme.bgCard(), FireTheme.border());
                context.drawCenteredTextWithShadow(this.textRenderer,
                        this.textRenderer.trimToWidth(profBadge, pbW - 8),
                        curX + pbW / 2, textY, FireTheme.textSecondary());
                addZone(curX, tabRowY, pbW, tabRowH, false, () -> switchTab(NavTab.PROFILES));
                curX += pbW + gap;
            }
        }

        // Tab 7: Language Switcher
        String langLabel = compact
                ? lang.getModeLabel()
                : lang.tr("fireclient.lang.switcher", lang.getModeLabel());
        int langW = Math.max(compact ? 30 : 60, this.textRenderer.getWidth(langLabel) + 12);
        if (curX + langW <= maxRight) {
            boolean langHover = isInside(mouseX, mouseY, curX, tabRowY, langW, tabRowH);
            FireTheme.drawPanel(context, curX, tabRowY, langW, tabRowH,
                    langHover ? FireTheme.bgCardHover() : FireTheme.bgCard(),
                    langHover ? FireTheme.borderHover() : FireTheme.border());
            context.drawCenteredTextWithShadow(this.textRenderer, langLabel, curX + langW / 2, textY, FireTheme.textPrimary());
            addZone(curX, tabRowY, langW, tabRowH, false, () -> {
                fc.getLanguageManager().cycleMode();
                fc.saveConfig();
            });
        }
    }

    private void drawNavTabButton(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            boolean active,
            Runnable renderIconAndLabel
    ) {
        boolean hover = isInside(mouseX, mouseY, x, y, w, h);
        FireTheme.drawInfernalButton(context, x, y, w, h, hover ? 1.0f : 0.0f, active, false, false);
        renderIconAndLabel.run();
    }

    private int renderModFilterBar(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bx,
            int by,
            int bw,
            FireClient fc,
            LanguageManager lang
    ) {
        int pillH = 18;
        int pad = contentPad;
        int catGap = 4;

        List<ModuleCategory> visibleCats = getVisibleCategories(fc);
        if (!visibleCats.contains(selectedCategory)) {
            selectedCategory = ModuleCategory.ALL;
            scrollOffset = 0.0;
        }
        ModuleCategory[] cats = visibleCats.toArray(new ModuleCategory[0]);
        int[] catWidths = new int[cats.length];
        int totalCatW = 0;
        for (int i = 0; i < cats.length; i++) {
            String label = lang.tr(cats[i].getTranslationKey());
            catWidths[i] = Math.max(28, this.textRenderer.getWidth(label) + 11);
            totalCatW += catWidths[i] + (i > 0 ? catGap : 0);
        }

        int rightToolsMinW = 92 + 5 + pillH + 4 + pillH + 8;
        boolean twoRow = (pad * 2 + totalCatW + rightToolsMinW) > bw;

        int row1Y = by + 7;
        int cx = bx + pad;

        int availRow1W = bw - pad * 2;
        if (cats.length > 0 && totalCatW > availRow1W) {
            int perCat = Math.max(22, (availRow1W - catGap * (cats.length - 1)) / cats.length);
            for (int i = 0; i < cats.length; i++) {
                catWidths[i] = perCat;
            }
        }

        for (int i = 0; i < cats.length; i++) {
            ModuleCategory cat = cats[i];
            int pillW = catWidths[i];
            boolean active = selectedCategory == cat;
            boolean hov = isInside(mouseX, mouseY, cx, row1Y, pillW, pillH);
            if (active) {
                FireTheme.drawCrimsonBar(context, cx + 1, row1Y + 1, pillW - 2, pillH - 2);
                context.drawBorder(cx, row1Y, pillW, pillH, FireTheme.accentBright());
            } else {
                FireTheme.drawPanel(context, cx, row1Y, pillW, pillH,
                        hov ? FireTheme.bgControlHover() : FireTheme.bgControl(), FireTheme.borderSubtle());
            }
            String label = this.textRenderer.trimToWidth(lang.tr(cat.getTranslationKey()), Math.max(16, pillW - 5));
            context.drawCenteredTextWithShadow(this.textRenderer, label, cx + pillW / 2, row1Y + 5,
                    active ? 0xFFFFFFFF : FireTheme.textSecondary());
            addZone(cx, row1Y, pillW, pillH, false, () -> {
                selectedCategory = cat;
                scrollOffset = 0.0;
            });
            cx += pillW + catGap;
        }

        int toolsY = twoRow ? (row1Y + pillH + 5) : row1Y;
        int rightX = bx + bw - pad;

        int gridX = rightX - pillH;
        boolean gridHov = isInside(mouseX, mouseY, gridX, toolsY, pillH, pillH);
        FireTheme.drawPanel(context, gridX, toolsY, pillH, pillH,
                fc.isCompactGrid() ? FireTheme.accentSoftBg() : (gridHov ? FireTheme.bgControlHover() : FireTheme.bgControl()),
                fc.isCompactGrid() ? FireTheme.accent() : FireTheme.border());
        FireTheme.drawGridIcon(context, gridX + pillH / 2, toolsY + pillH / 2, FireTheme.textPrimary());
        addZone(gridX, toolsY, pillH, pillH, false, () -> fc.setCompactGrid(!fc.isCompactGrid()));

        int favX = gridX - 4 - pillH;
        boolean favHov = isInside(mouseX, mouseY, favX, toolsY, pillH, pillH);
        FireTheme.drawPanel(context, favX, toolsY, pillH, pillH,
                favoritesOnly ? FireTheme.accentSoftBg() : (favHov ? FireTheme.bgControlHover() : FireTheme.bgControl()),
                favoritesOnly ? FireTheme.accent() : FireTheme.border());
        FireTheme.drawHeartIcon(context, favX + pillH / 2, toolsY + pillH / 2,
                favoritesOnly ? FireTheme.accentBright() : FireTheme.textSecondary(), favoritesOnly);
        addZone(favX, toolsY, pillH, pillH, false, () -> {
            favoritesOnly = !favoritesOnly;
            scrollOffset = 0.0;
        });

        int searchX;
        int searchW;
        if (twoRow) {
            searchX = bx + pad;
            searchW = Math.max(60, favX - 5 - searchX);
        } else {
            searchW = Math.max(84, Math.min(152, favX - cx - 8));
            searchX = favX - 5 - searchW;
        }
        if (searchW >= 54) {
            FireTheme.drawPanel(context, searchX, toolsY, searchW, pillH, FireTheme.bgInput(),
                    searchFocused ? FireTheme.accentBright() : FireTheme.border());
            boolean showCaret = searchFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
            String display = searchQuery.isEmpty() && !searchFocused
                    ? lang.tr("fireclient.ui.search_placeholder")
                    : (searchQuery + (showCaret ? "_" : ""));
            int col = searchQuery.isEmpty() && !searchFocused ? FireTheme.textMuted() : FireTheme.textPrimary();
            String trimmed = this.textRenderer.trimToWidth(display, searchW - 10);
            context.drawTextWithShadow(this.textRenderer, trimmed, searchX + 5, toolsY + 5, col);
            addZone(searchX, toolsY, searchW, pillH, false, () -> {
                searchFocused = true;
                profileInputFocused = false;
            });
        }

        return twoRow ? (7 + pillH + 5 + pillH + 6) : (7 + pillH + 7);
    }

    private void renderModGridView(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bodyX,
            int bodyY,
            int bodyW,
            FireClient fc,
            LanguageManager lang
    ) {
        int innerX = bodyX + contentPad;
        int innerW = Math.max(120, bodyW - contentPad * 2 - 11);
        int startY = bodyY + contentPad - (int) Math.round(scrollOffset);
        int curY = startY;

        List<Module> filtered = getFilteredModules(fc, lang);
        if (filtered.isEmpty()) {
            int totalAllowed = countAllowedModules(fc);
            if (totalAllowed == 0) {
                String heading = this.textRenderer.trimToWidth(lang.tr("fireclient.license.no_modules_granted"), Math.max(100, bodyW - 24));
                String hint = this.textRenderer.trimToWidth(lang.tr("fireclient.license.no_modules_hint"), Math.max(100, bodyW - 24));
                context.drawCenteredTextWithShadow(this.textRenderer, heading, bodyX + bodyW / 2, bodyY + 34, FireTheme.FLAME_GOLD);
                context.drawCenteredTextWithShadow(this.textRenderer, hint, bodyX + bodyW / 2, bodyY + 50, FireTheme.textSecondary());
                contentTotalHeight = 90;
            } else {
                String empty = lang.tr("fireclient.ui.no_modules_match");
                context.drawCenteredTextWithShadow(this.textRenderer, empty, bodyX + bodyW / 2, bodyY + 36, FireTheme.textSecondary());
                contentTotalHeight = 80;
            }
            return;
        }

        int cols;
        if (fc.isCompactGrid()) {
            cols = innerW >= 440 ? 3 : (innerW >= 240 ? 2 : 1);
        } else {
            cols = innerW >= 520 ? 4 : (innerW >= 360 ? 3 : (innerW >= 220 ? 2 : 1));
        }

        int colGap = innerW < 340 ? 6 : 9;
        int cardW = (innerW - colGap * (cols - 1)) / cols;
        int cardH = this.height < 260 ? 92 : 104;

        for (int i = 0; i < filtered.size(); i++) {
            Module module = filtered.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = innerX + col * (cardW + colGap);
            int cy = curY + row * (cardH + colGap);
            renderFeatherModuleCard(context, mouseX, mouseY, cx, cy, cardW, cardH, module, lang);
        }

        int rows = (filtered.size() + cols - 1) / cols;
        int totalEnd = startY + rows * (cardH + colGap) - colGap + contentPad;
        contentTotalHeight = Math.max(0, totalEnd - (bodyY - (int) Math.round(scrollOffset)));
    }

    private int countAllowedModules(FireClient fc) {
        int count = 0;
        for (Module m : fc.getModuleManager().getModules()) {
            if (LicenseManager.isModuleAllowed(m.getId())) {
                count++;
            }
        }
        return count;
    }

    private List<ModuleCategory> getVisibleCategories(FireClient fc) {
        List<ModuleCategory> visible = new ArrayList<>();
        visible.add(ModuleCategory.ALL);
        for (ModuleCategory cat : ModuleCategory.values()) {
            if (cat == ModuleCategory.ALL) {
                continue;
            }
            boolean hasAny = false;
            for (Module m : fc.getModuleManager().getModules()) {
                if (!LicenseManager.isModuleAllowed(m.getId())) {
                    continue;
                }
                if (cat == ModuleCategory.HUD) {
                    if (m instanceof com.fireclient.module.HudModule) {
                        hasAny = true;
                        break;
                    }
                } else if (m.getCategory() == cat) {
                    hasAny = true;
                    break;
                }
            }
            if (hasAny) {
                visible.add(cat);
            }
        }
        return visible;
    }

    private List<Module> getFilteredModules(FireClient fc, LanguageManager lang) {
        List<Module> out = new ArrayList<>();
        String q = searchQuery.trim().toLowerCase(Locale.ROOT);
        for (Module m : fc.getModuleManager().getModules()) {
            if (!LicenseManager.isModuleAllowed(m.getId())) {
                continue;
            }
            if (selectedCategory == ModuleCategory.HUD) {
                if (!(m instanceof com.fireclient.module.HudModule)) {
                    continue;
                }
            } else if (selectedCategory != ModuleCategory.ALL && m.getCategory() != selectedCategory) {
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
        boolean inViewport = isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH);
        boolean hovered = inViewport && isInside(mouseX, mouseY, x, y, w, h);
        boolean enabled = module.isEnabled();

        int cardBg = hovered ? FireTheme.bgCardHover() : FireTheme.bgCard();
        int cardBorder = hovered ? FireTheme.borderHover() : FireTheme.border();
        FireTheme.drawPanel(context, x, y, w, h, cardBg, cardBorder);

        int heartX = x + w - 12;
        int heartY = y + 11;
        boolean heartHov = inViewport && isInside(mouseX, mouseY, heartX - 6, heartY - 6, 12, 12);
        int heartCol = module.isFavorite()
                ? FireTheme.accentBright()
                : (heartHov ? FireTheme.textPrimary() : FireTheme.textMuted());
        FireTheme.drawHeartIcon(context, heartX, heartY, heartCol, module.isFavorite());
        addZone(heartX - 6, heartY - 6, 12, 12, true, module::toggleFavorite);

        String title = lang.tr(module.getNameKey());
        String trimmedTitle = this.textRenderer.trimToWidth(title, Math.max(30, w - 26));
        context.drawTextWithShadow(
                this.textRenderer,
                trimmedTitle,
                x + 8,
                y + 7,
                enabled || hovered ? FireTheme.textPrimary() : FireTheme.textSecondary()
        );

        // Center 2D vector icon
        int iconColor = enabled ? FireTheme.textPrimary() : (hovered ? FireTheme.textSecondary() : FireTheme.textMuted());
        module.getIcon().render(context, x + w / 2, y + h / 2 - 8, iconColor);

        // Short single-line description summary above controls
        String desc = lang.tr(module.getDescriptionKey());
        int btnH = h < 96 ? 18 : 20;
        int btnY = y + h - btnH - 7;
        context.getMatrices().push();
        context.getMatrices().translate(x + w / 2.0f, btnY - 10.0f, 0.0f);
        context.getMatrices().scale(0.75f, 0.75f, 1.0f);
        String shortDesc = this.textRenderer.trimToWidth(desc, Math.max(40, (int) ((w - 14) / 0.75f)));
        context.drawCenteredTextWithShadow(this.textRenderer, shortDesc, 0, 0, FireTheme.textMuted());
        context.getMatrices().pop();

        // Bottom row: Square Gear Settings button + Green Enabled / Dark Disabled pill
        int gearW = btnH;
        int gearX = x + 7;
        boolean gearHov = inViewport && isInside(mouseX, mouseY, gearX, btnY, gearW, btnH);
        FireTheme.drawPanel(
                context,
                gearX,
                btnY,
                gearW,
                btnH,
                gearHov ? FireTheme.bgControlHover() : FireTheme.bgControl(),
                gearHov ? FireTheme.borderHover() : FireTheme.borderSubtle()
        );
        FireTheme.drawGearIcon(context, gearX + gearW / 2, btnY + btnH / 2,
                gearHov ? FireTheme.textPrimary() : FireTheme.textSecondary());
        addZone(gearX, btnY, gearW, btnH, true, () -> {
            activeSettingsModule = module;
            listeningModule = null;
            listeningMenuKeybind = false;
            searchFocused = false;
            scrollOffset = 0.0;
        });

        int toggleX = gearX + gearW + 4;
        int toggleW = Math.max(36, (x + w - 7) - toggleX);
        drawEnabledTogglePill(context, mouseX, mouseY, toggleX, btnY, toggleW, btnH, enabled, lang, inViewport);
        addZone(toggleX, btnY, toggleW, btnH, true, module::toggle);
    }

    private void renderThemeSettingsView(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bodyX,
            int bodyY,
            int bodyW,
            FireClient fc,
            LanguageManager lang
    ) {
        ThemeManager tm = fc.getThemeManager();
        int innerX = bodyX + contentPad;
        int innerW = Math.max(120, bodyW - contentPad * 2 - 11);
        int curY = bodyY + contentPad - (int) Math.round(scrollOffset);

        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.theme.heading"), innerX, curY, FireTheme.textPrimary());
        curY += 12;
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.theme.desc"), innerW),
                innerX, curY, FireTheme.textSecondary());
        curY += 16;

        // 1. Dark / Light Mode toggle
        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.theme.mode"),
                lang.tr(tm.getMode().getTranslationKey()),
                !tm.isDarkMode(),
                tm::toggleMode);
        curY += 7;

        // 2. Primary Accent Color Swatches
        int swatchRowH = 48;
        FireTheme.drawPanel(context, innerX, curY, innerW, swatchRowH, FireTheme.bgCard(), FireTheme.border());
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.theme.accent_color"), innerX + 10, curY + 7, FireTheme.textPrimary());

        int swSize = 18;
        int swGap = 6;
        int swX = innerX + 10;
        int swY = curY + 23;
        int activeAccent = tm.getAccentArgb();
        for (int preset : ThemeManager.ACCENT_PRESETS) {
            if (swX + swSize > innerX + innerW - 8) {
                break;
            }
            boolean selected = preset == activeAccent;
            context.fill(swX, swY, swX + swSize, swY + swSize, preset);
            context.drawBorder(swX, swY, swSize, swSize, selected ? FireTheme.textPrimary() : FireTheme.border());
            if (selected) {
                context.drawBorder(swX - 1, swY - 1, swSize + 2, swSize + 2, FireTheme.textPrimary());
            }
            final int chosen = preset;
            addZone(swX, swY, swSize, swSize, true, () -> tm.setAccentRgb(chosen));
            swX += swSize + swGap;
        }
        curY += swatchRowH + 7;

        // 3. Panel Transparency / Opacity Slider
        int opRowH = 36;
        FireTheme.drawPanel(context, innerX, curY, innerW, opRowH, FireTheme.bgCard(), FireTheme.border());
        String opVal = Math.round(tm.getPanelOpacity() * 100.0f) + "%";
        int valW = this.textRenderer.getWidth(opVal);
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.theme.opacity"), innerX + 10, curY + 6, FireTheme.textPrimary());
        context.drawTextWithShadow(this.textRenderer, opVal, innerX + innerW - valW - 10, curY + 6, FireTheme.accentBright());

        int sliderX = innerX + 10;
        int sliderY = curY + 22;
        int sliderW = Math.max(40, innerW - 20);
        double opNorm = (tm.getPanelOpacity() - 0.40) / 0.60;
        drawSliderTrack(context, sliderX, sliderY, sliderW, 6, opNorm, FireTheme.accentBright());
        addClickZone(sliderX - 4, sliderY - 5, sliderW + 8, 16, true, (clickX, clickY) -> {
            draggingThemeOpacity = true;
            draggingNumberSetting = null;
            draggingColorSetting = null;
            draggingScrollbar = false;
            draggingSliderX = sliderX;
            draggingSliderW = sliderW;
            double n = Math.max(0.0, Math.min(1.0, (clickX - sliderX) / (double) sliderW));
            tm.setPanelOpacity((float) (0.40 + n * 0.60));
        });
        curY += opRowH + 7;

        // 4. Corner & Border Style
        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.theme.corner_style"),
                lang.tr(tm.getCornerStyle().getTranslationKey()),
                false,
                tm::cycleCornerStyle);
        curY += 7;

        // 5. Reset Theme
        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.theme.reset"),
                lang.tr("fireclient.ui.reset_defaults"),
                false,
                tm::resetDefaults);
        curY += 14;

        // 6. Custom Title & Menu Background Manager Section
        BackgroundManager bm = fc.getBackgroundManager();
        if (bm != null) {
            boolean inViewport = isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH);
            context.fill(innerX, curY - 5, innerX + innerW, curY - 4, FireTheme.borderSubtle());
            context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.background.heading"), innerX, curY, FireTheme.FLAME_GOLD);
            curY += 12;
            context.drawTextWithShadow(this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.background.folder_hint", bm.getDisplayFolderPath()), innerW),
                    innerX, curY, FireTheme.textSecondary());
            curY += 15;

            // Reload button + current active label
            String activeBgName = bm.isDefaultSelected()
                    ? lang.tr("fireclient.background.default")
                    : bm.getSelectedBackground();
            curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                    lang.tr("fireclient.background.current", activeBgName),
                    lang.tr("fireclient.background.reload"),
                    false,
                    bm::reloadBackgrounds);
            curY += 7;

            // Dim Overlay Slider (0% - 80%)
            int dimRowH = 36;
            FireTheme.drawPanel(context, innerX, curY, innerW, dimRowH, FireTheme.bgCard(), FireTheme.border());
            String dimVal = bm.getDimPercent() + "%";
            int dimValW = this.textRenderer.getWidth(dimVal);
            context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.background.dim_overlay"), innerX + 10, curY + 6, FireTheme.textPrimary());
            context.drawTextWithShadow(this.textRenderer, dimVal, innerX + innerW - dimValW - 10, curY + 6, FireTheme.FLAME_GOLD);

            int dimSliderX = innerX + 10;
            int dimSliderY = curY + 22;
            int dimSliderW = Math.max(40, innerW - 20);
            double dimNorm = bm.getDimOpacity() / 0.80;
            drawSliderTrack(context, dimSliderX, dimSliderY, dimSliderW, 6, dimNorm, FireTheme.FLAME_BRIGHT);
            addClickZone(dimSliderX - 4, dimSliderY - 5, dimSliderW + 8, 16, true, (clickX, clickY) -> {
                draggingBgDim = true;
                draggingThemeOpacity = false;
                draggingNumberSetting = null;
                draggingColorSetting = null;
                draggingScrollbar = false;
                draggingSliderX = dimSliderX;
                draggingSliderW = dimSliderW;
                double n = Math.max(0.0, Math.min(1.0, (clickX - dimSliderX) / (double) dimSliderW));
                bm.setDimOpacity((float) (n * 0.80));
            });
            curY += dimRowH + 7;

            // Apply dimmed custom background to FireClientScreen toggle
            curY = renderSettingRowToggle(context, mouseX, mouseY, innerX, curY, innerW,
                    lang.tr("fireclient.background.apply_menu"),
                    bm.isApplyToMenuScreen(),
                    () -> bm.setApplyToMenuScreen(!bm.isApplyToMenuScreen()),
                    lang);
            curY += 7;

            // Background choice list: Default + all scanned image files
            List<String> files = bm.getAvailableBackgrounds();
            List<String> choices = new ArrayList<>(files.size() + 1);
            choices.add(BackgroundManager.DEFAULT_ID);
            choices.addAll(files);

            for (String choice : choices) {
                boolean isDef = BackgroundManager.DEFAULT_ID.equals(choice);
                boolean selected = isDef ? bm.isDefaultSelected() : choice.equalsIgnoreCase(bm.getSelectedBackground());
                int rowH = 26;
                FireTheme.drawPanel(context, innerX, curY, innerW, rowH,
                        selected ? FireTheme.accentSoftBg() : FireTheme.bgCard(),
                        selected ? FireTheme.FLAME_GOLD : FireTheme.border());

                String label = isDef ? lang.tr("fireclient.background.default") : choice;
                int btnW = 68;
                int btnX = innerX + innerW - btnW - 8;
                int btnY = curY + 4;
                int maxLabelW = Math.max(50, btnX - (innerX + 10) - 8);
                context.drawTextWithShadow(this.textRenderer,
                        this.textRenderer.trimToWidth(label, maxLabelW),
                        innerX + 10, curY + 9,
                        selected ? 0xFFFFFFFF : FireTheme.textPrimary());

                String btnLabel = lang.tr(selected ? "fireclient.profile.active" : "fireclient.background.select");
                if (selected) {
                    FireTheme.drawInfernalButton(context, btnX, btnY, btnW, 18, 0.5f, true, false, false);
                    context.drawCenteredTextWithShadow(this.textRenderer, btnLabel, btnX + btnW / 2, btnY + 5, 0xFFFFFFFF);
                } else {
                    drawActionPill(context, mouseX, mouseY, btnX, btnY, btnW, 18, btnLabel, false, inViewport);
                    final String targetChoice = choice;
                    addZone(btnX, btnY, btnW, 18, true, () -> bm.setSelectedBackground(targetChoice));
                }
                curY += rowH + 5;
            }

            if (files.isEmpty()) {
                context.drawTextWithShadow(this.textRenderer,
                        this.textRenderer.trimToWidth(lang.tr("fireclient.background.empty"), innerW),
                        innerX + 2, curY + 2, FireTheme.textMuted());
                curY += 14;
            }
        }

        curY += contentPad + 6;
        contentTotalHeight = Math.max(0, curY - (bodyY - (int) Math.round(scrollOffset)));
    }

    private void renderProfilesView(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bodyX,
            int bodyY,
            int bodyW,
            FireClient fc,
            LanguageManager lang
    ) {
        ProfileManager pm = fc.getProfileManager();
        boolean inViewport = isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH);
        int innerX = bodyX + contentPad;
        int innerW = Math.max(120, bodyW - contentPad * 2 - 11);
        int curY = bodyY + contentPad - (int) Math.round(scrollOffset);

        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.profile.heading"), innerX, curY, FireTheme.textPrimary());
        curY += 12;
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.profile.desc"), innerW),
                innerX, curY, FireTheme.textSecondary());
        curY += 15;

        String statusKey = pm.getLastStatusMessageKey();
        if (!statusKey.isEmpty()) {
            FireTheme.drawPanel(context, innerX, curY, innerW, 20, FireTheme.accentSoftBg(), FireTheme.accentBright());
            context.drawCenteredTextWithShadow(this.textRenderer, lang.tr(statusKey), innerX + innerW / 2, curY + 6, FireTheme.textPrimary());
            curY += 26;
        }

        // Create New Profile Row + Input
        int createH = 30;
        FireTheme.drawPanel(context, innerX, curY, innerW, createH, FireTheme.bgCard(), FireTheme.border());
        int createBtnW = Math.min(92, Math.max(66, this.textRenderer.getWidth(lang.tr("fireclient.profile.create")) + 14));
        int inputW = Math.max(60, innerW - createBtnW - 22);
        int inputX = innerX + 8;
        int inputY = curY + 6;
        FireTheme.drawPanel(context, inputX, inputY, inputW, 18, FireTheme.bgInput(),
                profileInputFocused ? FireTheme.accentBright() : FireTheme.border());
        boolean caret = profileInputFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
        String inputText = newProfileInput.isEmpty() && !profileInputFocused
                ? lang.tr("fireclient.profile.name_placeholder")
                : (newProfileInput + (caret ? "_" : ""));
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(inputText, inputW - 10),
                inputX + 5, inputY + 5,
                newProfileInput.isEmpty() && !profileInputFocused ? FireTheme.textMuted() : FireTheme.textPrimary());
        addZone(inputX, inputY, inputW, 18, true, () -> {
            profileInputFocused = true;
            searchFocused = false;
        });

        int createBtnX = inputX + inputW + 6;
        drawActionPill(context, mouseX, mouseY, createBtnX, inputY, createBtnW, 18, lang.tr("fireclient.profile.create"), true, inViewport);
        addZone(createBtnX, inputY, createBtnW, 18, true, () -> {
            pm.createCustomProfile(fc, newProfileInput);
            newProfileInput = "";
            profileInputFocused = false;
        });
        curY += createH + 7;

        // Import / Export / Save Active toolbar
        int toolH = 26;
        int thirdW = (innerW - 10) / 3;
        drawActionPill(context, mouseX, mouseY, innerX, curY, thirdW, toolH - 6, lang.tr("fireclient.profile.save"), false, inViewport);
        addZone(innerX, curY, thirdW, toolH - 6, true, () -> pm.saveCurrentProfile(fc));

        drawActionPill(context, mouseX, mouseY, innerX + thirdW + 5, curY, thirdW, toolH - 6, lang.tr("fireclient.profile.export"), false, inViewport);
        addZone(innerX + thirdW + 5, curY, thirdW, toolH - 6, true, () -> pm.exportActiveToClipboard(fc));

        int lastW = innerW - (thirdW + 5) * 2;
        drawActionPill(context, mouseX, mouseY, innerX + (thirdW + 5) * 2, curY, lastW, toolH - 6, lang.tr("fireclient.profile.import"), false, inViewport);
        addZone(innerX + (thirdW + 5) * 2, curY, lastW, toolH - 6, true, () -> pm.importFromClipboard(fc));
        curY += toolH + 4;

        // Profile list cards
        List<String> profiles = pm.listProfiles();
        String active = pm.getActiveProfile();
        for (String name : profiles) {
            boolean isCurrent = name.equalsIgnoreCase(active);
            boolean builtIn = pm.isBuiltIn(name);
            int rowH = 28;
            FireTheme.drawPanel(context, innerX, curY, innerW, rowH,
                    isCurrent ? FireTheme.accentSoftBg() : FireTheme.bgCard(),
                    isCurrent ? FireTheme.accentBright() : FireTheme.border());

            String display = builtIn ? lang.tr("fireclient.profile.preset." + name.toLowerCase(Locale.ROOT)) : name;
            context.drawTextWithShadow(this.textRenderer, display, innerX + 10, curY + 10, FireTheme.textPrimary());

            int btnY = curY + 5;
            int rightCursor = innerX + innerW - 8;

            if (!builtIn) {
                int delW = 48;
                rightCursor -= delW;
                drawActionPill(context, mouseX, mouseY, rightCursor, btnY, delW, 18, lang.tr("fireclient.profile.delete"), false, inViewport);
                addZone(rightCursor, btnY, delW, 18, true, () -> pm.deleteProfile(fc, name));
                rightCursor -= 5;
            }

            int useW = 62;
            rightCursor -= useW;
            String useLabel = isCurrent ? lang.tr("fireclient.profile.active") : lang.tr("fireclient.profile.load");
            if (isCurrent) {
                FireTheme.drawPanel(context, rightCursor, btnY, useW, 18, FireTheme.ENABLED_BG, FireTheme.ENABLED_BORDER);
                context.drawCenteredTextWithShadow(this.textRenderer, useLabel, rightCursor + useW / 2, btnY + 5, 0xFFFFFFFF);
            } else {
                drawActionPill(context, mouseX, mouseY, rightCursor, btnY, useW, 18, useLabel, false, inViewport);
                addZone(rightCursor, btnY, useW, 18, true, () -> pm.switchProfile(fc, name));
            }
            curY += rowH + 6;
        }

        curY += contentPad + 6;
        contentTotalHeight = Math.max(0, curY - (bodyY - (int) Math.round(scrollOffset)));
    }

    private void renderClientSettingsView(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bodyX,
            int bodyY,
            int bodyW,
            FireClient fc,
            LanguageManager lang
    ) {
        int innerX = bodyX + contentPad;
        int innerW = Math.max(120, bodyW - contentPad * 2 - 11);
        int curY = bodyY + contentPad - (int) Math.round(scrollOffset);

        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.ui.client_settings"), innerW),
                innerX, curY, FireTheme.textPrimary());
        curY += 12;
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.ui.client_settings_desc"), innerW),
                innerX, curY, FireTheme.textSecondary());
        curY += 16;

        curY = renderSettingRowToggle(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.ui.custom_title_screen"),
                fc.isCustomTitleScreenEnabled(),
                () -> fc.setCustomTitleScreenEnabled(!fc.isCustomTitleScreenEnabled()),
                lang);
        curY += 7;

        curY = renderSettingRowToggle(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.ui.custom_splash_screen"),
                fc.isCustomSplashScreenEnabled(),
                () -> fc.setCustomSplashScreenEnabled(!fc.isCustomSplashScreenEnabled()),
                lang);
        curY += 7;

        curY = renderSettingRowToggle(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.ui.styled_vanilla_menus"),
                fc.isStyledVanillaMenusEnabled(),
                () -> fc.setStyledVanillaMenusEnabled(!fc.isStyledVanillaMenusEnabled()),
                lang);
        curY += 7;

        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.ui.default_menu_view"),
                lang.tr(fc.getDefaultMenuView().getTranslationKey()),
                false,
                () -> fc.setDefaultMenuView(fc.getDefaultMenuView().next()));
        curY += 7;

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
        curY += 7;

        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.lang.switcher", "").trim(),
                lang.getModeLabel(),
                false,
                () -> {
                    fc.getLanguageManager().cycleMode();
                    fc.saveConfig();
                });
        curY += 7;

        curY = renderSettingRowAction(context, mouseX, mouseY, innerX, curY, innerW,
                lang.tr("fireclient.tab.hud"),
                lang.tr("fireclient.ui.reset_hud"),
                false,
                () -> fc.getModuleManager().resetAllHudPositions());

        curY += contentPad + 6;
        contentTotalHeight = Math.max(0, curY - (bodyY - (int) Math.round(scrollOffset)));
    }

    private void renderModuleSettingsView(
            DrawContext context,
            int mouseX,
            int mouseY,
            int bodyX,
            int bodyY,
            int bodyW,
            Module module,
            LanguageManager lang
    ) {
        boolean inViewport = isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH);
        int innerX = bodyX + contentPad;
        int innerW = Math.max(120, bodyW - contentPad * 2 - 11);
        int curY = bodyY + contentPad - (int) Math.round(scrollOffset);

        int topH = 19;
        String backLabel = lang.tr("fireclient.ui.back");
        int backW = Math.min(innerW / 2, Math.max(70, this.textRenderer.getWidth(backLabel) + 14));
        int toggleW = 58;

        boolean isListening = listeningModule == module;
        String keyLabel = isListening
                ? lang.tr("fireclient.ui.listening")
                : lang.tr("fireclient.ui.key_format", module.getKeybind().getDisplayName(lang));
        int keyW = Math.max(66, this.textRenderer.getWidth(keyLabel) + 12);

        String resetLabel = lang.tr("fireclient.ui.reset_defaults");
        int resetW = Math.max(60, this.textRenderer.getWidth(resetLabel) + 12);

        boolean wrapTopRow = (backW + resetW + keyW + toggleW + 18) > innerW;

        drawActionPill(context, mouseX, mouseY, innerX, curY, backW, topH, backLabel, false, inViewport);
        addZone(innerX, curY, backW, topH, true, () -> {
            activeSettingsModule = null;
            listeningModule = null;
            focusedStringSetting = null;
            scrollOffset = 0.0;
        });

        int toggleX = innerX + innerW - toggleW;
        drawEnabledTogglePill(context, mouseX, mouseY, toggleX, curY, toggleW, topH, module.isEnabled(), lang, inViewport);
        addZone(toggleX, curY, toggleW, topH, true, module::toggle);

        if (!wrapTopRow) {
            int keyX = toggleX - keyW - 5;
            drawActionPill(context, mouseX, mouseY, keyX, curY, keyW, topH, keyLabel, isListening, inViewport);
            addZone(keyX, curY, keyW, topH, true, () -> {
                listeningMenuKeybind = false;
                listeningModule = module;
            });

            int resetX = keyX - resetW - 5;
            drawActionPill(context, mouseX, mouseY, resetX, curY, resetW, topH, resetLabel, false, inViewport);
            addZone(resetX, curY, resetW, topH, true, module::resetSettings);
            curY += topH + 8;
        } else {
            curY += topH + 5;
            int halfW = (innerW - 5) / 2;
            drawActionPill(context, mouseX, mouseY, innerX, curY, halfW, topH, resetLabel, false, inViewport);
            addZone(innerX, curY, halfW, topH, true, module::resetSettings);

            drawActionPill(context, mouseX, mouseY, innerX + halfW + 5, curY, innerW - halfW - 5, topH, keyLabel, isListening, inViewport);
            addZone(innerX + halfW + 5, curY, innerW - halfW - 5, topH, true, () -> {
                listeningMenuKeybind = false;
                listeningModule = module;
            });
            curY += topH + 8;
        }

        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr(module.getNameKey()), innerW),
                innerX, curY, FireTheme.textPrimary());
        curY += 12;
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr(module.getDescriptionKey()), innerW),
                innerX, curY, FireTheme.textSecondary());
        curY += 15;

        if (module instanceof CrosshairModule crosshair) {
            int previewH = 90;
            FireTheme.drawPanel(context, innerX, curY, innerW, previewH, FireTheme.bgCard(), FireTheme.border());

            int boxW = Math.min(136, Math.max(76, innerW / 2 - 16));
            int boxH = 72;
            int boxX = innerX + innerW - boxW - 9;
            int boxY = curY + 9;
            int leftMaxW = Math.max(68, boxX - (innerX + 10) - 8);

            context.drawTextWithShadow(this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.ui.preview"), leftMaxW),
                    innerX + 10, curY + 10, FireTheme.textPrimary());

            String targetToggleLabel = lang.tr("fireclient.ui.preview_target");
            int ptW = Math.min(leftMaxW, Math.max(72, this.textRenderer.getWidth(targetToggleLabel) + 14));
            int ptX = innerX + 10;
            int ptY = curY + 26;
            drawActionPill(context, mouseX, mouseY, ptX, ptY, ptW, 18, targetToggleLabel, previewTargetColor, inViewport);
            addZone(ptX, ptY, ptW, 18, true, () -> previewTargetColor = !previewTargetColor);

            // Launch Lunar-style 15x15 Custom Crosshair Pixel Editor
            String editorLabel = lang.tr("fireclient.crosshair_editor.open_button");
            int edW = Math.min(leftMaxW, Math.max(92, this.textRenderer.getWidth(editorLabel) + 16));
            int edX = innerX + 10;
            int edY = curY + 50;
            boolean edHov = inViewport && isInside(mouseX, mouseY, edX, edY, edW, 20);
            FireTheme.drawInfernalButton(context, edX, edY, edW, 20, edHov ? 1.0f : 0.0f, true, false, false);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(editorLabel, Math.max(24, edW - 8)),
                    edX + edW / 2,
                    edY + 6,
                    0xFFFFFFFF
            );
            addZone(edX, edY, edW, 20, true, () -> {
                if (this.client != null) {
                    this.client.setScreen(new CrosshairEditorScreen(this, crosshair));
                }
            });

            context.fill(boxX, boxY, boxX + boxW / 2, boxY + boxH, 0xFF394352);
            context.fill(boxX + boxW / 2, boxY, boxX + boxW, boxY + boxH, 0xFF140808);
            context.drawBorder(boxX, boxY, boxW, boxH, FireTheme.border());

            int argb = previewTargetColor ? crosshair.getTargetColorArgb() : crosshair.getNormalColorArgb();
            crosshair.renderAt(context, boxX + boxW / 2, boxY + boxH / 2, argb);

            curY += previewH + 8;
        }

        if (module instanceof AutoLoginModule autoLogin) {
            int cardH = 82;
            FireTheme.drawPanel(context, innerX, curY, innerW, cardH, FireTheme.bgCard(), FireTheme.border());

            int savedCount = autoLogin.getStorage().getEntryCount();
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.autologin.saved_summary", savedCount), innerW - 20),
                    innerX + 10,
                    curY + 9,
                    FireTheme.FLAME_GOLD
            );
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.autologin.settings_hint"), innerW - 20),
                    innerX + 10,
                    curY + 23,
                    FireTheme.textSecondary()
            );
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.autologin.keybind_hint"), innerW - 20),
                    innerX + 10,
                    curY + 35,
                    FireTheme.textMuted()
            );

            String openLabel = lang.tr("fireclient.autologin.open_manager");
            int btnW = Math.min(innerW - 20, Math.max(120, this.textRenderer.getWidth(openLabel) + 24));
            int btnH = 22;
            int btnX = innerX + 10;
            int btnY = curY + cardH - btnH - 10;
            boolean btnHov = inViewport && isInside(mouseX, mouseY, btnX, btnY, btnW, btnH);
            FireTheme.drawInfernalButton(context, btnX, btnY, btnW, btnH, btnHov ? 1.0f : 0.0f, true, false, false);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(openLabel, Math.max(24, btnW - 8)),
                    btnX + btnW / 2,
                    btnY + 7,
                    0xFFFFFFFF
            );
            addZone(btnX, btnY, btnW, btnH, true, () -> {
                if (this.client != null) {
                    this.client.setScreen(new AutoLoginScreen(this, autoLogin));
                }
            });

            curY += cardH + 8;
        }

        if (module instanceof WaypointsModule waypointsMod) {
            int cardH = 68;
            FireTheme.drawPanel(context, innerX, curY, innerW, cardH, FireTheme.bgCard(), FireTheme.border());

            int wpCount = waypointsMod.getStorage().getTotalCount();
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.waypoints.saved_summary", wpCount), innerW - 20),
                    innerX + 10,
                    curY + 9,
                    FireTheme.FLAME_GOLD
            );
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.waypoints.settings_hint"), innerW - 20),
                    innerX + 10,
                    curY + 23,
                    FireTheme.textSecondary()
            );

            String openLabel = lang.tr("fireclient.waypoints.open_manager");
            int btnW = Math.min(innerW - 20, Math.max(120, this.textRenderer.getWidth(openLabel) + 24));
            int btnH = 22;
            int btnX = innerX + 10;
            int btnY = curY + cardH - btnH - 8;
            boolean btnHov = inViewport && isInside(mouseX, mouseY, btnX, btnY, btnW, btnH);
            FireTheme.drawInfernalButton(context, btnX, btnY, btnW, btnH, btnHov ? 1.0f : 0.0f, true, false, false);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(openLabel, Math.max(24, btnW - 8)),
                    btnX + btnW / 2,
                    btnY + 7,
                    0xFFFFFFFF
            );
            addZone(btnX, btnY, btnW, btnH, true, () -> {
                if (this.client != null) {
                    this.client.setScreen(new WaypointsScreen(this, waypointsMod));
                }
            });

            curY += cardH + 8;
        }

        if (module instanceof AutoTextModule autoTextMod) {
            int cardH = 68;
            FireTheme.drawPanel(context, innerX, curY, innerW, cardH, FireTheme.bgCard(), FireTheme.border());

            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(
                            lang.tr("fireclient.autotext.saved_summary", autoTextMod.getMacroCount(), AutoTextModule.MAX_MACROS),
                            innerW - 20
                    ),
                    innerX + 10,
                    curY + 9,
                    FireTheme.FLAME_GOLD
            );
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.autotext.settings_hint"), innerW - 20),
                    innerX + 10,
                    curY + 23,
                    FireTheme.textSecondary()
            );

            String openLabel = lang.tr("fireclient.autotext.open_manager");
            int btnW = Math.min(innerW - 20, Math.max(120, this.textRenderer.getWidth(openLabel) + 24));
            int btnH = 22;
            int btnX = innerX + 10;
            int btnY = curY + cardH - btnH - 8;
            boolean btnHov = inViewport && isInside(mouseX, mouseY, btnX, btnY, btnW, btnH);
            FireTheme.drawInfernalButton(context, btnX, btnY, btnW, btnH, btnHov ? 1.0f : 0.0f, true, false, false);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(openLabel, Math.max(24, btnW - 8)),
                    btnX + btnW / 2,
                    btnY + 7,
                    0xFFFFFFFF
            );
            addZone(btnX, btnY, btnW, btnH, true, () -> {
                if (this.client != null) {
                    this.client.setScreen(new AutoTextScreen(this, autoTextMod));
                }
            });

            curY += cardH + 8;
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
            } else if (setting instanceof StringSetting strSetting) {
                curY = renderStringSetting(context, mouseX, mouseY, innerX, curY, innerW, strSetting, lang);
            }
            curY += 7;
        }

        curY += contentPad + 6;
        contentTotalHeight = Math.max(0, curY - (bodyY - (int) Math.round(scrollOffset)));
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
        boolean inViewport = isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH);
        int rowH = 28;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.bgCard(), FireTheme.border());

        int toggleW = 60;
        int toggleH = 18;
        int toggleX = x + w - toggleW - 8;
        int toggleY = y + 5;
        int maxLabelW = Math.max(40, toggleX - (x + 10) - 8);
        context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(label, maxLabelW),
                x + 10, y + 10, FireTheme.textPrimary());

        drawEnabledTogglePill(context, mouseX, mouseY, toggleX, toggleY, toggleW, toggleH, enabled, lang, inViewport);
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
        boolean inViewport = isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH);
        int rowH = 28;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.bgCard(), FireTheme.border());

        int btnW = Math.min(w / 2, Math.max(74, this.textRenderer.getWidth(buttonText) + 16));
        int btnH = 18;
        int btnX = x + w - btnW - 8;
        int btnY = y + 5;
        int maxLabelW = Math.max(40, btnX - (x + 10) - 8);
        context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(label, maxLabelW),
                x + 10, y + 10, FireTheme.textPrimary());

        drawActionPill(context, mouseX, mouseY, btnX, btnY, btnW, btnH, buttonText, highlighted, inViewport);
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
        int rowH = 36;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.bgCard(), FireTheme.border());

        String label = lang.tr(setting.getNameKey());
        String valueStr = setting.getFormattedValue();
        int valW = this.textRenderer.getWidth(valueStr);
        int maxLabelW = Math.max(40, w - valW - 28);
        context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(label, maxLabelW),
                x + 10, y + 6, FireTheme.textPrimary());
        context.drawTextWithShadow(this.textRenderer, valueStr, x + w - valW - 10, y + 6, FireTheme.accentBright());

        int sliderX = x + 10;
        int sliderY = y + 22;
        int sliderW = Math.max(40, w - 20);
        int sliderH = 6;

        drawSliderTrack(context, sliderX, sliderY, sliderW, sliderH, setting.getNormalized(), FireTheme.accentBright());
        addClickZone(sliderX - 4, sliderY - 5, sliderW + 8, sliderH + 10, true, (clickX, clickY) -> {
            draggingNumberSetting = setting;
            draggingColorSetting = null;
            draggingThemeOpacity = false;
            draggingScrollbar = false;
            draggingSliderX = sliderX;
            draggingSliderW = sliderW;
            setting.setFromNormalized((clickX - sliderX) / (double) sliderW);
        });

        return y + rowH;
    }

    private int renderStringSetting(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            StringSetting setting,
            LanguageManager lang
    ) {
        boolean inViewport = isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH);
        int rowH = 30;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.bgCard(), FireTheme.border());

        int inputW = Math.min(200, Math.max(100, w / 2 - 12));
        int inputH = 18;
        int inputX = x + w - inputW - 8;
        int inputY = y + 6;
        int maxLabelW = Math.max(40, inputX - (x + 10) - 8);
        context.drawTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr(setting.getNameKey()), maxLabelW),
                x + 10,
                y + 11,
                FireTheme.textPrimary()
        );

        boolean focused = focusedStringSetting == setting;
        boolean hovered = inViewport && isInside(mouseX, mouseY, inputX, inputY, inputW, inputH);
        int boxBg = FireTheme.isDark() ? 0xE6110606 : 0xF2F7EDE6;
        int boxBorder = focused
                ? FireTheme.FLAME_GOLD
                : (hovered ? FireTheme.accentBright() : FireTheme.border());
        context.fill(inputX, inputY, inputX + inputW, inputY + inputH, boxBg);
        context.drawBorder(inputX, inputY, inputW, inputH, boxBorder);

        String value = setting.getString();
        boolean blink = focused && ((System.currentTimeMillis() / 480L) % 2L == 0L);
        String display = value + (blink ? "_" : "");
        if (display.isEmpty()) {
            String hint = setting.getDefaultValue() != null ? setting.getDefaultValue() : "";
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(hint, Math.max(16, inputW - 10)),
                    inputX + 5,
                    inputY + 5,
                    FireTheme.textMuted()
            );
        } else {
            String trimmed = this.textRenderer.trimToWidth(display, Math.max(16, inputW - 10), true);
            context.drawTextWithShadow(
                    this.textRenderer,
                    trimmed,
                    inputX + 5,
                    inputY + 5,
                    focused ? 0xFFFFFFFF : FireTheme.textPrimary()
            );
        }

        addZone(inputX, inputY, inputW, inputH, true, () -> {
            focusedStringSetting = setting;
            searchFocused = false;
            profileInputFocused = false;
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
        int rowH = 94;
        FireTheme.drawPanel(context, x, y, w, rowH, FireTheme.bgCard(), FireTheme.border());

        int swatchW = 24;
        int swatchH = 11;
        int swatchX = x + w - swatchW - 10;
        int swatchY = y + 6;
        context.fill(swatchX, swatchY, swatchX + swatchW, swatchY + swatchH, 0xFF202028);
        context.fill(swatchX, swatchY, swatchX + swatchW, swatchY + swatchH, setting.getArgb());
        context.drawBorder(swatchX, swatchY, swatchW, swatchH, FireTheme.border());

        String hexText = setting.getHexString() + " (" + setting.getAlpha() + ")";
        int hexW = this.textRenderer.getWidth(hexText);
        int hexX = swatchX - hexW - 6;
        if (w >= 260) {
            context.drawTextWithShadow(this.textRenderer, hexText, hexX, y + 8, FireTheme.textSecondary());
        }

        int maxLabelW = Math.max(40, (w >= 260 ? hexX : swatchX) - (x + 10) - 6);
        context.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr(setting.getNameKey()), maxLabelW),
                x + 10, y + 8, FireTheme.textPrimary());

        String[] channelLabels = {
                lang.tr("fireclient.ui.color_r"),
                lang.tr("fireclient.ui.color_g"),
                lang.tr("fireclient.ui.color_b"),
                lang.tr("fireclient.ui.color_a")
        };
        int[] channelValues = {setting.getRed(), setting.getGreen(), setting.getBlue(), setting.getAlpha()};
        int[] channelColors = {0xFFE84545, 0xFF3ECF6E, 0xFF4C8DFF, 0xFFE6E6EE};

        int labelColW = 26;
        int sliderX = x + 10 + labelColW;
        int sliderW = Math.max(44, w - labelColW - 46);
        for (int ch = 0; ch < 4; ch++) {
            int sy = y + 25 + ch * 16;
            context.drawTextWithShadow(this.textRenderer,
                    this.textRenderer.trimToWidth(channelLabels[ch], labelColW - 2),
                    x + 10, sy, FireTheme.textSecondary());
            drawSliderTrack(context, sliderX, sy + 2, sliderW, 5, channelValues[ch] / 255.0, channelColors[ch]);

            String numText = Integer.toString(channelValues[ch]);
            context.drawTextWithShadow(this.textRenderer, numText, sliderX + sliderW + 6, sy, FireTheme.textPrimary());

            final int channelIndex = ch;
            addClickZone(sliderX - 4, sy - 3, sliderW + 8, 12, true, (clickX, clickY) -> {
                draggingNumberSetting = null;
                draggingThemeOpacity = false;
                draggingScrollbar = false;
                draggingColorSetting = setting;
                draggingColorChannel = channelIndex;
                draggingSliderX = sliderX;
                draggingSliderW = sliderW;
                applyColorDrag(clickX);
            });
        }

        return y + rowH;
    }

    private void drawSliderTrack(DrawContext context, int x, int y, int w, int h, double normalized, int fillColor) {
        double clamped = Math.max(0.0, Math.min(1.0, normalized));
        context.fill(x, y, x + w, y + h, FireTheme.isDark() ? 0xFF120606 : 0xFFE5D1C3);
        context.drawBorder(x, y, w, h, FireTheme.border());

        int filledW = (int) Math.round(w * clamped);
        if (filledW > 0) {
            FireTheme.drawHorizontalGradient(context, x, y, filledW, h, FireTheme.darken(fillColor, 0.72f), fillColor);
        }

        int knobX = x + filledW;
        context.fill(knobX - 2, y - 2, knobX + 3, y + h + 2, FireTheme.FLAME_GOLD);
        context.drawBorder(knobX - 2, y - 2, 5, h + 4, 0xFF6B1406);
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
            LanguageManager lang,
            boolean allowHover
    ) {
        boolean hovered = allowHover && isInside(mouseX, mouseY, x, y, w, h);
        FireTheme.drawInfernalButton(context, x, y, w, h, hovered ? 1.0f : 0.0f, enabled, false, false);

        String label = this.textRenderer.trimToWidth(lang.tr(enabled ? "fireclient.ui.on" : "fireclient.ui.off"), Math.max(20, w - 6));
        int textColor = enabled ? 0xFFFFFFFF : FireTheme.textSecondary();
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
            boolean highlighted,
            boolean allowHover
    ) {
        boolean hovered = allowHover && isInside(mouseX, mouseY, x, y, w, h);
        FireTheme.drawInfernalButton(context, x, y, w, h, hovered ? 1.0f : 0.0f, highlighted, false, false);

        String trimmed = this.textRenderer.trimToWidth(text, Math.max(16, w - 8));
        int textColor = highlighted ? 0xFFFFFFFF : FireTheme.textPrimary();
        context.drawCenteredTextWithShadow(this.textRenderer, trimmed, x + w / 2, y + (h - this.textRenderer.fontHeight) / 2 + 1, textColor);
    }

    private void addZone(int x, int y, int w, int h, boolean clippedToBody, Runnable action) {
        clickZones.add(new ClickZone(x, y, w, h, clippedToBody, (mx, my) -> action.run()));
    }

    private void addClickZone(int x, int y, int w, int h, boolean clippedToBody, BiConsumer<Double, Double> action) {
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

    private void updateScrollFromThumbTop(double desiredThumbTopY) {
        if (lastMaxScroll <= 0 || scrollbarTrackH <= scrollbarThumbH) {
            scrollOffset = 0.0;
            return;
        }
        double travel = scrollbarTrackH - scrollbarThumbH;
        double ratio = Math.max(0.0, Math.min(1.0, (desiredThumbTopY - scrollbarTrackY) / travel));
        scrollOffset = ratio * lastMaxScroll;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (!LicenseManager.isAuthorized()) {
            return super.charTyped(chr, modifiers);
        }
        if (searchFocused && !isListeningForKeybind() && activeTab == NavTab.MODS && activeSettingsModule == null) {
            if (!Character.isISOControl(chr) && searchQuery.length() < 32) {
                searchQuery += chr;
                scrollOffset = 0.0;
                return true;
            }
        }
        if (profileInputFocused && !isListeningForKeybind() && activeTab == NavTab.PROFILES) {
            if ((Character.isLetterOrDigit(chr) || chr == '_' || chr == '-') && newProfileInput.length() < 20) {
                newProfileInput += chr;
                return true;
            }
        }
        if (focusedStringSetting != null && !isListeningForKeybind() && activeTab == NavTab.MODS && activeSettingsModule != null) {
            if (!Character.isISOControl(chr)) {
                String current = focusedStringSetting.getString();
                if (current.length() < focusedStringSetting.getMaxLength()) {
                    focusedStringSetting.setValue(current + chr);
                }
                return true;
            }
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!LicenseManager.isAuthorized()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                close();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (isListeningForKeybind()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
                assignListenedKeybind(Keybind.none());
            } else {
                assignListenedKeybind(Keybind.ofKey(keyCode));
            }
            return true;
        }
        if (profileInputFocused && activeTab == NavTab.PROFILES) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !newProfileInput.isEmpty()) {
                newProfileInput = newProfileInput.substring(0, newProfileInput.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER) {
                FireClient fc = FireClient.getInstance();
                if (fc != null && fc.getProfileManager() != null) {
                    fc.getProfileManager().createCustomProfile(fc, newProfileInput);
                    newProfileInput = "";
                }
                profileInputFocused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                profileInputFocused = false;
                return true;
            }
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
        if (focusedStringSetting != null && activeTab == NavTab.MODS && activeSettingsModule != null) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                String current = focusedStringSetting.getString();
                if (!current.isEmpty()) {
                    focusedStringSetting.setValue(current.substring(0, current.length() - 1));
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                focusedStringSetting = null;
                return true;
            }
        }
        if (!searchFocused && !profileInputFocused && focusedStringSetting == null && lastMaxScroll > 0) {
            if (keyCode == GLFW.GLFW_KEY_DOWN) {
                scrollOffset = Math.min(lastMaxScroll, scrollOffset + 28.0);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_UP) {
                scrollOffset = Math.max(0.0, scrollOffset - 28.0);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
                scrollOffset = Math.min(lastMaxScroll, scrollOffset + Math.max(60, scrollAreaH - 24));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_PAGE_UP) {
                scrollOffset = Math.max(0.0, scrollOffset - Math.max(60, scrollAreaH - 24));
                return true;
            }
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (activeSettingsModule != null) {
                activeSettingsModule = null;
                focusedStringSetting = null;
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
        if (!LicenseManager.isAuthorized()) {
            if (super.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                for (int i = clickZones.size() - 1; i >= 0; i--) {
                    ClickZone zone = clickZones.get(i);
                    if (isInside(mouseX, mouseY, zone.x, zone.y, zone.w, zone.h)) {
                        zone.action.accept(mouseX, mouseY);
                        playClickSound();
                        return true;
                    }
                }
            }
            return false;
        }
        if (isListeningForKeybind()) {
            assignListenedKeybind(Keybind.ofMouse(button));
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            searchFocused = false;
            profileInputFocused = false;
            focusedStringSetting = null;

            if (lastMaxScroll > 0 && scrollbarTrackH > 0
                    && isInside(mouseX, mouseY, scrollbarHitX, scrollbarTrackY, scrollbarHitW, scrollbarTrackH)) {
                draggingScrollbar = true;
                draggingNumberSetting = null;
                draggingColorSetting = null;
                draggingThemeOpacity = false;
                if (mouseY >= scrollbarThumbY && mouseY <= scrollbarThumbY + scrollbarThumbH) {
                    scrollbarGrabOffsetY = mouseY - scrollbarThumbY;
                } else {
                    scrollbarGrabOffsetY = scrollbarThumbH * 0.5;
                    updateScrollFromThumbTop(mouseY - scrollbarGrabOffsetY);
                }
                return true;
            }

            for (int i = clickZones.size() - 1; i >= 0; i--) {
                ClickZone zone = clickZones.get(i);
                if (zone.clippedToBody && !isInside(mouseX, mouseY, scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH)) {
                    continue;
                }
                if (isInside(mouseX, mouseY, zone.x, zone.y, zone.w, zone.h)) {
                    zone.action.accept(mouseX, mouseY);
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
            if (draggingScrollbar) {
                updateScrollFromThumbTop(mouseY - scrollbarGrabOffsetY);
                return true;
            }
            if (draggingThemeOpacity) {
                FireClient fc = FireClient.getInstance();
                if (fc != null && fc.getThemeManager() != null) {
                    double n = Math.max(0.0, Math.min(1.0, (mouseX - draggingSliderX) / (double) draggingSliderW));
                    fc.getThemeManager().setPanelOpacity((float) (0.40 + n * 0.60));
                }
                return true;
            }
            if (draggingBgDim) {
                FireClient fc = FireClient.getInstance();
                if (fc != null && fc.getBackgroundManager() != null) {
                    double n = Math.max(0.0, Math.min(1.0, (mouseX - draggingSliderX) / (double) draggingSliderW));
                    fc.getBackgroundManager().setDimOpacity((float) (n * 0.80));
                }
                return true;
            }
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
        draggingScrollbar = false;
        draggingThemeOpacity = false;
        draggingBgDim = false;
        draggingNumberSetting = null;
        draggingColorSetting = null;
        draggingColorChannel = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxScroll = Math.max(0, contentTotalHeight - scrollAreaH);
        this.lastMaxScroll = maxScroll;
        if (maxScroll > 0 && verticalAmount != 0.0) {
            scrollOffset = Math.max(0.0, Math.min(maxScroll, scrollOffset - verticalAmount * 26.0));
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
        if (this.client != null) {
            if (this.parent instanceof FireTitleScreen && !fc.isCustomTitleScreenEnabled()) {
                this.client.setScreen(new TitleScreen());
            } else {
                this.client.setScreen(this.parent);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private record ClickZone(int x, int y, int w, int h, boolean clippedToBody, BiConsumer<Double, Double> action) {
    }
}
