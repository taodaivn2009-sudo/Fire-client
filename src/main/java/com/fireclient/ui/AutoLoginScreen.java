package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.autologin.AutoLoginStorage;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.module.impl.AutoLoginModule;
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
 * Infernal Obsidian Server Credential Manager Screen for FireClient AutoLogin.
 *
 * - Displays saved server entries with normalized IP, "/<command>", masked "********",
 *   per-server Auto-Send toggle, Edit, and Delete actions.
 * - Supports Add / Edit with 3 clearly labeled inputs:
 *   1. Server IP (auto-filled from active multiplayer server when adding new)
 *   2. Custom login command (free input, defaults to "login", strips leading "/")
 *   3. Masked password input (never shown in plaintext or logged)
 * - Responsive across desktop and mobile/Zalith GUI scales with safe single-pass background rendering.
 */
public final class AutoLoginScreen extends Screen {

    private enum FocusField {
        NONE,
        SERVER_IP,
        COMMAND,
        PASSWORD
    }

    private final @Nullable Screen parent;
    private final AutoLoginModule module;
    private final List<ClickZone> clickZones = new ArrayList<>();

    private boolean backgroundRenderedThisFrame = false;

    private int modalX, modalY, modalW, modalH;
    private boolean stackedMode = false;
    private boolean mobileShowForm = false;

    // List scroll state
    private int listAreaX, listAreaY, listAreaW, listAreaH;
    private double scrollOffset = 0.0;
    private int contentTotalHeight = 0;
    private int lastMaxScroll = 0;
    private int scrollbarHitX, scrollbarHitW = 12, scrollbarTrackY, scrollbarTrackH, scrollbarThumbY, scrollbarThumbH;
    private boolean draggingScrollbar = false;
    private double scrollbarGrabOffsetY = 0.0;

    // Form state
    private @Nullable String editingKey = null;
    private String editingUsername = "";
    private String ipInput = "";
    private String commandInput = AutoLoginStorage.DEFAULT_COMMAND;
    private String passwordInput = "";
    private boolean autoSendInput = true;
    private FocusField focusedField = FocusField.NONE;

    private @Nullable String feedbackKey = null;
    private boolean feedbackIsError = false;
    private long feedbackUntilMs = 0L;

    public AutoLoginScreen(@Nullable Screen parent, AutoLoginModule module) {
        super(Text.literal("AutoLogin Manager"));
        this.parent = parent;
        this.module = module;
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();
        if (editingKey == null && ipInput.isEmpty()) {
            prefillNewForm();
        }
    }

    private void prefillNewForm() {
        this.editingKey = null;
        this.editingUsername = AutoLoginStorage.getCurrentAccountUsername();
        String currentIp = AutoLoginModule.getCurrentNormalizedServerIp(this.client);
        this.ipInput = currentIp != null ? currentIp : "";
        this.commandInput = AutoLoginStorage.DEFAULT_COMMAND;
        this.passwordInput = "";
        this.autoSendInput = true;
    }

    private void startEditing(AutoLoginStorage.AutoLoginEntry entry) {
        this.editingKey = entry.getKey();
        this.editingUsername = entry.getUsername();
        this.ipInput = entry.getServerAddress();
        this.commandInput = entry.getCommand();
        this.passwordInput = entry.getPassword();
        this.autoSendInput = entry.isAutoSend();
        this.focusedField = FocusField.PASSWORD;
        this.mobileShowForm = true;
        this.feedbackKey = null;
    }

