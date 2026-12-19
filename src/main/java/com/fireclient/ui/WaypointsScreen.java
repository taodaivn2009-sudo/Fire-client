package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.module.impl.WaypointsModule;
import com.fireclient.waypoints.WaypointStorage;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Infernal Obsidian Waypoints & Death Points Manager Screen.
 * Supports Add (auto-filled with current player coordinates), Edit name/coords/color,
 * Show/Hide toggle, and Delete, scoped per World/Server and Dimension.
 */
public final class WaypointsScreen extends Screen {

    private enum FocusField {
        NONE,
        NAME,
        COORD_X,
        COORD_Y,
        COORD_Z
    }

    private final @Nullable Screen parent;
    private final WaypointsModule module;
    private final List<ClickZone> clickZones = new ArrayList<>();

    private boolean backgroundRenderedThisFrame = false;

    private int modalX, modalY, modalW, modalH;
    private boolean stackedMode = false;
    private boolean mobileShowForm = false;

    private int listAreaX, listAreaY, listAreaW, listAreaH;
    private double scrollOffset = 0.0;
    private int contentTotalHeight = 0;
    private int lastMaxScroll = 0;

    private @Nullable String editingId = null;
    private String nameInput = "";
    private String xInput = "0";
    private String yInput = "64";
    private String zInput = "0";
    private int selectedColorRgb = WaypointStorage.PRESET_COLORS[1];
    private FocusField focusedField = FocusField.NONE;

    private @Nullable String feedbackKey = null;
    private boolean feedbackIsError = false;
    private long feedbackUntilMs = 0L;

    public WaypointsScreen(@Nullable Screen parent, WaypointsModule module) {
        super(Text.literal("Waypoints Manager"));
        this.parent = parent;
        this.module = module;
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();
        if (editingId == null && nameInput.isEmpty()) {
            prefillCurrentCoords();
        }
    }

    private void prefillCurrentCoords() {
        this.editingId = null;
        this.nameInput = "";
        this.selectedColorRgb = WaypointStorage.PRESET_COLORS[1];
        fillCoordsFromPlayer();
    }

    private void fillCoordsFromPlayer() {
        if (this.client != null && this.client.player != null) {
            BlockPos pos = this.client.player.getBlockPos();
            this.xInput = Integer.toString(pos.getX());
            this.yInput = Integer.toString(pos.getY());
            this.zInput = Integer.toString(pos.getZ());
        } else {
            this.xInput = "0";
            this.yInput = "64";
            this.zInput = "0";
        }
    }

    private void startEditing(WaypointStorage.Waypoint wp) {
        this.editingId = wp.getId();
        this.nameInput = wp.getName();
        this.xInput = Integer.toString(wp.getX());
        this.yInput = Integer.toString(wp.getY());
        this.zInput = Integer.toString(wp.getZ());
        this.selectedColorRgb = wp.getColorRgb();
        this.focusedField = FocusField.NAME;
        this.mobileShowForm = true;
        this.feedbackKey = null;
    }

    private void computeLayout() {
        int marginX = this.width < 420 ? 6 : 16;
        int marginY = this.height < 250 ? 6 : 14;
        this.modalW = Math.min(640, Math.max(240, this.width - marginX * 2));
        this.modalH = Math.min(365, Math.max(195, this.height - marginY * 2));
        this.modalX = (this.width - this.modalW) / 2;
        this.modalY = (this.height - this.modalH) / 2;
        this.stackedMode = this.modalW < 430;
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

            FireTheme.drawChamferedPanel(
                    context,
                    modalX,
                    modalY,
                    modalW,
                    modalH,
                    FireTheme.bgPanel(),
                    FireTheme.darken(FireTheme.bgPanel(), 0.78f),
                    FireTheme.borderHover(),
                    FireTheme.FLAME_GOLD,
                    6
            );
            FireTheme.drawHorizontalGradient(context, modalX + 7, modalY, modalW - 14, 2, FireTheme.FLAME_CORE, FireTheme.FLAME_GOLD);

            int pad = 10;
            int headerY = modalY + 8;

            // Back button
            String backLabel = "< " + lang.tr("fireclient.ui.back");
            int backW = Math.max(54, this.textRenderer.getWidth(backLabel) + 14);
            drawPillButton(context, mouseX, mouseY, modalX + pad, headerY, backW, 18, backLabel, false, true);
            addZone(modalX + pad, headerY, backW, 18, false, this::close);

            // Close button
            int closeX = modalX + modalW - pad - 20;
            drawPillButton(context, mouseX, mouseY, closeX, headerY, 20, 18, "X", false, true);
            addZone(closeX, headerY, 20, 18, false, this::close);

            // Title
            String title = lang.tr("fireclient.waypoints.screen_title");
            int titleX = modalX + pad + backW + 10;
            int titleMaxW = Math.max(40, closeX - titleX - 8);
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(title, titleMaxW),
                    titleX,
                    headerY + 5,
                    FireTheme.FLAME_GOLD
            );

