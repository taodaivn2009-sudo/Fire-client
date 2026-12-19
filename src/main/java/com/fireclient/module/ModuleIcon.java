package com.fireclient.module;

import net.minecraft.client.gui.DrawContext;

/**
 * Pure 2D DrawContext vector icons for all FireClient Mod Menu cards.
 * Zero external textures required.
 */
public enum ModuleIcon {
    ZOOM,
    HITBOX,
    CROSSHAIR,
    SPRINT,
    ARMOR,
    POTION,
    FPS,
    PERFORMANCE,
    CPS,
    KEYSTROKES,
    COMBO,
    HIT_SOUND,
    TARGET_HUD,
    COORDS,
    DURABILITY,
    AUTO_TOOL,
    ITEM_COUNTER,
    DYNAMIC_FPS,
    ENTITY_CULLING,
    PARTICLES,
    AUTO_LOGIN,
    LOW_FIRE,
    HIT_COLOR,
    COOLDOWNS,
    TNT_TIMER,
    REACH_DISPLAY,
    NO_HURT_CAM,
    BLOCK_OVERLAY,
    TIME_WEATHER,
    SCOREBOARD_BOSSBAR,
    CHAT_CUSTOMIZER,
    TAB_PING,
    NAMETAG,
    SCROLLABLE_TOOLTIPS,
    PING_DISPLAY,
    DIRECTION_HUD,
    SYSTEM_HUD,
    AUTO_GG,
    SOUND_CHANGER,
    QUICK_RECONNECT,
    HEALTH_INDICATOR,
    WAYPOINTS,
    LIGHT_LEVEL,
    FREELOOK,
    FULLBRIGHT,
    ITEM_PHYSICS,
    MENU_BLUR,
    TOGGLE_SNEAK,
    AUTO_TEXT,
    GENERIC;

    /**
     * Renders a crisp minimalist 2D vector icon centered at (cx, cy).
     */
    public void render(DrawContext context, int cx, int cy, int color) {
        if (context == null) {
            return;
        }
        switch (this) {
            case ZOOM -> drawZoomIcon(context, cx, cy, color);
            case HITBOX -> drawHitboxIcon(context, cx, cy, color);
            case CROSSHAIR -> drawCrosshairIcon(context, cx, cy, color);
            case SPRINT -> drawSprintIcon(context, cx, cy, color);
            case ARMOR -> drawArmorIcon(context, cx, cy, color);
            case POTION -> drawPotionIcon(context, cx, cy, color);
            case FPS -> drawFpsIcon(context, cx, cy, color);
            case PERFORMANCE -> drawPerformanceIcon(context, cx, cy, color);
            case CPS -> drawCpsIcon(context, cx, cy, color);
            case KEYSTROKES -> drawKeystrokesIcon(context, cx, cy, color);
            case COMBO -> drawComboIcon(context, cx, cy, color);
            case HIT_SOUND -> drawSoundIcon(context, cx, cy, color);
            case TARGET_HUD -> drawTargetHudIcon(context, cx, cy, color);
            case COORDS -> drawCoordsIcon(context, cx, cy, color);
            case DURABILITY -> drawDurabilityIcon(context, cx, cy, color);
            case AUTO_TOOL -> drawAutoToolIcon(context, cx, cy, color);
            case ITEM_COUNTER -> drawItemCounterIcon(context, cx, cy, color);
            case DYNAMIC_FPS -> drawDynamicFpsIcon(context, cx, cy, color);
            case ENTITY_CULLING -> drawEntityCullingIcon(context, cx, cy, color);
            case PARTICLES -> drawParticlesIcon(context, cx, cy, color);
            case AUTO_LOGIN -> drawAutoLoginIcon(context, cx, cy, color);
            case LOW_FIRE -> drawLowFireIcon(context, cx, cy, color);
            case HIT_COLOR -> drawHitColorIcon(context, cx, cy, color);
            case COOLDOWNS -> drawCooldownsIcon(context, cx, cy, color);
            case TNT_TIMER -> drawTntTimerIcon(context, cx, cy, color);
            case REACH_DISPLAY -> drawReachDisplayIcon(context, cx, cy, color);
            case NO_HURT_CAM -> drawNoHurtCamIcon(context, cx, cy, color);
            case BLOCK_OVERLAY -> drawBlockOverlayIcon(context, cx, cy, color);
            case TIME_WEATHER -> drawTimeWeatherIcon(context, cx, cy, color);
            case SCOREBOARD_BOSSBAR -> drawScoreboardBossbarIcon(context, cx, cy, color);
            case CHAT_CUSTOMIZER -> drawChatCustomizerIcon(context, cx, cy, color);
            case TAB_PING -> drawTabPingIcon(context, cx, cy, color);
            case NAMETAG -> drawNametagIcon(context, cx, cy, color);
            case SCROLLABLE_TOOLTIPS -> drawScrollableTooltipsIcon(context, cx, cy, color);
            case PING_DISPLAY -> drawPingDisplayIcon(context, cx, cy, color);
            case DIRECTION_HUD -> drawDirectionHudIcon(context, cx, cy, color);
            case SYSTEM_HUD -> drawSystemHudIcon(context, cx, cy, color);
            case AUTO_GG -> drawAutoGgIcon(context, cx, cy, color);
            case SOUND_CHANGER -> drawSoundChangerIcon(context, cx, cy, color);
            case QUICK_RECONNECT -> drawQuickReconnectIcon(context, cx, cy, color);
            case HEALTH_INDICATOR -> drawHealthIndicatorIcon(context, cx, cy, color);
            case WAYPOINTS -> drawWaypointsIcon(context, cx, cy, color);
            case LIGHT_LEVEL -> drawLightLevelIcon(context, cx, cy, color);
            case FREELOOK -> drawFreelookIcon(context, cx, cy, color);
            case FULLBRIGHT -> drawFullbrightIcon(context, cx, cy, color);
            case ITEM_PHYSICS -> drawItemPhysicsIcon(context, cx, cy, color);
            case MENU_BLUR -> drawMenuBlurIcon(context, cx, cy, color);
            case TOGGLE_SNEAK -> drawToggleSneakIcon(context, cx, cy, color);
            case AUTO_TEXT -> drawAutoTextIcon(context, cx, cy, color);
            case GENERIC -> drawGenericIcon(context, cx, cy, color);
        }
    }

