package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.i18n.LanguageManager;
import com.fireclient.input.Keybind;
import com.fireclient.module.impl.AutoTextModule;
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
 * Infernal Obsidian AutoText Macro Manager Screen.
 * Supports creating, editing, rebinding, toggling, and deleting up to 10 quick command/chat macros.
 */
public final class AutoTextScreen extends Screen {

    private final @Nullable Screen parent;
    private final AutoTextModule module;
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
    private Keybind keybindInput = Keybind.none();
    private String messageInput = "";
    private boolean enabledInput = true;
    private boolean messageFocused = false;
    private boolean listeningKeybind = false;

    private @Nullable String feedbackKey = null;
    private boolean feedbackIsError = false;
    private long feedbackUntilMs = 0L;

    public AutoTextScreen(@Nullable Screen parent, AutoTextModule module) {
        super(Text.literal("AutoText Manager"));
        this.parent = parent;
        this.module = module;
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();
    }

    private void resetForm() {
        this.editingId = null;
        this.keybindInput = Keybind.none();
        this.messageInput = "";
        this.enabledInput = true;
        this.messageFocused = false;
        this.listeningKeybind = false;
    }

    private void startEditing(AutoTextModule.MacroEntry entry) {
        this.editingId = entry.getId();
        this.keybindInput = entry.getKeybind();
        this.messageInput = entry.getMessage();
        this.enabledInput = entry.isEnabled();
        this.messageFocused = true;
        this.listeningKeybind = false;
        this.mobileShowForm = true;
        this.feedbackKey = null;
    }

    private void computeLayout() {
        int marginX = this.width < 420 ? 6 : 16;
        int marginY = this.height < 250 ? 6 : 14;
        this.modalW = Math.min(640, Math.max(240, this.width - marginX * 2));
        this.modalH = Math.min(360, Math.max(195, this.height - marginY * 2));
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

            String backLabel = "< " + lang.tr("fireclient.ui.back");
            int backW = Math.max(54, this.textRenderer.getWidth(backLabel) + 14);
            drawPillButton(context, mouseX, mouseY, modalX + pad, headerY, backW, 18, backLabel, false, true);
            addZone(modalX + pad, headerY, backW, 18, false, this::close);

            int closeX = modalX + modalW - pad - 20;
            drawPillButton(context, mouseX, mouseY, closeX, headerY, 20, 18, "X", false, true);
            addZone(closeX, headerY, 20, 18, false, this::close);

            String title = lang.tr("fireclient.autotext.screen_title");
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
                        lang.tr("fireclient.autotext.tab_list"), !mobileShowForm, true);
                addZone(innerX, bodyTop, halfW, tabH, false, () -> {
                    mobileShowForm = false;
                    messageFocused = false;
                    listeningKeybind = false;
                });

                drawPillButton(context, mouseX, mouseY, innerX + halfW + 6, bodyTop, innerW - halfW - 6, tabH,
                        lang.tr(editingId != null ? "fireclient.autotext.tab_edit" : "fireclient.autotext.tab_add"),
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

            String footerHint = lang.tr("fireclient.autotext.footer_hint");
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(footerHint, innerW),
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

        List<AutoTextModule.MacroEntry> list = module.getMacros();
        String header = lang.tr("fireclient.autotext.list_heading", list.size(), AutoTextModule.MAX_MACROS);
        context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(header, w - 16),
                x + 8, y + 7, FireTheme.textPrimary());

        this.listAreaX = x + 4;
        this.listAreaY = y + 20;
        this.listAreaW = w - 8;
        this.listAreaH = Math.max(30, h - 24);