            int bodyTop = headerY + 24;
            context.fill(modalX + pad, bodyTop - 3, modalX + modalW - pad, bodyTop - 2, FireTheme.border());

            int footerH = 18;
            int bodyBottom = modalY + modalH - footerH - 4;
            int bodyH = Math.max(96, bodyBottom - bodyTop);
            int innerX = modalX + pad;
            int innerW = modalW - pad * 2;

            if (stackedMode) {
                int tabH = 18;
                int halfW = (innerW - 6) / 2;
                drawPillButton(context, mouseX, mouseY, innerX, bodyTop, halfW, tabH,
                        lang.tr("fireclient.waypoints.tab_list"), !mobileShowForm, true);
                addZone(innerX, bodyTop, halfW, tabH, false, () -> {
                    mobileShowForm = false;
                    focusedField = FocusField.NONE;
                });

                drawPillButton(context, mouseX, mouseY, innerX + halfW + 6, bodyTop, innerW - halfW - 6, tabH,
                        lang.tr(editingId != null ? "fireclient.waypoints.tab_edit" : "fireclient.waypoints.tab_add"),
                        mobileShowForm, true);
                addZone(innerX + halfW + 6, bodyTop, innerW - halfW - 6, tabH, false, () -> mobileShowForm = true);

                int subY = bodyTop + tabH + 6;
                int subH = Math.max(70, bodyBottom - subY);
                if (mobileShowForm) {
                    renderFormPanel(context, mouseX, mouseY, innerX, subY, innerW, subH, lang);
                } else {
                    renderListPanel(context, mouseX, mouseY, innerX, subY, innerW, subH, lang);
                }
            } else {
                int gap = 10;
                int leftW = (int) Math.round((innerW - gap) * 0.56);
                int rightW = innerW - gap - leftW;
                renderListPanel(context, mouseX, mouseY, innerX, bodyTop, leftW, bodyH, lang);
                renderFormPanel(context, mouseX, mouseY, innerX + leftW + gap, bodyTop, rightW, bodyH, lang);
            }