    private void computeLayout() {
        int marginX = this.width < 420 ? 6 : 16;
        int marginY = this.height < 250 ? 6 : 14;
        this.modalW = Math.min(620, Math.max(240, this.width - marginX * 2));
        this.modalH = Math.min(360, Math.max(190, this.height - marginY * 2));
        this.modalX = (this.width - this.modalW) / 2;
        this.modalY = (this.height - this.modalH) / 2;
        this.stackedMode = this.modalW < 420;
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
        if (!LicenseManager.isModuleAllowed(module.getId())) {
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

            // Header bar
            int headerH = 28;
            int titleY = modalY + 10;
            FireTheme.drawEmblem(context, modalX + 18, modalY + 14, 6);
            String titleStr = lang.tr("fireclient.autologin.screen_title");
            int doneW = Math.max(58, this.textRenderer.getWidth(lang.tr("fireclient.autologin.back")) + 16);
            int doneX = modalX + modalW - doneW - 10;
            int doneY = modalY + 5;
            int titleMaxW = Math.max(60, doneX - (modalX + 30) - 8);
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(titleStr, titleMaxW),
                    modalX + 30,
                    titleY,
                    FireTheme.textPrimary()
            );

            boolean doneHov = isInside(mouseX, mouseY, doneX, doneY, doneW, 18);
            FireTheme.drawInfernalButton(context, doneX, doneY, doneW, 18, doneHov ? 1.0f : 0.0f, true, false, false);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    lang.tr("fireclient.autologin.back"),
                    doneX + doneW / 2,
                    doneY + 5,
                    FireTheme.textOnAccent()
            );
            addZone(doneX, doneY, doneW, 18, false, this::close);

            context.fill(modalX + 8, modalY + headerH, modalX + modalW - 8, modalY + headerH + 1, FireTheme.borderSubtle());

            int contentX = modalX + 10;
            int contentY = modalY + headerH + 8;
            int contentW = Math.max(120, modalW - 20);
            int footerH = 18;
            int contentH = Math.max(100, modalH - headerH - footerH - 14);

            if (stackedMode) {
                // Compact mobile/narrow switcher between List and Form
                int tabH = 18;
                int halfW = (contentW - 6) / 2;
                boolean listTabHov = isInside(mouseX, mouseY, contentX, contentY, halfW, tabH);
                FireTheme.drawInfernalButton(context, contentX, contentY, halfW, tabH, listTabHov ? 1.0f : 0.0f, !mobileShowForm, false, false);
                context.drawCenteredTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(lang.tr("fireclient.autologin.list_heading"), halfW - 6),
                        contentX + halfW / 2,
                        contentY + 5,
                        !mobileShowForm ? FireTheme.textOnAccent() : FireTheme.textPrimary()
                );
                addZone(contentX, contentY, halfW, tabH, false, () -> {
                    mobileShowForm = false;
                    focusedField = FocusField.NONE;
                });

