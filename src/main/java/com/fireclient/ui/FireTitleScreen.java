package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/**
 * Custom Lunar Client-inspired Main Menu for FireClient (Minecraft 1.21.4).
 * Uses pure 2D DrawContext rendering with lightweight animated ember particles.
 */
public final class FireTitleScreen extends Screen {

    private final FireTheme.EmberBackground emberBackground = new FireTheme.EmberBackground();

    private FireButton singleplayerButton;
    private FireButton multiplayerButton;
    private FireButton fireClientSettingsButton;
    private FireButton optionsButton;
    private FireButton languageButton;
    private FireButton quitButton;

    public FireTitleScreen() {
        super(Text.literal("FireClient"));
    }

    @Override
    protected void init() {
        super.init();

        LanguageManager lang = FireClient.getInstance().getLanguageManager();

        int centerX = this.width / 2;
        int mainButtonWidth = 216;
        int mainButtonHeight = 26;
        int startY = Math.max(92, this.height / 2 - 26);
        int gap = 7;

        this.singleplayerButton = addDrawableChild(new FireButton(
                centerX - mainButtonWidth / 2,
                startY,
                mainButtonWidth,
                mainButtonHeight,
                lang.text("fireclient.title.singleplayer"),
                false,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new SelectWorldScreen(this));
                    }
                }
        ));

        this.multiplayerButton = addDrawableChild(new FireButton(
                centerX - mainButtonWidth / 2,
                startY + (mainButtonHeight + gap),
                mainButtonWidth,
                mainButtonHeight,
                lang.text("fireclient.title.multiplayer"),
                false,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new MultiplayerScreen(this));
                    }
                }
        ));

        this.fireClientSettingsButton = addDrawableChild(new FireButton(
                centerX - mainButtonWidth / 2,
                startY + (mainButtonHeight + gap) * 2,
                mainButtonWidth,
                mainButtonHeight,
                lang.text("fireclient.title.settings"),
                true,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new FireClientScreen(this));
                    }
                }
        ));

        // Compact bottom row: Options | Language (EN/VI) | Quit Game
        int compactY = startY + (mainButtonHeight + gap) * 3 + 8;
        int compactHeight = 22;
        int rowGap = 6;
        int optionsW = 66;
        int langW = 78;
        int quitW = 60;
        int totalRowW = optionsW + langW + quitW + rowGap * 2;
        int rowStartX = centerX - totalRowW / 2;

        this.optionsButton = addDrawableChild(new FireButton(
                rowStartX,
                compactY,
                optionsW,
                compactHeight,
                lang.text("fireclient.title.options"),
                false,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new OptionsScreen(this, this.client.options));
                    }
                }
        ));

        this.languageButton = addDrawableChild(new FireButton(
                rowStartX + optionsW + rowGap,
                compactY,
                langW,
                compactHeight,
                lang.text("fireclient.title.language", lang.getModeLabel()),
                false,
                () -> {
                    FireClient fc = FireClient.getInstance();
                    fc.getLanguageManager().cycleMode();
                    fc.saveConfig();
                    refreshButtonLabels();
                }
        ));

        this.quitButton = addDrawableChild(new FireButton(
                rowStartX + optionsW + rowGap + langW + rowGap,
                compactY,
                quitW,
                compactHeight,
                lang.text("fireclient.title.quit"),
                false,
                () -> {
                    if (this.client != null) {
                        this.client.scheduleStop();
                    }
                }
        ));
    }

    private void refreshButtonLabels() {
        LanguageManager lang = FireClient.getInstance().getLanguageManager();
        if (singleplayerButton != null) {
            singleplayerButton.setMessage(lang.text("fireclient.title.singleplayer"));
        }
        if (multiplayerButton != null) {
            multiplayerButton.setMessage(lang.text("fireclient.title.multiplayer"));
        }
        if (fireClientSettingsButton != null) {
            fireClientSettingsButton.setMessage(lang.text("fireclient.title.settings"));
        }
        if (optionsButton != null) {
            optionsButton.setMessage(lang.text("fireclient.title.options"));
        }
        if (languageButton != null) {
            languageButton.setMessage(lang.text("fireclient.title.language", lang.getModeLabel()));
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

        LanguageManager lang = FireClient.getInstance().getLanguageManager();
        int centerX = this.width / 2;
        int bannerY = Math.max(30, this.height / 2 - 86);

        // Centered bold FIRECLIENT banner with stylized fire accent and 1.21.4 badge
        String brand = lang.tr("fireclient.brand");
        float scale = 2.4f;
        int brandWidth = Math.round(this.textRenderer.getWidth(brand) * scale);

        context.getMatrices().push();
        context.getMatrices().translate(centerX - brandWidth / 2.0f, bannerY, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        context.drawTextWithShadow(this.textRenderer, brand, 0, 0, FireTheme.TEXT_PRIMARY);
        context.getMatrices().pop();

        // Fire accent underline below brand title
        int lineWidth = Math.max(96, brandWidth + 16);
        int lineY = bannerY + Math.round(this.textRenderer.fontHeight * scale) + 5;
        FireTheme.drawFireAccentBar(context, centerX - lineWidth / 2, lineY, lineWidth, 2);

        // Version badge centered beneath underline
        String versionBadge = lang.tr("fireclient.version_badge");
        int badgeW = this.textRenderer.getWidth(versionBadge) + 12;
        int badgeH = 14;
        int badgeX = centerX - badgeW / 2;
        int badgeY = lineY + 7;
        FireTheme.drawPanel(context, badgeX, badgeY, badgeW, badgeH, 0xD81B1210, FireTheme.FIRE_START);
        context.drawCenteredTextWithShadow(this.textRenderer, versionBadge, centerX, badgeY + 3, 0xFFFF9A66);

        // Render FireButtons
        super.render(context, mouseX, mouseY, delta);

        // Bottom-left watermark & bottom-right version/copyright
        int footerY = this.height - 14;
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.watermark"), 10, footerY, FireTheme.TEXT_SECONDARY);
        String copyright = lang.tr("fireclient.copyright");
        int copyrightW = this.textRenderer.getWidth(copyright);
        context.drawTextWithShadow(this.textRenderer, copyright, this.width - copyrightW - 10, footerY, FireTheme.TEXT_SECONDARY);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
