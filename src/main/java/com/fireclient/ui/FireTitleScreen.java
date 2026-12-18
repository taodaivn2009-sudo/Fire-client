package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.auth.LicenseManager;
import com.fireclient.i18n.LanguageManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Feather Client-inspired Main Menu for FireClient (Minecraft 1.21.4).
 * Proportionally responsive across all Minecraft GUI scales (1 to 5 / Auto / small windows)
 * so buttons, emblem, top utility bar, and Quit Game never overlap or clip off-screen.
 */
public final class FireTitleScreen extends Screen {

    private final FireTheme.EmberBackground emberBackground = new FireTheme.EmberBackground();
    private final List<QuickZone> topBarZones = new ArrayList<>();

    private FireButton singleplayerButton;
    private FireButton multiplayerButton;
    private FireButton optionsButton;
    private FireButton languageButton;
    private FireButton fireClientSettingsButton;
    private FireButton quitButton;
    private FireButton copyUuidButton;
    private FireButton retryLicenseButton;

    private int emblemCenterY = 48;
    private float brandScale = 1.55f;
    private int emblemRadius = 11;

    private int lockCardX;
    private int lockCardY;
    private int lockCardW;
    private int lockCardH;
    private boolean lockCardCompact = false;
    private long copiedFeedbackUntilMs = 0L;

    public FireTitleScreen() {
        super(Text.literal("FireClient"));
    }