            // Footer: current World/Server & Dimension context
            String worldKey = WaypointStorage.resolveCurrentWorldKey(this.client);
            String dim = WaypointStorage.resolveCurrentDimension(this.client);
            String footerText = lang.tr("fireclient.waypoints.footer_context", worldKey, dim);
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(footerText, innerW),
                    innerX,
                    modalY + modalH - footerH + 3,
                    FireTheme.textMuted()
            );

            super.render(context, mouseX, mouseY, delta);
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    private void renderListPanel(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            LanguageManager lang
    ) {
        FireTheme.drawPanel(context, x, y, w, h, FireTheme.bgTopbar(), FireTheme.border());

        String worldKey = WaypointStorage.resolveCurrentWorldKey(this.client);
        String dim = WaypointStorage.resolveCurrentDimension(this.client);
        List<WaypointStorage.Waypoint> list = module.getStorage().getForContext(worldKey, dim);

        String header = lang.tr("fireclient.waypoints.list_heading", list.size());
        context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(header, w - 16),
                x + 8, y + 7, FireTheme.textPrimary());

        this.listAreaX = x + 4;
        this.listAreaY = y + 20;
        this.listAreaW = w - 8;
        this.listAreaH = Math.max(30, h - 24);

        if (list.isEmpty()) {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.waypoints.empty"), listAreaW - 8),
                    listAreaX + listAreaW / 2,
                    listAreaY + listAreaH / 2 - 4,
                    FireTheme.textMuted()
            );
            this.contentTotalHeight = 0;
            this.lastMaxScroll = 0;
            this.scrollOffset = 0.0;
            return;
        }

        int rowH = 38;
        int rowGap = 5;
        this.contentTotalHeight = list.size() * (rowH + rowGap) + 4;
        this.lastMaxScroll = Math.max(0, contentTotalHeight - listAreaH);
        this.scrollOffset = Math.max(0.0, Math.min(lastMaxScroll, scrollOffset));

        BlockPos playerPos = (this.client != null && this.client.player != null) ? this.client.player.getBlockPos() : null;

        context.enableScissor(listAreaX, listAreaY, listAreaX + listAreaW, listAreaY + listAreaH);
        int curY = listAreaY - (int) Math.round(scrollOffset);
        boolean inViewport = isInside(mouseX, mouseY, listAreaX, listAreaY, listAreaW, listAreaH);

        for (WaypointStorage.Waypoint wp : list) {
            if (curY + rowH >= listAreaY && curY <= listAreaY + listAreaH) {
                boolean selected = wp.getId().equals(editingId);
                FireTheme.drawPanel(
                        context,
                        listAreaX + 2,
                        curY,
                        listAreaW - 4,
                        rowH,
                        FireTheme.bgCard(),
                        selected ? FireTheme.FLAME_GOLD : FireTheme.border()
                );

                // Color swatch bar on left
                context.fill(listAreaX + 5, curY + 5, listAreaX + 9, curY + rowH - 5, wp.getColorArgb());

                // Action buttons on right: Show/Hide, Edit, Delete
                int btnH = 16;
                int delW = 20;
                int editW = Math.max(34, this.textRenderer.getWidth(lang.tr("fireclient.waypoints.edit")) + 8);
                int visLabelW = this.textRenderer.getWidth(lang.tr(wp.isVisible() ? "fireclient.ui.on" : "fireclient.ui.off")) + 10;
                int visW = Math.max(32, visLabelW);

                int delX = listAreaX + listAreaW - 6 - delW;
                int editX = delX - 4 - editW;
                int visX = editX - 4 - visW;
                int btnY = curY + (rowH - btnH) / 2;

                drawPillButton(context, mouseX, mouseY, visX, btnY, visW, btnH,
                        lang.tr(wp.isVisible() ? "fireclient.ui.on" : "fireclient.ui.off"), wp.isVisible(), inViewport);
                addZone(visX, btnY, visW, btnH, true, () -> module.getStorage().toggleVisibility(wp.getId()));

                drawPillButton(context, mouseX, mouseY, editX, btnY, editW, btnH,
                        lang.tr("fireclient.waypoints.edit"), selected, inViewport);
                addZone(editX, btnY, editW, btnH, true, () -> startEditing(wp));

                drawPillButton(context, mouseX, mouseY, delX, btnY, delW, btnH, "X", false, inViewport);
                addZone(delX, btnY, delW, btnH, true, () -> {
                    module.getStorage().deleteWaypoint(wp.getId());
                    if (wp.getId().equals(editingId)) {
                        prefillCurrentCoords();
                    }
                    setFeedback("fireclient.waypoints.deleted", false);
                });

                // Text info on left
                int textX = listAreaX + 14;
                int textMaxW = Math.max(36, visX - textX - 6);
                String nameLine = wp.getName();
                int nameColor = wp.isVisible() ? wp.getColorArgb() : FireTheme.textMuted();
                context.drawTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(nameLine, textMaxW),
                        textX,
                        curY + 6,
                        nameColor
                );

                String coordsLine = wp.getX() + ", " + wp.getY() + ", " + wp.getZ();
                if (playerPos != null) {
                    long dist = Math.round(Math.sqrt(playerPos.getSquaredDistance(wp.getX(), wp.getY(), wp.getZ())));
                    coordsLine += " (" + dist + "m)";
                }
                context.drawTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(coordsLine, textMaxW),
                        textX,
                        curY + 21,
                        FireTheme.textSecondary()
                );
            }
            curY += rowH + rowGap;
        }
        context.disableScissor();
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
        FireTheme.drawPanel(context, x, y, w, h, FireTheme.bgTopbar(), FireTheme.border());

        int pad = 8;
        int ix = x + pad;
        int iw = w - pad * 2;
        int curY = y + 7;

        String formTitle = lang.tr(editingId != null ? "fireclient.waypoints.form_edit" : "fireclient.waypoints.form_add");
        context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(formTitle, iw), ix, curY, FireTheme.FLAME_GOLD);
        curY += 15;

        // Name input
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.waypoints.field_name"), ix, curY, FireTheme.textSecondary());
        curY += 11;
        drawTextInput(context, mouseX, mouseY, ix, curY, iw, 18, nameInput,
                lang.tr("fireclient.waypoints.placeholder_name"), focusedField == FocusField.NAME,
                () -> focusedField = FocusField.NAME);
        curY += 24;

        // Coordinates X, Y, Z row + "Use Current Pos" button
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.waypoints.field_coords"), ix, curY, FireTheme.textSecondary());
        String posBtnLabel = lang.tr("fireclient.waypoints.use_current_pos");
        int posBtnW = Math.min(iw / 2 + 12, Math.max(54, this.textRenderer.getWidth(posBtnLabel) + 10));
        drawPillButton(context, mouseX, mouseY, ix + iw - posBtnW, curY - 2, posBtnW, 14, posBtnLabel, false, true);
        addZone(ix + iw - posBtnW, curY - 2, posBtnW, 14, false, this::fillCoordsFromPlayer);
        curY += 14;

        int colGap = 5;
        int colW = Math.max(36, (iw - colGap * 2) / 3);
        drawTextInput(context, mouseX, mouseY, ix, curY, colW, 18, xInput, "X", focusedField == FocusField.COORD_X,
                () -> focusedField = FocusField.COORD_X);
        drawTextInput(context, mouseX, mouseY, ix + colW + colGap, curY, colW, 18, yInput, "Y", focusedField == FocusField.COORD_Y,
                () -> focusedField = FocusField.COORD_Y);
        drawTextInput(context, mouseX, mouseY, ix + (colW + colGap) * 2, curY, iw - (colW + colGap) * 2, 18, zInput, "Z", focusedField == FocusField.COORD_Z,
                () -> focusedField = FocusField.COORD_Z);
        curY += 25;

        // Color swatches
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.waypoints.field_color"), ix, curY, FireTheme.textSecondary());
        curY += 12;
        int swatchCount = WaypointStorage.PRESET_COLORS.length;
        int swatchGap = 4;
        int swatchSize = Math.min(20, Math.max(12, (iw - swatchGap * (swatchCount - 1)) / swatchCount));
        for (int i = 0; i < swatchCount; i++) {
            int sx = ix + i * (swatchSize + swatchGap);
            int rgb = WaypointStorage.PRESET_COLORS[i];
            boolean sel = (rgb & 0x00FFFFFF) == (selectedColorRgb & 0x00FFFFFF);
            context.fill(sx, curY, sx + swatchSize, curY + swatchSize, 0xFF000000 | rgb);
            context.drawBorder(sx, curY, swatchSize, swatchSize, sel ? 0xFFFFFFFF : FireTheme.border());
            addZone(sx, curY, swatchSize, swatchSize, false, () -> selectedColorRgb = rgb);
        }
        curY += swatchSize + 12;

        // Save & Reset buttons
        int resetW = Math.max(48, this.textRenderer.getWidth(lang.tr("fireclient.waypoints.clear_form")) + 12);
        int saveW = Math.max(60, iw - resetW - 6);
        String saveLabel = lang.tr(editingId != null ? "fireclient.waypoints.update" : "fireclient.waypoints.save");
        drawPillButton(context, mouseX, mouseY, ix, curY, saveW, 20, saveLabel, true, true);
        addZone(ix, curY, saveW, 20, false, this::submitForm);

        drawPillButton(context, mouseX, mouseY, ix + saveW + 6, curY, resetW, 20,
                lang.tr("fireclient.waypoints.clear_form"), false, true);
        addZone(ix + saveW + 6, curY, resetW, 20, false, () -> {
            prefillCurrentCoords();
            focusedField = FocusField.NONE;
            feedbackKey = null;
        });
        curY += 25;

        if (feedbackKey != null && System.currentTimeMillis() < feedbackUntilMs) {
            int col = feedbackIsError ? 0xFFFF6666 : 0xFF55FF88;
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr(feedbackKey), iw),
                    ix,
                    curY,
                    col
            );
        }
    }

    private void submitForm() {
        String cleanName = nameInput.trim();
        if (cleanName.isEmpty()) {
            setFeedback("fireclient.waypoints.error_name", true);
            return;
        }
        int xVal, yVal, zVal;
        try {
            xVal = Integer.parseInt(xInput.trim());
            yVal = Integer.parseInt(yInput.trim());
            zVal = Integer.parseInt(zInput.trim());
        } catch (NumberFormatException e) {
            setFeedback("fireclient.waypoints.error_coords", true);
            return;
        }

        if (editingId != null) {
            module.getStorage().updateWaypoint(editingId, cleanName, xVal, yVal, zVal, selectedColorRgb);
        } else {
            String worldKey = WaypointStorage.resolveCurrentWorldKey(this.client);
            String dim = WaypointStorage.resolveCurrentDimension(this.client);
            module.getStorage().addWaypoint(cleanName, xVal, yVal, zVal, worldKey, dim, selectedColorRgb, false);
        }
        prefillCurrentCoords();
        focusedField = FocusField.NONE;
        mobileShowForm = false;
        setFeedback("fireclient.waypoints.saved", false);
    }

    private void setFeedback(String key, boolean isError) {
        this.feedbackKey = key;
        this.feedbackIsError = isError;
        this.feedbackUntilMs = System.currentTimeMillis() + 3500L;
    }

    private void drawTextInput(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            String value,
            String placeholder,
            boolean focused,
            Runnable onFocus
    ) {
        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);
        int bg = FireTheme.isDark() ? 0xE6110606 : 0xF2F7EDE6;
        int border = focused ? FireTheme.FLAME_GOLD : (hovered ? FireTheme.accentBright() : FireTheme.border());
        context.fill(x, y, x + w, y + h, bg);
        context.drawBorder(x, y, w, h, border);

        boolean blink = focused && ((System.currentTimeMillis() / 480L) % 2L == 0L);
        String display = value + (blink ? "_" : "");
        if (display.isEmpty()) {
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(placeholder, Math.max(12, w - 8)),
                    x + 5,
                    y + 5,
                    FireTheme.textMuted()
            );
        } else {
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(display, Math.max(12, w - 8), true),
                    x + 5,
                    y + 5,
                    focused ? 0xFFFFFFFF : FireTheme.textPrimary()
            );
        }
        addZone(x, y, w, h, false, onFocus);
    }

    private void drawPillButton(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            String label,
            boolean highlighted,
            boolean allowHover
    ) {
        boolean hovered = allowHover && isInside(mouseX, mouseY, x, y, w, h);
        FireTheme.drawInfernalButton(context, x, y, w, h, hovered ? 1.0f : 0.0f, highlighted, false, false);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(label, Math.max(10, w - 6)),
                x + w / 2,
                y + (h - this.textRenderer.fontHeight) / 2 + 1,
                highlighted ? 0xFFFFFFFF : FireTheme.textPrimary()
        );
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (focusedField == FocusField.NAME) {
            if (!Character.isISOControl(chr) && nameInput.length() < 32) {
                nameInput += chr;
                return true;
            }
        } else if (focusedField == FocusField.COORD_X || focusedField == FocusField.COORD_Y || focusedField == FocusField.COORD_Z) {
            if (Character.isDigit(chr) || chr == '-') {
                appendCoordChar(focusedField, chr);
                return true;
            }
        }
        return super.charTyped(chr, modifiers);
    }

    private void appendCoordChar(FocusField field, char chr) {
        String current = switch (field) {
            case COORD_X -> xInput;
            case COORD_Y -> yInput;
            case COORD_Z -> zInput;
            default -> "";
        };
        if (chr == '-' && !current.isEmpty()) {
            return;
        }
        if (current.length() >= 8) {
            return;
        }
        String updated = current + chr;
        switch (field) {
            case COORD_X -> xInput = updated;
            case COORD_Y -> yInput = updated;
            case COORD_Z -> zInput = updated;
            default -> {
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && focusedField != FocusField.NONE) {
            switch (focusedField) {
                case NAME -> {
                    if (!nameInput.isEmpty()) {
                        nameInput = nameInput.substring(0, nameInput.length() - 1);
                    }
                }
                case COORD_X -> {
                    if (!xInput.isEmpty()) {
                        xInput = xInput.substring(0, xInput.length() - 1);
                    }
                }
                case COORD_Y -> {
                    if (!yInput.isEmpty()) {
                        yInput = yInput.substring(0, yInput.length() - 1);
                    }
                }
                case COORD_Z -> {
                    if (!zInput.isEmpty()) {
                        zInput = zInput.substring(0, zInput.length() - 1);
                    }
                }
                default -> {
                }
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (focusedField != FocusField.NONE) {
                submitForm();
                return true;
            }
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (focusedField != FocusField.NONE) {
                focusedField = FocusField.NONE;
                return true;
            }
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            focusedField = FocusField.NONE;
            for (int i = clickZones.size() - 1; i >= 0; i--) {
                ClickZone zone = clickZones.get(i);
                if (zone.clippedToList && !isInside(mouseX, mouseY, listAreaX, listAreaY, listAreaW, listAreaH)) {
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
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (lastMaxScroll > 0 && verticalAmount != 0.0) {
            scrollOffset = Math.max(0.0, Math.min(lastMaxScroll, scrollOffset - verticalAmount * 24.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void addZone(int x, int y, int w, int h, boolean clippedToList, Runnable action) {
        clickZones.add(new ClickZone(x, y, w, h, clippedToList, action));
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void playClickSound() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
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

    private record ClickZone(int x, int y, int w, int h, boolean clippedToList, Runnable action) {
    }
}