        if (list.isEmpty()) {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(lang.tr("fireclient.autotext.empty"), listAreaW - 8),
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

        context.enableScissor(listAreaX, listAreaY, listAreaX + listAreaW, listAreaY + listAreaH);
        int curY = listAreaY - (int) Math.round(scrollOffset);
        boolean inViewport = isInside(mouseX, mouseY, listAreaX, listAreaY, listAreaW, listAreaH);

        for (AutoTextModule.MacroEntry entry : list) {
            if (curY + rowH >= listAreaY && curY <= listAreaY + listAreaH) {
                boolean selected = entry.getId().equals(editingId);
                FireTheme.drawPanel(
                        context,
                        listAreaX + 2,
                        curY,
                        listAreaW - 4,
                        rowH,
                        FireTheme.bgCard(),
                        selected ? FireTheme.FLAME_GOLD : FireTheme.border()
                );

                int btnH = 16;
                int delW = 20;
                int editW = Math.max(34, this.textRenderer.getWidth(lang.tr("fireclient.autotext.edit")) + 8);
                int togW = Math.max(32, this.textRenderer.getWidth(lang.tr(entry.isEnabled() ? "fireclient.ui.on" : "fireclient.ui.off")) + 10);

                int delX = listAreaX + listAreaW - 6 - delW;
                int editX = delX - 4 - editW;
                int togX = editX - 4 - togW;
                int btnY = curY + (rowH - btnH) / 2;

                drawPillButton(context, mouseX, mouseY, togX, btnY, togW, btnH,
                        lang.tr(entry.isEnabled() ? "fireclient.ui.on" : "fireclient.ui.off"), entry.isEnabled(), inViewport);
                addZone(togX, btnY, togW, btnH, true, () -> module.toggleMacro(entry.getId()));

                drawPillButton(context, mouseX, mouseY, editX, btnY, editW, btnH,
                        lang.tr("fireclient.autotext.edit"), selected, inViewport);
                addZone(editX, btnY, editW, btnH, true, () -> startEditing(entry));

                drawPillButton(context, mouseX, mouseY, delX, btnY, delW, btnH, "X", false, inViewport);
                addZone(delX, btnY, delW, btnH, true, () -> {
                    module.deleteMacro(entry.getId());
                    if (entry.getId().equals(editingId)) {
                        resetForm();
                    }
                    setFeedback("fireclient.autotext.deleted", false);
                });

                int textX = listAreaX + 9;
                int textMaxW = Math.max(36, togX - textX - 6);
                String keyBadge = "[" + entry.getKeybind().getDisplayName(lang) + "]";
                context.drawTextWithShadow(
                        this.textRenderer,
                        keyBadge,
                        textX,
                        curY + 6,
                        entry.isEnabled() ? FireTheme.FLAME_GOLD : FireTheme.textMuted()
                );
                context.drawTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(entry.getMessage(), textMaxW),
                        textX,
                        curY + 21,
                        entry.isEnabled() ? FireTheme.textPrimary() : FireTheme.textMuted()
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

        String formTitle = lang.tr(editingId != null ? "fireclient.autotext.form_edit" : "fireclient.autotext.form_add");
        context.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(formTitle, iw), ix, curY, FireTheme.FLAME_GOLD);
        curY += 16;

        // Keybind capture button
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.autotext.field_keybind"), ix, curY, FireTheme.textSecondary());
        curY += 12;
        String keyText = listeningKeybind
                ? lang.tr("fireclient.ui.press_key")
                : keybindInput.getDisplayName(lang);
        drawPillButton(context, mouseX, mouseY, ix, curY, iw, 20, keyText, listeningKeybind, true);
        addZone(ix, curY, iw, 20, false, () -> {
            listeningKeybind = true;
            messageFocused = false;
        });
        curY += 27;

        // Command / Chat message text box
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.autotext.field_message"), ix, curY, FireTheme.textSecondary());
        curY += 12;
        drawTextInput(context, mouseX, mouseY, ix, curY, iw, 20, messageInput,
                lang.tr("fireclient.autotext.placeholder_message"), messageFocused, () -> {
                    messageFocused = true;
                    listeningKeybind = false;
                });
        curY += 25;

        // Helper hint
        context.drawTextWithShadow(
                this.textRenderer,
                this.textRenderer.trimToWidth(lang.tr("fireclient.autotext.slash_hint"), iw),
                ix,
                curY,
                FireTheme.textMuted()
        );
        curY += 16;

        // Save & Reset buttons
        int resetW = Math.max(48, this.textRenderer.getWidth(lang.tr("fireclient.autotext.clear_form")) + 12);
        int saveW = Math.max(60, iw - resetW - 6);
        String saveLabel = lang.tr(editingId != null ? "fireclient.autotext.update" : "fireclient.autotext.save");
        drawPillButton(context, mouseX, mouseY, ix, curY, saveW, 20, saveLabel, true, true);
        addZone(ix, curY, saveW, 20, false, this::submitForm);

        drawPillButton(context, mouseX, mouseY, ix + saveW + 6, curY, resetW, 20,
                lang.tr("fireclient.autotext.clear_form"), false, true);
        addZone(ix + saveW + 6, curY, resetW, 20, false, () -> {
            resetForm();
            feedbackKey = null;
        });
        curY += 26;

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
        String cleanMsg = AutoTextModule.sanitizeMessage(messageInput);
        if (cleanMsg.isEmpty()) {
            setFeedback("fireclient.autotext.error_message", true);
            return;
        }
        if (keybindInput.isUnbound()) {
            setFeedback("fireclient.autotext.error_keybind", true);
            return;
        }

        if (editingId != null) {
            module.updateMacro(editingId, keybindInput, cleanMsg, enabledInput);
            setFeedback("fireclient.autotext.saved", false);
        } else {
            if (module.getMacroCount() >= AutoTextModule.MAX_MACROS) {
                setFeedback("fireclient.autotext.error_limit", true);
                return;
            }
            module.addMacro(keybindInput, cleanMsg);
            setFeedback("fireclient.autotext.saved", false);
        }
        resetForm();
        mobileShowForm = false;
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
                    y + 6,
                    FireTheme.textMuted()
            );
        } else {
            context.drawTextWithShadow(
                    this.textRenderer,
                    this.textRenderer.trimToWidth(display, Math.max(12, w - 8), true),
                    x + 5,
                    y + 6,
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
        if (messageFocused && !listeningKeybind) {
            if (!Character.isISOControl(chr) && messageInput.length() < AutoTextModule.MAX_MESSAGE_LENGTH) {
                messageInput += chr;
                return true;
            }
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningKeybind) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
                keybindInput = Keybind.none();
            } else {
                keybindInput = Keybind.ofKey(keyCode);
            }
            listeningKeybind = false;
            playClickSound();
            return true;
        }
        if (messageFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !messageInput.isEmpty()) {
                messageInput = messageInput.substring(0, messageInput.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                submitForm();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                messageFocused = false;
                return true;
            }
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (listeningKeybind) {
            keybindInput = Keybind.ofMouse(button);
            listeningKeybind = false;
            playClickSound();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            messageFocused = false;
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