    @Override
    protected void init() {
        super.init();

        LanguageManager lang = FireClient.getInstance().getLanguageManager();

        int centerX = this.width / 2;
        int topSafeY = this.height < 240 ? 28 : 36;
        int bottomSafeY = this.height - 18;
        int availH = Math.max(120, bottomSafeY - topSafeY);

        // Adapt button & emblem dimensions smoothly so all 6 buttons + header ALWAYS fit
        boolean compact = availH < 230;
        boolean ultraCompact = availH < 175;

        int btnW = Math.max(148, Math.min(206, this.width - 32));
        int btnH = ultraCompact ? 16 : (compact ? 20 : 25);
        int ctaH = ultraCompact ? 18 : (compact ? 22 : 27);
        int quitH = ultraCompact ? 15 : (compact ? 17 : 20);
        int gap = ultraCompact ? 3 : (compact ? 4 : 6);
        int headerH = ultraCompact ? 22 : (compact ? 28 : 38);
        int headerGap = ultraCompact ? 6 : (compact ? 10 : 14);
        int quitGap = ultraCompact ? 6 : (compact ? 10 : 14);

        this.brandScale = ultraCompact ? 1.15f : (compact ? 1.35f : 1.6f);
        this.emblemRadius = ultraCompact ? 7 : (compact ? 9 : 11);

        int stackH = headerH + headerGap + (btnH * 4) + ctaH + (gap * 4) + quitGap + quitH;
        int topY = topSafeY + Math.max(0, (availH - stackH) / 2);

        this.emblemCenterY = topY + headerH / 2;
        int startY = topY + headerH + headerGap;

        this.singleplayerButton = addDrawableChild(new FireButton(
                centerX - btnW / 2,
                startY,
                btnW,
                btnH,
                lang.text("fireclient.title.singleplayer"),
                FireButton.Style.DEFAULT,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new SelectWorldScreen(this));
                    }
                }
        ));

        this.multiplayerButton = addDrawableChild(new FireButton(
                centerX - btnW / 2,
                startY + (btnH + gap),
                btnW,
                btnH,
                lang.text("fireclient.title.multiplayer"),
                FireButton.Style.DEFAULT,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new MultiplayerScreen(this));
                    }
                }
        ));

        this.optionsButton = addDrawableChild(new FireButton(
                centerX - btnW / 2,
                startY + (btnH + gap) * 2,
                btnW,
                btnH,
                lang.text("fireclient.title.options"),
                FireButton.Style.DEFAULT,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new OptionsScreen(this, this.client.options));
                    }
                }
        ));

        this.languageButton = addDrawableChild(new FireButton(
                centerX - btnW / 2,
                startY + (btnH + gap) * 3,
                btnW,
                btnH,
                lang.text("fireclient.title.language", lang.getModeLabel()),
                FireButton.Style.DEFAULT,
                () -> {
                    FireClient fc = FireClient.getInstance();
                    fc.getLanguageManager().cycleMode();
                    fc.saveConfig();
                    refreshButtonLabels();
                }
        ));

        int ctaY = startY + (btnH + gap) * 4 + (ultraCompact ? 1 : 2);
        this.fireClientSettingsButton = addDrawableChild(new FireButton(
                centerX - btnW / 2,
                ctaY,
                btnW,
                ctaH,
                lang.text("fireclient.title.settings"),
                FireButton.Style.CRIMSON,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new FireClientScreen(this));
                    }
                }
        ));

        int quitW = Math.min(104, btnW - 20);
        int quitY = Math.min(bottomSafeY - quitH, ctaY + ctaH + quitGap);
        this.quitButton = addDrawableChild(new FireButton(
                centerX - quitW / 2,
                quitY,
                quitW,
                quitH,
                lang.text("fireclient.title.quit"),
                FireButton.Style.SUBTLE_DANGER,
                () -> {
                    if (this.client != null) {
                        this.client.scheduleStop();
                    }
                }
        ));

        // Compact FireClient License Lock Card geometry (never overlaps center menu stack)
        int leftFreeSpace = centerX - btnW / 2 - 16;
        boolean useSideCard = leftFreeSpace >= 156 && this.height >= 170;
        if (useSideCard) {
            this.lockCardCompact = false;
            this.lockCardW = Math.min(206, leftFreeSpace);
            this.lockCardH = 104;
            this.lockCardX = 10;
            this.lockCardY = this.height - this.lockCardH - 18;
        } else {
            this.lockCardCompact = true;
            this.lockCardW = Math.min(248, this.width - 12);
            this.lockCardH = 74;
            this.lockCardX = Math.max(6, (this.width - this.lockCardW) / 2);
            this.lockCardY = Math.max(24, this.height - this.lockCardH - 16);
        }

        int lockBtnPad = 8;
        int lockBtnGap = 6;
        int lockBtnH = this.lockCardCompact ? 17 : 19;
        int lockBtnW = Math.max(56, (this.lockCardW - lockBtnPad * 2 - lockBtnGap) / 2);
        int lockBtnY = this.lockCardY + this.lockCardH - lockBtnH - 7;

        this.copyUuidButton = addDrawableChild(new FireButton(
                this.lockCardX + lockBtnPad,
                lockBtnY,
                lockBtnW,
                lockBtnH,
                lang.text("fireclient.license.copy_uuid"),
                FireButton.Style.DEFAULT,
                () -> {
                    if (LicenseManager.copyUuidToClipboard(this.client)) {
                        this.copiedFeedbackUntilMs = System.currentTimeMillis() + 2000L;
                    }
                }
        ));

        this.retryLicenseButton = addDrawableChild(new FireButton(
                this.lockCardX + lockBtnPad + lockBtnW + lockBtnGap,
                lockBtnY,
                lockBtnW,
                lockBtnH,
                lang.text("fireclient.license.retry"),
                FireButton.Style.CRIMSON,
                LicenseManager::verifyAsync
        ));

        syncLockControls(lang);
    }

    private void syncLockControls(LanguageManager lang) {
        boolean locked = !LicenseManager.isAuthorized();
        boolean verifying = LicenseManager.isVerifying();
        boolean showCopied = System.currentTimeMillis() < copiedFeedbackUntilMs;

        if (copyUuidButton != null) {
            copyUuidButton.visible = locked;
            copyUuidButton.active = locked;
            copyUuidButton.setMessage(lang.text(showCopied ? "fireclient.license.copied" : "fireclient.license.copy_uuid"));
        }
        if (retryLicenseButton != null) {
            retryLicenseButton.visible = locked;
            retryLicenseButton.active = locked && !verifying;
            retryLicenseButton.setMessage(lang.text(verifying ? "fireclient.license.checking_short" : "fireclient.license.retry"));
        }
    }

    private void refreshButtonLabels() {
        LanguageManager lang = FireClient.getInstance().getLanguageManager();
        if (singleplayerButton != null) {
            singleplayerButton.setMessage(lang.text("fireclient.title.singleplayer"));
        }
        if (multiplayerButton != null) {
            multiplayerButton.setMessage(lang.text("fireclient.title.multiplayer"));
        }
        if (optionsButton != null) {
            optionsButton.setMessage(lang.text("fireclient.title.options"));
        }
        if (languageButton != null) {
            languageButton.setMessage(lang.text("fireclient.title.language", lang.getModeLabel()));
        }
        if (fireClientSettingsButton != null) {
            fireClientSettingsButton.setMessage(lang.text("fireclient.title.settings"));
        }
        if (quitButton != null) {
            quitButton.setMessage(lang.text("fireclient.title.quit"));
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        emberBackground.render(context, this.width, this.height);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        topBarZones.clear();

        FireClient fc = FireClient.getInstance();
        LanguageManager lang = fc.getLanguageManager();

        // Top-right Feather utility bar
        renderTopRightBar(context, mouseX, mouseY, fc, lang);

        // Centered Feather-style emblem + FIRECLIENT wordmark
        int centerX = this.width / 2;
        String brandLeft = "FIRE";
        String brandRight = "CLIENT";
        int wordW = Math.round((this.textRenderer.getWidth(brandLeft + " " + brandRight)) * brandScale);
        int lockupW = emblemRadius * 2 + 10 + wordW;
        int startX = centerX - lockupW / 2;

        FireTheme.drawEmblem(context, startX + emblemRadius, emblemCenterY, emblemRadius);

        int textDrawY = emblemCenterY - Math.round((this.textRenderer.fontHeight * brandScale) / 2.0f);
        context.getMatrices().push();
        context.getMatrices().translate(startX + emblemRadius * 2 + 8, textDrawY, 0.0f);
        context.getMatrices().scale(brandScale, brandScale, 1.0f);
        context.drawTextWithShadow(this.textRenderer, brandLeft, 0, 0, FireTheme.TEXT_PRIMARY);
        int leftW = this.textRenderer.getWidth(brandLeft + " ");
        context.drawTextWithShadow(this.textRenderer, brandRight, leftW, 0, FireTheme.TEXT_SECONDARY);
        context.getMatrices().pop();

        syncLockControls(lang);

        // Render compact FireClient license lock card background before buttons so FireButtons layer cleanly on top
        if (!LicenseManager.isAuthorized()) {
            renderCompactLicenseCard(context, lang);
        }

        // Render buttons
        super.render(context, mouseX, mouseY, delta);

        // Quiet bottom watermark & copyright
        int footerY = this.height - 12;
        String watermark = lang.tr("fireclient.watermark");
        context.drawTextWithShadow(this.textRenderer, watermark, 8, footerY, FireTheme.TEXT_MUTED);
        String copyright = lang.tr("fireclient.copyright");
        int copyrightW = this.textRenderer.getWidth(copyright);
        if (8 + this.textRenderer.getWidth(watermark) + 12 < this.width - copyrightW - 8) {
            context.drawTextWithShadow(this.textRenderer, copyright, this.width - copyrightW - 8, footerY, FireTheme.TEXT_MUTED);
        }
    }

    private void renderCompactLicenseCard(DrawContext context, LanguageManager lang) {
        int x = lockCardX;
        int y = lockCardY;
        int w = lockCardW;
        int h = lockCardH;
        int pad = 8;
        int innerW = Math.max(80, w - pad * 2);

        boolean checking = LicenseManager.getStatus() == LicenseManager.Status.CHECKING;
        int accentCol = checking ? 0xFFF59E0B : FireTheme.CRIMSON_BRIGHT;

        FireTheme.drawPanel(context, x, y, w, h, 0xEC11131B, checking ? 0xFF8C5B12 : FireTheme.CRIMSON);
        FireTheme.drawHorizontalGradient(context, x + 1, y + 1, w - 2, 2,
                checking ? 0xFFF59E0B : FireTheme.CRIMSON_BRIGHT,
                checking ? 0xFFD97706 : FireTheme.CRIMSON_DARK);

        int curY = y + 7;
        String title = this.textRenderer.trimToWidth(lang.tr("fireclient.license.locked_title"), innerW);
        context.drawTextWithShadow(this.textRenderer, title, x + pad, curY, accentCol);
        curY += 12;

        String reasonText = lang.tr(LicenseManager.getReasonTranslationKey());
        List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(reasonText), innerW);
        int maxLines = lockCardCompact ? 1 : 2;
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            context.drawTextWithShadow(this.textRenderer, lines.get(i), x + pad, curY, FireTheme.TEXT_SECONDARY);
            curY += 10;
        }

        // UUID recessed strip (lowercase, no hyphens)
        int uuidBoxY = (copyUuidButton != null ? copyUuidButton.getY() : (y + h - 26)) - 20;
        int uuidBoxH = 15;
        FireTheme.drawPanel(context, x + pad, uuidBoxY, innerW, uuidBoxH, 0xEE0A0C12, FireTheme.BORDER);
        String uuidDisplay = lang.tr("fireclient.license.uuid_inline", LicenseManager.getDisplayUuid());
        String trimmedUuid = this.textRenderer.trimToWidth(uuidDisplay, innerW - 8);
        context.drawTextWithShadow(this.textRenderer, trimmedUuid, x + pad + 4, uuidBoxY + 4, FireTheme.TEXT_PRIMARY);
    }

    private void renderTopRightBar(DrawContext context, int mouseX, int mouseY, FireClient fc, LanguageManager lang) {
        int barY = this.height < 240 ? 6 : 10;
        int boxH = this.height < 240 ? 18 : 22;
        int textY = barY + (boxH - this.textRenderer.fontHeight) / 2 + 1;
        int gap = 4;
        int rightX = this.width - 10;

        // 1. Options Gear quick button
        int optX = rightX - boxH;
        boolean optHover = inside(mouseX, mouseY, optX, barY, boxH, boxH);
        FireTheme.drawPanel(context, optX, barY, boxH, boxH,
                optHover ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL,
                optHover ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        FireTheme.drawGearIcon(context, optX + boxH / 2, barY + boxH / 2,
                optHover ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_SECONDARY);
        topBarZones.add(new QuickZone(optX, barY, boxH, boxH, () -> {
            if (this.client != null) {
                this.client.setScreen(new OptionsScreen(this, this.client.options));
            }
        }));

        // 2. Language quick toggle pill
        String langLabel = lang.getModeLabel();
        int langW = Math.max(28, this.textRenderer.getWidth(langLabel) + 10);
        int langX = optX - gap - langW;
        boolean langHover = inside(mouseX, mouseY, langX, barY, langW, boxH);
        FireTheme.drawPanel(context, langX, barY, langW, boxH,
                langHover ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL,
                langHover ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        context.drawCenteredTextWithShadow(this.textRenderer, langLabel, langX + langW / 2, textY, FireTheme.TEXT_PRIMARY);
        topBarZones.add(new QuickZone(langX, barY, langW, boxH, () -> {
            fc.getLanguageManager().cycleMode();
            fc.saveConfig();
            refreshButtonLabels();
        }));

        // 3. Mod Menu Grid quick button
        int modX = langX - gap - boxH;
        boolean modHover = inside(mouseX, mouseY, modX, barY, boxH, boxH);
        FireTheme.drawPanel(context, modX, barY, boxH, boxH,
                modHover ? FireTheme.CRIMSON : FireTheme.BG_CONTROL,
                modHover ? FireTheme.CRIMSON_BRIGHT : FireTheme.BORDER);
        FireTheme.drawGridIcon(context, modX + boxH / 2, barY + boxH / 2, FireTheme.TEXT_PRIMARY);
        topBarZones.add(new QuickZone(modX, barY, boxH, boxH, () -> {
            if (this.client != null) {
                this.client.setScreen(new FireClientScreen(this));
            }
        }));

        // 4. Player profile badge (shown when screen is wide enough)
        if (this.width >= 320) {
            String username = this.textRenderer.trimToWidth(fc.getPlayerDisplayName(), 90);
            int profileW = this.textRenderer.getWidth(username) + 24;
            int profileX = modX - gap - profileW;
            if (profileX > 8) {
                FireTheme.drawPanel(context, profileX, barY, profileW, boxH, FireTheme.BG_CONTROL, FireTheme.BORDER);
                FireTheme.drawPlayerBadgeIcon(context, profileX + 4, barY + (boxH - 12) / 2, 12);
                context.drawTextWithShadow(this.textRenderer, username, profileX + 20, textY, FireTheme.TEXT_PRIMARY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (QuickZone zone : topBarZones) {
                if (inside(mouseX, mouseY, zone.x, zone.y, zone.w, zone.h)) {
                    zone.action.run();
                    if (this.client != null && this.client.getSoundManager() != null) {
                        this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private record QuickZone(int x, int y, int w, int h, Runnable action) {
    }
}
