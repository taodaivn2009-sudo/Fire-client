package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;

/**
 * Scoreboard & Bossbar Customizer module.
 * - Scoreboard: hide red right-hand scores, hide black background, hide completely, or scale (0.5x - 1.5x).
 * - Bossbar: default, hide completely, hide health bar only, or hide bossbar text only.
 */
public final class ScoreboardBossbarModule extends Module {

    public static final String BOSSBAR_DEFAULT = "default";
    public static final String BOSSBAR_HIDE_ALL = "hide_all";
    public static final String BOSSBAR_HIDE_BAR = "hide_bar";
    public static final String BOSSBAR_HIDE_TEXT = "hide_text";

    private final BooleanSetting hideScoreboard;
    private final BooleanSetting hideScores;
    private final BooleanSetting hideScoreboardBackground;
    private final NumberSetting scoreboardScale;
    private final ModeSetting bossbarMode;

    public ScoreboardBossbarModule() {
        super(
                "scoreboard_bossbar",
                "fireclient.module.scoreboard_bossbar.name",
                "fireclient.module.scoreboard_bossbar.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.SCOREBOARD_BOSSBAR,
                Keybind.none(),
                false
        );

        this.hideScoreboard = addSetting(new BooleanSetting(
                "hide_scoreboard",
                "fireclient.setting.scoreboard_bossbar.hide_scoreboard",
                false
        ));
        this.hideScores = addSetting(new BooleanSetting(
                "hide_scores",
                "fireclient.setting.scoreboard_bossbar.hide_scores",
                true
        ));
        this.hideScoreboardBackground = addSetting(new BooleanSetting(
                "hide_scoreboard_bg",
                "fireclient.setting.scoreboard_bossbar.hide_scoreboard_bg",
                false
        ));
        this.scoreboardScale = addSetting(new NumberSetting(
                "scoreboard_scale",
                "fireclient.setting.scoreboard_bossbar.scoreboard_scale",
                1.0,
                0.5,
                1.5,
                0.05,
                false,
                "x"
        ));
        this.bossbarMode = addSetting(new ModeSetting(
                "bossbar_mode",
                "fireclient.setting.scoreboard_bossbar.bossbar_mode",
                "fireclient.setting.scoreboard_bossbar.bossbar",
                BOSSBAR_DEFAULT,
                BOSSBAR_DEFAULT,
                BOSSBAR_HIDE_ALL,
                BOSSBAR_HIDE_BAR,
                BOSSBAR_HIDE_TEXT
        ));
    }

    public boolean shouldHideScoreboard() {
        return isEnabled() && hideScoreboard.isEnabled();
    }

    public boolean shouldHideScores() {
        return isEnabled() && hideScores.isEnabled();
    }

    public boolean shouldHideScoreboardBackground() {
        return isEnabled() && hideScoreboardBackground.isEnabled();
    }

    public float getScoreboardScale() {
        if (!isEnabled()) {
            return 1.0f;
        }
        return Math.max(0.5f, Math.min(1.5f, scoreboardScale.getFloatValue()));
    }

    public boolean shouldHideBossbarAll() {
        return isEnabled() && bossbarMode.is(BOSSBAR_HIDE_ALL);
    }

    public boolean shouldHideBossbarBar() {
        return isEnabled() && bossbarMode.is(BOSSBAR_HIDE_BAR);
    }

    public boolean shouldHideBossbarText() {
        return isEnabled() && bossbarMode.is(BOSSBAR_HIDE_TEXT);
    }
}