    private void drawZoomIcon(DrawContext ctx, int cx, int cy, int color) {
        int r = 7;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                double d = Math.hypot(dx, dy);
                if (d >= r - 1.6 && d <= r + 0.4) {
                    ctx.fill(cx - 2 + dx, cy - 2 + dy, cx - 1 + dx, cy - 1 + dy, color);
                }
            }
        }
        ctx.fill(cx - 5, cy - 2, cx + 2, cy - 1, color);
        ctx.fill(cx - 2, cy - 5, cx - 1, cy + 2, color);
        for (int i = 0; i < 6; i++) {
            ctx.fill(cx + 3 + i, cy + 3 + i, cx + 5 + i, cy + 5 + i, color);
        }
    }

    private void drawHitboxIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 9, cy - 6, 13, 13, color);
        ctx.drawBorder(cx - 4, cy - 10, 13, 13, color);
        for (int i = 0; i < 4; i++) {
            ctx.fill(cx - 9 + i, cy - 6 - i, cx - 8 + i, cy - 5 - i, color);
            ctx.fill(cx + 3 + i, cy - 6 - i, cx + 4 + i, cy - 5 - i, color);
            ctx.fill(cx + 3 + i, cy + 6 - i, cx + 4 + i, cy + 7 - i, color);
        }
    }

    private void drawCrosshairIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 10, cy - 1, cx - 3, cy + 1, color);
        ctx.fill(cx + 3, cy - 1, cx + 10, cy + 1, color);
        ctx.fill(cx - 1, cy - 10, cx + 1, cy - 3, color);
        ctx.fill(cx - 1, cy + 3, cx + 1, cy + 10, color);
        ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, color);
    }

    private void drawSprintIcon(DrawContext ctx, int cx, int cy, int color) {
        for (int i = 0; i < 6; i++) {
            ctx.fill(cx - 9 + i, cy - 6 + i, cx - 7 + i, cy - 4 + i, color);
            ctx.fill(cx - 9 + i, cy + 5 - i, cx - 7 + i, cy + 7 - i, color);
            ctx.fill(cx + 1 + i, cy - 6 + i, cx + 3 + i, cy - 4 + i, color);
            ctx.fill(cx + 1 + i, cy + 5 - i, cx + 3 + i, cy + 7 - i, color);
        }
    }

    private void drawArmorIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 9, cy - 7, cx - 4, cy - 2, color);
        ctx.fill(cx + 4, cy - 7, cx + 9, cy - 2, color);
        ctx.fill(cx - 5, cy - 8, cx - 2, cy - 5, color);
        ctx.fill(cx + 2, cy - 8, cx + 5, cy - 5, color);
        ctx.fill(cx - 5, cy - 5, cx + 5, cy + 7, color);
        ctx.fill(cx - 2, cy - 6, cx + 2, cy - 3, 0xCC14171F);
    }

    private void drawPotionIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 3, cy - 10, cx + 3, cy - 8, color);
        ctx.fill(cx - 2, cy - 8, cx + 2, cy - 4, color);
        ctx.fill(cx - 6, cy - 4, cx + 6, cy - 2, color);
        ctx.fill(cx - 7, cy - 2, cx + 7, cy + 6, color);
        ctx.fill(cx - 5, cy + 6, cx + 5, cy + 8, color);
        ctx.fill(cx - 4, cy - 1, cx - 2, cy + 3, 0x8814171F);
    }

    private void drawFpsIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 10, cy - 7, 20, 14, color);
        ctx.fill(cx - 7, cy + 1, cx - 4, cy + 4, color);
        ctx.fill(cx - 2, cy - 2, cx + 1, cy + 4, color);
        ctx.fill(cx + 3, cy - 5, cx + 6, cy + 4, color);
    }

    private void drawPerformanceIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 1, cy - 10, cx + 4, cy - 7, color);
        ctx.fill(cx - 3, cy - 7, cx + 2, cy - 4, color);
        ctx.fill(cx - 5, cy - 4, cx + 1, cy - 1, color);
        ctx.fill(cx - 6, cy - 1, cx + 6, cy + 1, color);
        ctx.fill(cx - 1, cy + 1, cx + 4, cy + 4, color);
        ctx.fill(cx - 3, cy + 4, cx + 2, cy + 7, color);
        ctx.fill(cx - 5, cy + 7, cx, cy + 10, color);
    }

    private void drawCpsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Mouse silhouette with left click highlight
        ctx.drawBorder(cx - 6, cy - 9, 12, 18, color);
        ctx.fill(cx - 5, cy - 8, cx, cy - 1, color);
        ctx.fill(cx, cy - 8, cx + 1, cy, color);
        ctx.fill(cx - 5, cy - 1, cx + 5, cy, color);
    }

    private void drawKeystrokesIcon(DrawContext ctx, int cx, int cy, int color) {
        // WASD keycaps cluster
        ctx.drawBorder(cx - 3, cy - 9, 7, 7, color);
        ctx.drawBorder(cx - 11, cy - 1, 7, 7, color);
        ctx.drawBorder(cx - 3, cy - 1, 7, 7, color);
        ctx.drawBorder(cx + 5, cy - 1, 7, 7, color);
        ctx.fill(cx - 10, cy + 7, cx + 11, cy + 9, color);
    }

    private void drawComboIcon(DrawContext ctx, int cx, int cy, int color) {
        // Crossed blade strike & chain spark
        for (int i = -7; i <= 7; i++) {
            ctx.fill(cx + i - 1, cy - i - 1, cx + i + 1, cy - i + 1, color);
        }
        ctx.fill(cx - 8, cy + 2, cx - 2, cy + 4, color);
        ctx.fill(cx - 4, cy + 2, cx - 2, cy + 8, color);
        ctx.fill(cx + 5, cy - 8, cx + 9, cy - 4, color);
    }

    private void drawSoundIcon(DrawContext ctx, int cx, int cy, int color) {
        // Speaker cone + sound waves
        ctx.fill(cx - 9, cy - 3, cx - 5, cy + 3, color);
        ctx.fill(cx - 5, cy - 5, cx - 2, cy + 5, color);
        ctx.fill(cx - 2, cy - 7, cx, cy + 7, color);
        ctx.fill(cx + 3, cy - 4, cx + 4, cy + 4, color);
        ctx.fill(cx + 6, cy - 7, cx + 8, cy + 7, color);
    }

    private void drawTargetHudIcon(DrawContext ctx, int cx, int cy, int color) {
        // HUD card with health bar
        ctx.drawBorder(cx - 10, cy - 7, 20, 14, color);
        ctx.fill(cx - 8, cy - 5, cx - 2, cy + 1, color);
        ctx.fill(cx, cy - 4, cx + 7, cy - 2, color);
        ctx.fill(cx, cy + 1, cx + 8, cy + 4, color);
    }

    private void drawCoordsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Compass needle inside circle
        ctx.drawBorder(cx - 8, cy - 8, 16, 16, color);
        ctx.fill(cx - 1, cy - 6, cx + 1, cy + 1, color);
        ctx.fill(cx - 2, cy - 1, cx + 2, cy + 2, color);
        ctx.fill(cx - 1, cy + 2, cx + 1, cy + 6, color);
    }

    private void drawDurabilityIcon(DrawContext ctx, int cx, int cy, int color) {
        // Shield/tool bar with durability meter underneath
        ctx.fill(cx - 6, cy - 8, cx + 6, cy - 5, color);
        ctx.fill(cx - 1, cy - 5, cx + 1, cy + 3, color);
        ctx.drawBorder(cx - 9, cy + 5, 18, 4, color);
        ctx.fill(cx - 8, cy + 6, cx + 4, cy + 8, color);
    }

    private void drawAutoToolIcon(DrawContext ctx, int cx, int cy, int color) {
        // Pickaxe head + diagonal handle
        ctx.fill(cx - 7, cy - 8, cx + 5, cy - 6, color);
        ctx.fill(cx + 3, cy - 6, cx + 7, cy - 2, color);
        ctx.fill(cx + 5, cy - 2, cx + 7, cy + 3, color);
        for (int i = 0; i < 10; i++) {
            ctx.fill(cx + 2 - i, cy - 4 + i, cx + 4 - i, cy - 2 + i, color);
        }
    }

    private void drawItemCounterIcon(DrawContext ctx, int cx, int cy, int color) {
        // 3x2 inventory slots grid
        ctx.drawBorder(cx - 9, cy - 7, 6, 6, color);
        ctx.drawBorder(cx - 2, cy - 7, 6, 6, color);
        ctx.drawBorder(cx + 5, cy - 7, 6, 6, color);
        ctx.drawBorder(cx - 9, cy + 1, 6, 6, color);
        ctx.fill(cx - 7, cy + 3, cx - 5, cy + 5, color);
        ctx.drawBorder(cx - 2, cy + 1, 13, 6, color);
    }

    private void drawDynamicFpsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Crescent moon / power-save gauge
        int r = 7;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                double d1 = Math.hypot(dx, dy);
                double d2 = Math.hypot(dx - 3.5, dy + 2.0);
                if (d1 <= r && d2 >= r - 1.5) {
                    ctx.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
                }
            }
        }
    }

    private void drawEntityCullingIcon(DrawContext ctx, int cx, int cy, int color) {
        // Eye outline with occluder wall
        ctx.drawBorder(cx - 9, cy - 4, 18, 8, color);
        ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, color);
        ctx.fill(cx - 8, cy + 6, cx + 8, cy + 8, color);
    }

    private void drawParticlesIcon(DrawContext ctx, int cx, int cy, int color) {
        // Sparkle cluster
        ctx.fill(cx - 2, cy - 8, cx + 1, cy - 5, color);
        ctx.fill(cx - 8, cy - 2, cx - 4, cy + 2, color);
        ctx.fill(cx + 2, cy - 3, cx + 7, cy + 2, color);
        ctx.fill(cx - 3, cy + 3, cx + 1, cy + 7, color);
        ctx.fill(cx + 5, cy + 5, cx + 8, cy + 8, color);
    }

    private void drawAutoLoginIcon(DrawContext ctx, int cx, int cy, int color) {
        // Padlock shackle + solid lock body with keyhole notch
        ctx.fill(cx - 4, cy - 9, cx + 4, cy - 7, color);
        ctx.fill(cx - 5, cy - 8, cx - 3, cy - 2, color);
        ctx.fill(cx + 3, cy - 8, cx + 5, cy - 2, color);
        ctx.drawBorder(cx - 8, cy - 2, 16, 11, color);
        ctx.fill(cx - 7, cy - 1, cx + 7, cy + 8, color);
        ctx.fill(cx - 1, cy + 1, cx + 1, cy + 5, 0xEE140707);
    }

    private void drawLowFireIcon(DrawContext ctx, int cx, int cy, int color) {
        // Compact low flame sitting below a horizontal sightline bar
        ctx.fill(cx - 9, cy - 6, cx + 9, cy - 4, color);
        ctx.fill(cx - 5, cy + 2, cx + 5, cy + 8, color);
        ctx.fill(cx - 3, cy - 1, cx + 3, cy + 2, color);
        ctx.fill(cx - 1, cy - 3, cx + 2, cy - 1, color);
        ctx.fill(cx - 2, cy + 4, cx + 2, cy + 7, 0xCC140707);
    }

    private void drawHitColorIcon(DrawContext ctx, int cx, int cy, int color) {
        // Diamond splash / color droplet with hit spark lines
        ctx.fill(cx - 1, cy - 8, cx + 2, cy - 5, color);
        ctx.fill(cx - 4, cy - 5, cx + 5, cy - 1, color);
        ctx.fill(cx - 6, cy - 1, cx + 7, cy + 4, color);
        ctx.fill(cx - 4, cy + 4, cx + 5, cy + 7, color);
        ctx.fill(cx - 2, cy + 7, cx + 3, cy + 9, color);
        ctx.fill(cx - 3, cy, cx - 1, cy + 3, 0xCC140707);
    }

    private void drawCooldownsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Hourglass / stopwatch timer
        ctx.fill(cx - 6, cy - 9, cx + 6, cy - 7, color);
        ctx.fill(cx - 6, cy + 7, cx + 6, cy + 9, color);
        ctx.fill(cx - 5, cy - 7, cx + 5, cy - 3, color);
        ctx.fill(cx - 2, cy - 3, cx + 2, cy + 3, color);
        ctx.fill(cx - 5, cy + 3, cx + 5, cy + 7, color);
        ctx.fill(cx - 2, cy - 6, cx + 2, cy - 4, 0xCC140707);
    }

    private void drawTntTimerIcon(DrawContext ctx, int cx, int cy, int color) {
        // TNT cube with lit fuse spark at top
        ctx.drawBorder(cx - 7, cy - 4, 14, 13, color);
        ctx.fill(cx - 6, cy - 3, cx + 6, cy, color);
        ctx.fill(cx - 6, cy + 4, cx + 6, cy + 8, color);
        ctx.fill(cx - 1, cy - 8, cx + 1, cy - 4, color);
        ctx.fill(cx + 1, cy - 9, cx + 4, cy - 7, color);
    }

    private void drawReachDisplayIcon(DrawContext ctx, int cx, int cy, int color) {
        // Horizontal measurement arrows between two endpoints
        ctx.fill(cx - 10, cy - 5, cx - 8, cy + 5, color);
        ctx.fill(cx + 8, cy - 5, cx + 10, cy + 5, color);
        ctx.fill(cx - 7, cy - 1, cx + 7, cy + 1, color);
        ctx.fill(cx - 6, cy - 3, cx - 4, cy - 1, color);
        ctx.fill(cx - 6, cy + 1, cx - 4, cy + 3, color);
        ctx.fill(cx + 4, cy - 3, cx + 6, cy - 1, color);
        ctx.fill(cx + 4, cy + 1, cx + 6, cy + 3, color);
    }

    private void drawNoHurtCamIcon(DrawContext ctx, int cx, int cy, int color) {
        // Stabilized camera frame with diagonal mute slash
        ctx.drawBorder(cx - 9, cy - 6, 18, 12, color);
        ctx.drawBorder(cx - 3, cy - 3, 6, 6, color);
        for (int i = -7; i <= 7; i++) {
            ctx.fill(cx + i, cy - i - 1, cx + i + 2, cy - i + 1, color);
        }
    }

    private void drawBlockOverlayIcon(DrawContext ctx, int cx, int cy, int color) {
        // Highlighted wireframe cube with subtle inner fill
        ctx.drawBorder(cx - 8, cy - 8, 16, 16, color);
        ctx.drawBorder(cx - 5, cy - 5, 10, 10, color);
        ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, (color & 0x00FFFFFF) | 0x66000000);
    }

    private void drawTimeWeatherIcon(DrawContext ctx, int cx, int cy, int color) {
        // Sun rays on left + crescent / cloud on right
        ctx.fill(cx - 6, cy - 6, cx, cy, color);
        ctx.fill(cx - 4, cy - 9, cx - 2, cy - 7, color);
        ctx.fill(cx - 9, cy - 4, cx - 7, cy - 2, color);
        ctx.fill(cx - 3, cy + 1, cx + 8, cy + 7, color);
        ctx.fill(cx, cy - 2, cx + 6, cy + 1, color);
    }

    private void drawScoreboardBossbarIcon(DrawContext ctx, int cx, int cy, int color) {
        // Top bossbar + right-aligned scoreboard panel
        ctx.fill(cx - 9, cy - 9, cx + 9, cy - 6, color);
        ctx.drawBorder(cx - 1, cy - 3, 10, 12, color);
        ctx.fill(cx + 1, cy - 1, cx + 7, cy + 1, color);
        ctx.fill(cx + 1, cy + 3, cx + 6, cy + 4, color);
        ctx.fill(cx + 1, cy + 6, cx + 7, cy + 7, color);
    }

    private void drawChatCustomizerIcon(DrawContext ctx, int cx, int cy, int color) {
        // Speech bubble with message lines
        ctx.drawBorder(cx - 9, cy - 8, 18, 13, color);
        ctx.fill(cx - 6, cy - 5, cx + 6, cy - 3, color);
        ctx.fill(cx - 6, cy - 1, cx + 3, cy + 1, color);
        ctx.fill(cx - 6, cy + 5, cx - 2, cy + 8, color);
    }

    private void drawTabPingIcon(DrawContext ctx, int cx, int cy, int color) {
        // Ascending signal bars with numeric indicator dot
        ctx.fill(cx - 8, cy + 3, cx - 5, cy + 8, color);
        ctx.fill(cx - 3, cy, cx, cy + 8, color);
        ctx.fill(cx + 2, cy - 4, cx + 5, cy + 8, color);
        ctx.fill(cx + 7, cy - 8, cx + 10, cy + 8, color);
    }

    private void drawNametagIcon(DrawContext ctx, int cx, int cy, int color) {
        // Floating name banner above player head silhouette
        ctx.drawBorder(cx - 9, cy - 9, 18, 6, color);
        ctx.fill(cx - 6, cy - 7, cx + 6, cy - 5, color);
        ctx.drawBorder(cx - 4, cy, 8, 8, color);
    }

    private void drawScrollableTooltipsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Tooltip frame with vertical scrollbar thumb + up/down arrows
        ctx.drawBorder(cx - 9, cy - 8, 14, 16, color);
        ctx.fill(cx - 6, cy - 5, cx + 2, cy - 3, color);
        ctx.fill(cx - 6, cy - 1, cx + 1, cy + 1, color);
        ctx.fill(cx - 6, cy + 3, cx + 2, cy + 5, color);
        ctx.fill(cx + 7, cy - 7, cx + 9, cy - 5, color);
        ctx.fill(cx + 7, cy - 3, cx + 9, cy + 3, color);
        ctx.fill(cx + 7, cy + 5, cx + 9, cy + 7, color);
    }

    private void drawPingDisplayIcon(DrawContext ctx, int cx, int cy, int color) {
        // HUD pill with ascending latency bars
        ctx.drawBorder(cx - 10, cy - 7, 20, 14, color);
        ctx.fill(cx - 7, cy + 2, cx - 5, cy + 5, color);
        ctx.fill(cx - 3, cy, cx - 1, cy + 5, color);
        ctx.fill(cx + 1, cy - 3, cx + 3, cy + 5, color);
        ctx.fill(cx + 5, cy - 5, cx + 7, cy + 5, color);
    }

    private void drawDirectionHudIcon(DrawContext ctx, int cx, int cy, int color) {
        // Horizontal sliding compass ruler with top center caret
        ctx.fill(cx - 2, cy - 8, cx + 3, cy - 6, color);
        ctx.fill(cx - 1, cy - 6, cx + 2, cy - 4, color);
        ctx.drawBorder(cx - 10, cy - 2, 20, 9, color);
        ctx.fill(cx - 6, cy, cx - 5, cy + 5, color);
        ctx.fill(cx, cy - 1, cx + 1, cy + 5, color);
        ctx.fill(cx + 5, cy, cx + 6, cy + 5, color);
    }

    private void drawSystemHudIcon(DrawContext ctx, int cx, int cy, int color) {
        // Stacked system telemetry card (clock / RAM / biome rows)
        ctx.drawBorder(cx - 9, cy - 8, 18, 16, color);
        ctx.fill(cx - 6, cy - 5, cx + 6, cy - 3, color);
        ctx.fill(cx - 6, cy - 1, cx + 4, cy + 1, color);
        ctx.fill(cx - 6, cy + 3, cx + 6, cy + 5, color);
    }

    private void drawAutoGgIcon(DrawContext ctx, int cx, int cy, int color) {
        // Trophy / star speech badge for end-of-game GG
        ctx.drawBorder(cx - 9, cy - 8, 18, 12, color);
        ctx.fill(cx - 6, cy - 5, cx - 1, cy - 3, color);
        ctx.fill(cx - 6, cy - 3, cx - 4, cy + 1, color);
        ctx.fill(cx - 6, cy, cx - 1, cy + 2, color);
        ctx.fill(cx + 1, cy - 5, cx + 6, cy - 3, color);
        ctx.fill(cx + 1, cy - 3, cx + 3, cy + 1, color);
        ctx.fill(cx + 1, cy, cx + 6, cy + 2, color);
        ctx.fill(cx - 3, cy + 4, cx + 1, cy + 8, color);
    }

    private void drawSoundChangerIcon(DrawContext ctx, int cx, int cy, int color) {
        // Audio equalizer sliders
        ctx.fill(cx - 7, cy - 8, cx - 5, cy + 8, color);
        ctx.fill(cx - 9, cy - 4, cx - 3, cy - 1, color);
        ctx.fill(cx - 1, cy - 8, cx + 1, cy + 8, color);
        ctx.fill(cx - 3, cy + 2, cx + 3, cy + 5, color);
        ctx.fill(cx + 5, cy - 8, cx + 7, cy + 8, color);
        ctx.fill(cx + 3, cy - 2, cx + 9, cy + 1, color);
    }

    private void drawQuickReconnectIcon(DrawContext ctx, int cx, int cy, int color) {
        // Circular refresh arrow
        ctx.fill(cx - 6, cy - 8, cx + 5, cy - 6, color);
        ctx.fill(cx - 8, cy - 6, cx - 6, cy + 6, color);
        ctx.fill(cx - 6, cy + 6, cx + 6, cy + 8, color);
        ctx.fill(cx + 6, cy, cx + 8, cy + 6, color);
        ctx.fill(cx + 3, cy - 9, cx + 8, cy - 4, color);
    }

    private void drawHealthIndicatorIcon(DrawContext ctx, int cx, int cy, int color) {
        // Pixel heart silhouette
        ctx.fill(cx - 7, cy - 6, cx - 2, cy - 2, color);
        ctx.fill(cx + 2, cy - 6, cx + 7, cy - 2, color);
        ctx.fill(cx - 8, cy - 4, cx + 8, cy + 1, color);
        ctx.fill(cx - 6, cy + 1, cx + 6, cy + 4, color);
        ctx.fill(cx - 4, cy + 4, cx + 4, cy + 6, color);
        ctx.fill(cx - 2, cy + 6, cx + 2, cy + 8, color);
    }

    private void drawWaypointsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Map pin marker with center cutout
        ctx.fill(cx - 5, cy - 9, cx + 5, cy - 1, color);
        ctx.fill(cx - 7, cy - 7, cx + 7, cy - 2, color);
        ctx.fill(cx - 4, cy - 1, cx + 4, cy + 3, color);
        ctx.fill(cx - 2, cy + 3, cx + 2, cy + 7, color);
        ctx.fill(cx - 1, cy + 7, cx + 1, cy + 9, color);
        ctx.fill(cx - 2, cy - 6, cx + 2, cy - 2, 0xCC140707);
    }

    private void drawLightLevelIcon(DrawContext ctx, int cx, int cy, int color) {
        // Spawn-check X mark inside ground tile frame
        ctx.drawBorder(cx - 9, cy - 9, 18, 18, color);
        for (int i = -6; i <= 6; i++) {
            ctx.fill(cx + i - 1, cy + i - 1, cx + i + 1, cy + i + 1, color);
            ctx.fill(cx + i - 1, cy - i - 1, cx + i + 1, cy - i + 1, color);
        }
    }

    private void drawFreelookIcon(DrawContext ctx, int cx, int cy, int color) {
        // 360 orbit ring around center eye
        ctx.drawBorder(cx - 9, cy - 5, 18, 10, color);
        ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, color);
        ctx.fill(cx - 4, cy - 8, cx + 4, cy - 7, color);
        ctx.fill(cx - 4, cy + 7, cx + 4, cy + 8, color);
    }

    private void drawFullbrightIcon(DrawContext ctx, int cx, int cy, int color) {
        // Radiant sun core + 8 beams
        ctx.fill(cx - 4, cy - 4, cx + 4, cy + 4, color);
        ctx.fill(cx - 1, cy - 9, cx + 1, cy - 6, color);
        ctx.fill(cx - 1, cy + 6, cx + 1, cy + 9, color);
        ctx.fill(cx - 9, cy - 1, cx - 6, cy + 1, color);
        ctx.fill(cx + 6, cy - 1, cx + 9, cy + 1, color);
        ctx.fill(cx - 7, cy - 7, cx - 5, cy - 5, color);
        ctx.fill(cx + 5, cy - 7, cx + 7, cy - 5, color);
        ctx.fill(cx - 7, cy + 5, cx - 5, cy + 7, color);
        ctx.fill(cx + 5, cy + 5, cx + 7, cy + 7, color);
    }

    private void drawItemPhysicsIcon(DrawContext ctx, int cx, int cy, int color) {
        // Flat dropped cube resting on ground line with falling trail
        ctx.fill(cx - 9, cy + 5, cx + 9, cy + 7, color);
        ctx.fill(cx - 6, cy + 1, cx + 6, cy + 4, color);
        ctx.fill(cx - 1, cy - 8, cx + 1, cy - 5, color);
        ctx.fill(cx - 1, cy - 3, cx + 1, cy - 1, color);
    }

    private void drawMenuBlurIcon(DrawContext ctx, int cx, int cy, int color) {
        // Frosted layered panes
        int soft = (color & 0x00FFFFFF) | 0x77000000;
        ctx.fill(cx - 9, cy - 7, cx + 3, cy + 5, soft);
        ctx.drawBorder(cx - 9, cy - 7, 12, 12, color);
        ctx.drawBorder(cx - 3, cy - 3, 12, 12, color);
        ctx.fill(cx - 1, cy - 1, cx + 7, cy + 7, (color & 0x00FFFFFF) | 0x44000000);
    }

    private void drawToggleSneakIcon(DrawContext ctx, int cx, int cy, int color) {
        // Downward crouch chevron + ground bar
        for (int i = 0; i < 6; i++) {
            ctx.fill(cx - 6 + i, cy - 6 + i, cx - 4 + i, cy - 4 + i, color);
            ctx.fill(cx + 4 - i, cy - 6 + i, cx + 6 - i, cy - 4 + i, color);
        }
        ctx.fill(cx - 8, cy + 4, cx + 8, cy + 7, color);
    }

    private void drawAutoTextIcon(DrawContext ctx, int cx, int cy, int color) {
        // Macro command prompt "/>" keycap
        ctx.drawBorder(cx - 9, cy - 7, 18, 14, color);
        for (int i = -3; i <= 3; i++) {
            ctx.fill(cx - 4 + i / 2, cy - i, cx - 2 + i / 2, cy - i + 1, color);
        }
        ctx.fill(cx + 1, cy - 3, cx + 6, cy - 1, color);
        ctx.fill(cx + 1, cy + 1, cx + 5, cy + 3, color);
    }

    private void drawGenericIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.drawBorder(cx - 7, cy - 7, 14, 14, color);
        ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, color);
    }
}
