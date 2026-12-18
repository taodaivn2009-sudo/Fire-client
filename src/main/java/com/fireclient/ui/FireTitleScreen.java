package com.fireclient.ui;

import com.fireclient.FireClient;
import com.fireclient.i18n.LanguageManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Feather Client-inspired Main Menu for FireClient (Minecraft 1.21.4).
 * Features top-right profile & quick utility bar, centered emblem + wordmark,
 * stacked dark menu buttons, vibrant crimson FireClient Settings CTA, and Quit Game.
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

    public FireTitleScreen() {
        super(Text.literal("FireClient"));
    }

    @Override
    protected void init() {
        super.init();

        LanguageManager lang = FireClient.getInstance().getLanguageManager();

        int centerX = this.width / 2;
        int btnW = 206;
        int btnH = 26;
        int gap = 7;
        int startY = Math.max(94, this.height / 2 - 44);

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

        // Vibrant Feather-style Crimson gradient CTA button
        this.fireClientSettingsButton = addDrawableChild(new FireButton(
                centerX - btnW / 2,
                startY + (btnH + gap) * 4 + 3,
                btnW,
                btnH + 2,
                lang.text("fireclient.title.settings"),
                FireButton.Style.CRIMSON,
                () -> {
                    if (this.client != null) {
                        this.client.setScreen(new FireClientScreen(this));
                    }
                }
        ));

        int quitW = 104;
        int quitY = Math.min(this.height - 38, startY + (btnH + gap) * 5 + 16);
        this.quitButton = addDrawableChild(new FireButton(
                centerX - quitW / 2,
                quitY,
                quitW,
                20,
                lang.text("fireclient.title.quit"),
                FireButton.Style.SUBTLE_DANGER,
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

        // Top-right Feather utility bar (Profile badge + Quick icon buttons)
        renderTopRightBar(context, mouseX, mouseY, fc, lang);

        // Centered Feather-style emblem + FIRECLIENT wordmark
        int centerX = this.width / 2;
        int headerY = Math.max(36, this.height / 2 - 96);

        String brandLeft = "FIRE";
        String brandRight = "CLIENT";
        float scale = 1.65f;
        int wordW = Math.round((this.textRenderer.getWidth(brandLeft + " " + brandRight)) * scale);
        int emblemRadius = 11;
        int lockupW = emblemRadius * 2 + 12 + wordW;
        int startX = centerX - lockupW / 2;

        FireTheme.drawEmblem(context, startX + emblemRadius, headerY + 9, emblemRadius);

        context.getMatrices().push();
        context.getMatrices().translate(startX + emblemRadius * 2 + 10, headerY + 2, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        context.drawTextWithShadow(this.textRenderer, brandLeft, 0, 0, FireTheme.TEXT_PRIMARY);
        int leftW = this.textRenderer.getWidth(brandLeft + " ");
        context.drawTextWithShadow(this.textRenderer, brandRight, leftW, 0, FireTheme.TEXT_SECONDARY);
        context.getMatrices().pop();

        // Render buttons
        super.render(context, mouseX, mouseY, delta);

        // Quiet bottom watermark & copyright
        int footerY = this.height - 14;
        context.drawTextWithShadow(this.textRenderer, lang.tr("fireclient.watermark"), 10, footerY, FireTheme.TEXT_MUTED);
        String copyright = lang.tr("fireclient.copyright");
        int copyrightW = this.textRenderer.getWidth(copyright);
        context.drawTextWithShadow(this.textRenderer, copyright, this.width - copyrightW - 10, footerY, FireTheme.TEXT_MUTED);
    }

    private void renderTopRightBar(DrawContext context, int mouseX, int mouseY, FireClient fc, LanguageManager lang) {
        int barY = 10;
        int boxH = 22;
        int gap = 5;
        int rightX = this.width - 12;

        // 1. Options Gear quick button
        int optX = rightX - boxH;
        boolean optHover = inside(mouseX, mouseY, optX, barY, boxH, boxH);
        FireTheme.drawPanel(context, optX, barY, boxH, boxH, optHover ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL, optHover ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        FireTheme.drawGearIcon(context, optX + boxH / 2, barY + boxH / 2, optHover ? FireTheme.TEXT_PRIMARY : FireTheme.TEXT_SECONDARY);
        topBarZones.add(new QuickZone(optX, barY, boxH, boxH, () -> {
            if (this.client != null) {
                this.client.setScreen(new OptionsScreen(this, this.client.options));
            }
        }));

        // 2. Language quick toggle pill
        String langLabel = lang.getModeLabel();
        int langW = Math.max(32, this.textRenderer.getWidth(langLabel) + 12);
        int langX = optX - gap - langW;
        boolean langHover = inside(mouseX, mouseY, langX, barY, langW, boxH);
        FireTheme.drawPanel(context, langX, barY, langW, boxH, langHover ? FireTheme.BG_CONTROL_HOVER : FireTheme.BG_CONTROL, langHover ? FireTheme.BORDER_HOVER : FireTheme.BORDER);
        context.drawCenteredTextWithShadow(this.textRenderer, langLabel, langX + langW / 2, barY + 7, FireTheme.TEXT_PRIMARY);
        topBarZones.add(new QuickZone(langX, barY, langW, boxH, () -> {
            fc.getLanguageManager().cycleMode();
            fc.saveConfig();
            refreshButtonLabels();
        }));

        // 3. Mod Menu Grid quick button
        int modX = langX - gap - boxH;
        boolean modHover = inside(mouseX, mouseY, modX, barY, boxH, boxH);
        FireTheme.drawPanel(context, modX, barY, boxH, boxH, modHover ? FireTheme.CRIMSON : FireTheme.BG_CONTROL, modHover ? FireTheme.CRIMSON_BRIGHT : FireTheme.BORDER);
        FireTheme.drawGridIcon(context, modX + boxH / 2, barY + boxH / 2, FireTheme.TEXT_PRIMARY);
        topBarZones.add(new QuickZone(modX, barY, boxH, boxH, () -> {
            if (this.client != null) {
                this.client.setScreen(new FireClientScreen(this));
            }
        }));

        // 4. Player profile badge
        String username = fc.getPlayerDisplayName();
        int profileW = this.textRenderer.getWidth(username) + 28;
        int profileX = modX - gap - profileW;
        FireTheme.drawPanel(context, profileX, barY, profileW, boxH, FireTheme.BG_CONTROL, FireTheme.BORDER);
        FireTheme.drawPlayerBadgeIcon(context, profileX + 4, barY + 4, 14);
        context.drawTextWithShadow(this.textRenderer, username, profileX + 22, barY + 7, FireTheme.TEXT_PRIMARY);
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