                int formTabX = contentX + halfW + 6;
                int formTabW = contentW - halfW - 6;
                boolean formTabHov = isInside(mouseX, mouseY, formTabX, contentY, formTabW, tabH);
                String formTabLabel = editingKey != null
                        ? lang.tr("fireclient.autologin.form_edit")
                        : lang.tr("fireclient.autologin.form_add");
                FireTheme.drawInfernalButton(context, formTabX, contentY, formTabW, tabH, formTabHov ? 1.0f : 0.0f, mobileShowForm, false, false);
                context.drawCenteredTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(formTabLabel, formTabW - 6),
                        formTabX + formTabW / 2,
                        contentY + 5,
                        mobileShowForm ? FireTheme.textOnAccent() : FireTheme.textPrimary()
                );
                addZone(formTabX, contentY, formTabW, tabH, false, () -> mobileShowForm = true);

                int subY = contentY + tabH + 6;
                int subH = Math.max(80, contentH - tabH - 6);
                if (mobileShowForm) {
                    this.listAreaW = 0;
                    this.listAreaH = 0;
                    renderFormPanel(context, mouseX, mouseY, contentX, subY, contentW, subH, lang);
                } else {
                    renderServerListPanel(context, mouseX, mouseY, contentX, subY, contentW, subH, lang);
                }
            } else {
                // Desktop 2-column split: Left = Saved Servers List, Right = Add/Edit Form
                int gap = 10;
                int leftW = Math.round((contentW - gap) * 0.56f);
                int rightW = contentW - gap - leftW;
                renderServerListPanel(context, mouseX, mouseY, contentX, contentY, leftW, contentH, lang);
                renderFormPanel(context, mouseX, mouseY, contentX + leftW + gap, contentY, rightW, contentH, lang);
            }

            // Bottom security & hotkey reminder
            String footerText = this.textRenderer.trimToWidth(
                    lang.tr("fireclient.autologin.footer_hint", AutoLoginStorage.getCurrentAccountUsername()),
                    modalW - 20
            );
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    footerText,
                    modalX + modalW / 2,
                    modalY + modalH - 13,
                    FireTheme.textMuted()
            );

            super.render(context, mouseX, mouseY, delta);
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    private void renderServerListPanel(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            LanguageManager lang
    ) {
        FireTheme.drawPanel(context, x, y, w, h, FireTheme.bgCard(), FireTheme.border());

        int pad = 8;
        int headerY = y + 7;
        List<AutoLoginStorage.AutoLoginEntry> allEntries = module.getStorage().getAllEntries();
        String heading = lang.tr("fireclient.autologin.list_count", allEntries.size());
        context.drawTextWithShadow(this.textRenderer, heading, x + pad, headerY, FireTheme.accentBright());

        // Quick "+ Add" button in header when currently editing an existing row
        if (editingKey != null) {
            String addLabel = lang.tr("fireclient.autologin.new_button");
            int addW = Math.max(46, this.textRenderer.getWidth(addLabel) + 12);
            int addX = x + w - pad - addW;
            int addY = y + 4;
            boolean addHov = isInside(mouseX, mouseY, addX, addY, addW, 15);
            FireTheme.drawPanel(context, addX, addY, addW, 15,
                    addHov ? FireTheme.bgControlHover() : FireTheme.bgControl(),
                    addHov ? FireTheme.borderHover() : FireTheme.border());
            context.drawCenteredTextWithShadow(this.textRenderer, addLabel, addX + addW / 2, addY + 4, FireTheme.textPrimary());
            addZone(addX, addY, addW, 15, false, () -> {
                prefillNewForm();
                focusedField = FocusField.SERVER_IP;
            });
        }

        context.fill(x + 6, y + 22, x + w - 6, y + 23, FireTheme.borderSubtle());

        this.listAreaX = x + 6;
        this.listAreaY = y + 25;
        this.listAreaW = Math.max(40, w - 12);
        this.listAreaH = Math.max(24, h - 30);

        boolean inViewport = isInside(mouseX, mouseY, listAreaX, listAreaY, listAreaW, listAreaH);

        context.enableScissor(listAreaX, listAreaY, listAreaX + listAreaW, listAreaY + listAreaH);
        int curY = listAreaY + 2 - (int) Math.round(scrollOffset);
        int rowW = Math.max(60, listAreaW - 10);

        if (allEntries.isEmpty()) {
            String emptyTitle = lang.tr("fireclient.autologin.empty_title");
            String emptyHint = lang.tr("fireclient.autologin.empty_hint");
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(emptyTitle, listAreaW - 12),
                    listAreaX + listAreaW / 2,
                    listAreaY + Math.max(16, listAreaH / 2 - 12),
                    FireTheme.textSecondary()
            );
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(emptyHint, listAreaW - 12),
                    listAreaX + listAreaW / 2,
                    listAreaY + Math.max(28, listAreaH / 2 + 2),
                    FireTheme.textMuted()
            );
            contentTotalHeight = 0;
        } else {
            String currentUser = AutoLoginStorage.getCurrentAccountUsername();
            int rowH = 48;
            for (AutoLoginStorage.AutoLoginEntry entry : allEntries) {
                boolean isSelected = entry.getKey().equals(editingKey);
                boolean rowHov = inViewport && isInside(mouseX, mouseY, listAreaX + 2, curY, rowW, rowH);
                int rowBg = isSelected ? FireTheme.bgCardHover() : (rowHov ? FireTheme.bgControlHover() : FireTheme.bgControl());
                int rowBorder = isSelected ? FireTheme.accentBright() : (rowHov ? FireTheme.borderHover() : FireTheme.borderSubtle());

                FireTheme.drawPanel(context, listAreaX + 2, curY, rowW, rowH, rowBg, rowBorder);

                // Line 1: Server IP (+ username if stored under another username)
                String ipLabel = entry.getServerAddress();
                if (!entry.getUsername().equalsIgnoreCase(currentUser)) {
                    ipLabel = ipLabel + " (" + entry.getUsername() + ")";
                }
                context.drawTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(ipLabel, rowW - 12),
                        listAreaX + 8,
                        curY + 6,
                        FireTheme.textPrimary()
                );

                // Line 2: Command badge + masked password "********"
                String cmdAndMask = "/" + entry.getCommand() + "  ********";
                context.drawTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(cmdAndMask, rowW - 12),
                        listAreaX + 8,
                        curY + 18,
                        FireTheme.textSecondary()
                );

                // Line 3: Auto-Send pill | Edit button | Delete button
                int btnY = curY + 30;
                int btnH = 14;
                String autoText = lang.tr(entry.isAutoSend()
                        ? "fireclient.autologin.auto_on"
                        : "fireclient.autologin.auto_off");
                String editText = lang.tr("fireclient.autologin.edit");
                String delText = lang.tr("fireclient.autologin.delete");

                int delW = Math.max(36, this.textRenderer.getWidth(delText) + 10);
                int editW = Math.max(36, this.textRenderer.getWidth(editText) + 10);
                int delX = listAreaX + 2 + rowW - 6 - delW;
                int editX = delX - 4 - editW;
                int autoX = listAreaX + 8;
                int autoW = Math.max(48, Math.min(editX - autoX - 4, this.textRenderer.getWidth(autoText) + 12));

                final String entryKey = entry.getKey();

                // Auto-send toggle pill
                boolean autoHov = inViewport && isInside(mouseX, mouseY, autoX, btnY, autoW, btnH);
                int autoBg = entry.isAutoSend()
                        ? (autoHov ? FireTheme.accentHover() : FireTheme.accent())
                        : (autoHov ? FireTheme.disabledHover() : FireTheme.disabledBg());
                FireTheme.drawPanel(context, autoX, btnY, autoW, btnH, autoBg,
                        entry.isAutoSend() ? FireTheme.accentBright() : FireTheme.borderSubtle());
                context.drawCenteredTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(autoText, Math.max(16, autoW - 4)),
                        autoX + autoW / 2,
                        btnY + 3,
                        entry.isAutoSend() ? FireTheme.textOnAccent() : FireTheme.textSecondary()
                );
                addZone(autoX, btnY, autoW, btnH, true, () -> module.getStorage().toggleAutoSend(entryKey));

                // Edit button
                boolean editHov = inViewport && isInside(mouseX, mouseY, editX, btnY, editW, btnH);
                FireTheme.drawPanel(context, editX, btnY, editW, btnH,
                        editHov ? FireTheme.bgControlHover() : FireTheme.bgInput(),
                        editHov ? FireTheme.borderHover() : FireTheme.border());
                context.drawCenteredTextWithShadow(
                        this.textRenderer,
                        editText,
                        editX + editW / 2,
                        btnY + 3,
                        FireTheme.textPrimary()
                );
                addZone(editX, btnY, editW, btnH, true, () -> startEditing(entry));

                // Delete button
                boolean delHov = inViewport && isInside(mouseX, mouseY, delX, btnY, delW, btnH);
                FireTheme.drawPanel(context, delX, btnY, delW, btnH,
                        delHov ? FireTheme.statusError() : FireTheme.withAlpha(FireTheme.statusError(), 0x55),
                        FireTheme.statusError());
                context.drawCenteredTextWithShadow(
                        this.textRenderer,
                        delText,
                        delX + delW / 2,
                        btnY + 3,
                        delHov ? 0xFFFFFFFF : FireTheme.textPrimary()
                );
                addZone(delX, btnY, delW, btnH, true, () -> {
                    module.getStorage().removeEntry(entryKey);
                    if (entryKey.equals(editingKey)) {
                        prefillNewForm();
                    }
                    setFeedback("fireclient.autologin.deleted", false);
                });

                curY += rowH + 5;
            }
            contentTotalHeight = Math.max(0, curY - (listAreaY - (int) Math.round(scrollOffset)));
        }
        context.disableScissor();

        // Scrollbar
        this.lastMaxScroll = Math.max(0, contentTotalHeight - listAreaH);
        if (scrollOffset > lastMaxScroll) {
            scrollOffset = lastMaxScroll;
        }
        if (scrollOffset < 0.0) {
            scrollOffset = 0.0;
        }

        if (lastMaxScroll > 0 && listAreaH > 20) {
            int barW = 4;
            int barX = listAreaX + listAreaW - barW - 1;
            this.scrollbarTrackY = listAreaY + 2;
            this.scrollbarTrackH = Math.max(16, listAreaH - 4);
            this.scrollbarThumbH = Math.max(18, Math.min(scrollbarTrackH,
                    Math.round((float) listAreaH / Math.max(1, contentTotalHeight) * scrollbarTrackH)));
            int travel = Math.max(1, scrollbarTrackH - scrollbarThumbH);
            this.scrollbarThumbY = scrollbarTrackY + Math.round((float) (scrollOffset / lastMaxScroll) * travel);
            this.scrollbarHitX = barX - 4;
            this.scrollbarHitW = barW + 8;

            boolean hovThumb = isInside(mouseX, mouseY, scrollbarHitX, scrollbarThumbY, scrollbarHitW, scrollbarThumbH);
            context.fill(barX, scrollbarTrackY, barX + barW, scrollbarTrackY + scrollbarTrackH, FireTheme.withAlpha(FireTheme.borderSubtle(), 0x88));
            context.fill(barX, scrollbarThumbY, barX + barW, scrollbarThumbY + scrollbarThumbH,
                    (hovThumb || draggingScrollbar) ? FireTheme.accentBright() : FireTheme.accent());
        } else {
            this.scrollbarTrackH = 0;
            this.scrollbarThumbH = 0;
            this.draggingScrollbar = false;
        }
    }

    private void renderFormPanel(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            LanguageManager lang
    ) {
        FireTheme.drawPanel(context, x, y, w, h, FireTheme.bgCard(), FireTheme.border());

        int pad = 9;
        int innerX = x + pad;
        int innerW = Math.max(80, w - pad * 2);
        int curY = y + 7;

        String formTitle = editingKey != null
                ? lang.tr("fireclient.autologin.form_edit")
                : lang.tr("fireclient.autologin.form_add");
        context.drawTextWithShadow(this.textRenderer, formTitle, innerX, curY, FireTheme.accentBright());
        curY += 15;
        context.fill(x + 6, curY - 3, x + w - 6, curY - 2, FireTheme.borderSubtle());
        curY += 3;

        boolean compact = h < 215;
        int fieldH = compact ? 16 : 19;
        int fieldGap = compact ? 5 : 8;

        // 1. Server IP Field (+ optional "Current IP" button if in multiplayer)
        String currentIp = AutoLoginModule.getCurrentNormalizedServerIp(this.client);
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.autologin.field_ip"), innerX, curY, FireTheme.textSecondary());
        if (currentIp != null) {
            String useCur = lang.tr("fireclient.autologin.use_current_ip");
            int useW = Math.min(innerW / 2, Math.max(44, this.textRenderer.getWidth(useCur) + 8));
            int useX = innerX + innerW - useW;
            boolean useHov = isInside(mouseX, mouseY, useX, curY - 2, useW, 12);
            FireTheme.drawPanel(context, useX, curY - 2, useW, 12,
                    useHov ? FireTheme.bgControlHover() : FireTheme.bgControl(),
                    useHov ? FireTheme.borderHover() : FireTheme.borderSubtle());
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(useCur, useW - 4),
                    useX + useW / 2,
                    curY,
                    FireTheme.accentBright()
            );
            addZone(useX, curY - 2, useW, 12, false, () -> {
                ipInput = currentIp;
                focusedField = FocusField.SERVER_IP;
            });
        }
        curY += 11;
        drawInputField(
                context, mouseX, mouseY, innerX, curY, innerW, fieldH,
                ipInput, lang.tr("fireclient.autologin.placeholder_ip"),
                false, focusedField == FocusField.SERVER_IP, FocusField.SERVER_IP
        );
        curY += fieldH + fieldGap;

        // 2. Login Command Field (free text, strips leading / automatically on save)
        String cmdPreview = "/" + AutoLoginStorage.sanitizeCommand(commandInput);
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.autologin.field_command"), innerX, curY, FireTheme.textSecondary());
        int prevW = this.textRenderer.getWidth(cmdPreview);
        if (prevW + 10 < innerW) {
            context.drawTextWithShadow(this.textRenderer, cmdPreview, innerX + innerW - prevW, curY, FireTheme.accentBright());
        }
        curY += 11;
        drawInputField(
                context, mouseX, mouseY, innerX, curY, innerW, fieldH,
                commandInput, AutoLoginStorage.DEFAULT_COMMAND,
                false, focusedField == FocusField.COMMAND, FocusField.COMMAND
        );
        curY += fieldH + fieldGap;

        // 3. Password Field (strictly masked as ********)
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.autologin.field_password"), innerX, curY, FireTheme.textSecondary());
        curY += 11;
        drawInputField(
                context, mouseX, mouseY, innerX, curY, innerW, fieldH,
                passwordInput, lang.tr("fireclient.autologin.placeholder_password"),
                true, focusedField == FocusField.PASSWORD, FocusField.PASSWORD
        );
        curY += fieldH + fieldGap;

        // 4. Auto-Send toggle row
        int toggleRowH = compact ? 18 : 20;
        String autoLabel = lang.tr("fireclient.autologin.field_auto_send") + ": "
                + lang.tr(autoSendInput ? "fireclient.ui.on" : "fireclient.ui.off");
        boolean autoHov = isInside(mouseX, mouseY, innerX, curY, innerW, toggleRowH);
        FireTheme.drawInfernalButton(context, innerX, curY, innerW, toggleRowH, autoHov ? 1.0f : 0.0f, autoSendInput, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(autoLabel, innerW - 8),
                innerX + innerW / 2,
                curY + (toggleRowH - this.textRenderer.fontHeight) / 2 + 1,
                autoSendInput ? FireTheme.textOnAccent() : FireTheme.textPrimary()
        );
        addZone(innerX, curY, innerW, toggleRowH, false, () -> autoSendInput = !autoSendInput);
        curY += toggleRowH + fieldGap;

        // 5. Save & Clear/Cancel buttons
        int actionH = compact ? 18 : 21;
        int cancelW = Math.max(48, Math.min(74, innerW / 3));
        int saveW = Math.max(56, innerW - cancelW - 6);
        int cancelX = innerX + saveW + 6;

        String saveLabel = lang.tr(editingKey != null ? "fireclient.autologin.update" : "fireclient.autologin.save");
        boolean saveHov = isInside(mouseX, mouseY, innerX, curY, saveW, actionH);
        FireTheme.drawInfernalButton(context, innerX, curY, saveW, actionH, saveHov ? 1.0f : 0.0f, true, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(saveLabel, saveW - 6),
                innerX + saveW / 2,
                curY + (actionH - this.textRenderer.fontHeight) / 2 + 1,
                FireTheme.textOnAccent()
        );
        addZone(innerX, curY, saveW, actionH, false, this::saveCurrentForm);

        String cancelLabel = lang.tr(editingKey != null ? "fireclient.autologin.cancel" : "fireclient.autologin.clear_form");
        boolean cancelHov = isInside(mouseX, mouseY, cancelX, curY, cancelW, actionH);
        FireTheme.drawInfernalButton(context, cancelX, curY, cancelW, actionH, cancelHov ? 1.0f : 0.0f, false, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(cancelLabel, cancelW - 6),
                cancelX + cancelW / 2,
                curY + (actionH - this.textRenderer.fontHeight) / 2 + 1,
                FireTheme.textPrimary()
        );
        addZone(cancelX, curY, cancelW, actionH, false, () -> {
            prefillNewForm();
            focusedField = FocusField.NONE;
            feedbackKey = null;
        });
        curY += actionH + 5;

        // Inline status/error feedback
        if (feedbackKey != null && System.currentTimeMillis() < feedbackUntilMs && curY + 10 <= y + h - 4) {
            String fb = this.textRenderer.trimToWidth(lang.tr(feedbackKey), innerW);
            int col = feedbackIsError ? FireTheme.statusError() : FireTheme.statusSuccess();
            context.drawCenteredTextWithShadow(this.textRenderer, fb, innerX + innerW / 2, curY, col);
        }
    }

    private void drawInputField(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            String value,
            String placeholder,
            boolean masked,
            boolean focused,
            FocusField field
    ) {
        boolean hov = isInside(mouseX, mouseY, x, y, w, h);
        int border = focused ? FireTheme.accentBright() : (hov ? FireTheme.borderHover() : FireTheme.border());
        FireTheme.drawPanel(context, x, y, w, h, FireTheme.bgInput(), border);

        String shown;
        int color;
        if (value.isEmpty() && !focused) {
            shown = placeholder;
            color = FireTheme.textMuted();
        } else {
            shown = masked ? "*".repeat(value.length()) : value;
            color = FireTheme.textPrimary();
        }

        String cursor = (focused && ((System.currentTimeMillis() / 480L) & 1L) == 0L) ? "_" : "";
        String display = shown + cursor;
        int maxTextW = Math.max(16, w - 10);
        if (this.textRenderer.getWidth(display) > maxTextW) {
            display = this.textRenderer.trimToWidth(display, maxTextW, true);
        }

        int textY = y + (h - this.textRenderer.fontHeight) / 2 + 1;
        context.drawTextWithShadow(this.textRenderer, display, x + 5, textY, color);

        addZone(x, y, w, h, false, () -> focusedField = field);
    }

    private void saveCurrentForm() {
        String normalizedIp = AutoLoginStorage.normalizeServerAddress(ipInput);
        if (normalizedIp.isEmpty()) {
            setFeedback("fireclient.autologin.error_ip", true);
            focusedField = FocusField.SERVER_IP;
            return;
        }
        String cleanPassword = AutoLoginStorage.sanitizePassword(passwordInput);
        if (cleanPassword.isEmpty()) {
            setFeedback("fireclient.autologin.error_password", true);
            focusedField = FocusField.PASSWORD;
            return;
        }
        String cleanCommand = AutoLoginStorage.sanitizeCommand(commandInput);
        String targetUser = (editingKey != null && !editingUsername.isBlank())
                ? editingUsername
                : AutoLoginStorage.getCurrentAccountUsername();

        boolean saved = module.getStorage().putEntry(
                editingKey,
                normalizedIp,
                targetUser,
                cleanCommand,
                cleanPassword,
                autoSendInput
        );
        if (saved) {
            prefillNewForm();
            focusedField = FocusField.NONE;
            setFeedback("fireclient.autologin.saved", false);
            if (stackedMode) {
                mobileShowForm = false;
            }
        } else {
            setFeedback("fireclient.autologin.error_save", true);
        }
    }

    private void setFeedback(String key, boolean error) {
        this.feedbackKey = key;
        this.feedbackIsError = error;
        this.feedbackUntilMs = System.currentTimeMillis() + 3000L;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        // Scrollbar interaction
        if (lastMaxScroll > 0 && scrollbarTrackH > 0
                && isInside(mouseX, mouseY, scrollbarHitX, scrollbarTrackY, scrollbarHitW, scrollbarTrackH)) {
            if (isInside(mouseX, mouseY, scrollbarHitX, scrollbarThumbY, scrollbarHitW, scrollbarThumbH)) {
                draggingScrollbar = true;
                scrollbarGrabOffsetY = mouseY - scrollbarThumbY;
            } else {
                draggingScrollbar = true;
                scrollbarGrabOffsetY = scrollbarThumbH / 2.0;
                updateScrollFromMouseY(mouseY);
            }
            return true;
        }

        for (int i = clickZones.size() - 1; i >= 0; i--) {
            ClickZone z = clickZones.get(i);
            if (z.scrollable && !isInside(mouseX, mouseY, listAreaX, listAreaY, listAreaW, listAreaH)) {
                continue;
            }
            if (isInside(mouseX, mouseY, z.x, z.y, z.w, z.h)) {
                playClick();
                z.action.run();
                return true;
            }
        }

        focusedField = FocusField.NONE;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingScrollbar && lastMaxScroll > 0) {
            updateScrollFromMouseY(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (lastMaxScroll > 0 && listAreaW > 0 && isInside(mouseX, mouseY, listAreaX, listAreaY, listAreaW, listAreaH)) {
            scrollOffset = Math.max(0.0, Math.min(lastMaxScroll, scrollOffset - verticalAmount * 20.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void updateScrollFromMouseY(double mouseY) {
        int travel = Math.max(1, scrollbarTrackH - scrollbarThumbH);
        double ratio = (mouseY - scrollbarGrabOffsetY - scrollbarTrackY) / (double) travel;
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        scrollOffset = ratio * lastMaxScroll;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (focusedField != FocusField.NONE) {
                focusedField = FocusField.NONE;
                return true;
            }
            close();
            return true;
        }

        if (focusedField != FocusField.NONE) {
            boolean ctrlDown = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 || (modifiers & GLFW.GLFW_MOD_SUPER) != 0;
            if (keyCode == GLFW.GLFW_KEY_TAB) {
                focusedField = switch (focusedField) {
                    case SERVER_IP -> FocusField.COMMAND;
                    case COMMAND -> FocusField.PASSWORD;
                    case PASSWORD -> FocusField.SERVER_IP;
                    default -> FocusField.SERVER_IP;
                };
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                saveCurrentForm();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (ctrlDown) {
                    setFocusedValue("");
                } else {
                    String cur = getFocusedValue();
                    if (!cur.isEmpty()) {
                        setFocusedValue(cur.substring(0, cur.length() - 1));
                    }
                }
                return true;
            }
            if (ctrlDown && keyCode == GLFW.GLFW_KEY_V) {
                if (this.client != null && this.client.keyboard != null) {
                    String clip = this.client.keyboard.getClipboard();
                    if (clip != null && !clip.isEmpty()) {
                        appendToFocusedField(clip);
                    }
                }
                return true;
            }
            if (ctrlDown && keyCode == GLFW.GLFW_KEY_U) {
                setFocusedValue("");
                return true;
            }
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (focusedField != FocusField.NONE && !Character.isISOControl(chr)) {
            appendToFocusedField(String.valueOf(chr));
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    private String getFocusedValue() {
        return switch (focusedField) {
            case SERVER_IP -> ipInput;
            case COMMAND -> commandInput;
            case PASSWORD -> passwordInput;
            default -> "";
        };
    }

    private void setFocusedValue(String value) {
        switch (focusedField) {
            case SERVER_IP -> ipInput = value;
            case COMMAND -> commandInput = value;
            case PASSWORD -> passwordInput = value;
            default -> {
            }
        }
    }

    private void appendToFocusedField(String rawText) {
        String cleaned = rawText.replace("\r", "").replace("\n", "").replaceAll("\\p{Cntrl}", "");
        if (cleaned.isEmpty()) {
            return;
        }
        int maxLen = switch (focusedField) {
            case SERVER_IP -> 96;
            case COMMAND -> 32;
            case PASSWORD -> 64;
            default -> 0;
        };
        if (focusedField == FocusField.SERVER_IP) {
            cleaned = cleaned.replaceAll("\\s+", "");
        }
        String current = getFocusedValue();
        int remaining = maxLen - current.length();
        if (remaining <= 0) {
            return;
        }
        if (cleaned.length() > remaining) {
            cleaned = cleaned.substring(0, remaining);
        }
        setFocusedValue(current + cleaned);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void addZone(int x, int y, int w, int h, boolean scrollable, Runnable action) {
        clickZones.add(new ClickZone(x, y, w, h, scrollable, action));
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void playClick() {
        MinecraftClient mc = this.client;
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    private record ClickZone(int x, int y, int w, int h, boolean scrollable, Runnable action) {
    }
}
