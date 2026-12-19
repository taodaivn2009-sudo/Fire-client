package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Draggable Reach Display PvP HUD measuring exact distance from player eye position
 * (getCameraPosVec) to the impact point on the target (EntityHitResult#getPos).
 * Automatically resets to 0.00 blocks (or hides when configured) after 3 seconds out of combat.
 */
public final class ReachDisplayModule extends HudModule {

    private static final long TIMEOUT_MS = 3_000L;

    private final BooleanSetting hideWhenIdle;
    private final ColorSetting textColor;

    private double lastReachBlocks = 0.0;
    private long lastHitTimeMs = 0L;

    public ReachDisplayModule() {
        super(
                "reach_display",
                "fireclient.module.reach_display.name",
                "fireclient.module.reach_display.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.REACH_DISPLAY,
                Keybind.none(),
                false,
                0.015,
                0.35
        );

        this.hideWhenIdle = addSetting(new BooleanSetting(
                "hide_when_idle",
                "fireclient.setting.reach_display.hide_when_idle",
                false
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.reach_display.text_color",
                255, 255, 255, 255
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerDisconnectListener(mc -> resetReach());
        }
    }

    public void onEntityAttackHit(MinecraftClient client, Entity target, @Nullable EntityHitResult hitResult) {
        if (!isEnabled() || client == null || client.player == null || target == null) {
            return;
        }
        float tickDelta = client.getRenderTickCounter() != null
                ? client.getRenderTickCounter().getTickDelta(true)
                : 1.0f;
        Vec3d eyePos = client.player.getCameraPosVec(tickDelta);
        Vec3d hitPos = null;
        if (hitResult != null && hitResult.getPos() != null) {
            hitPos = hitResult.getPos();
        } else if (client.crosshairTarget instanceof EntityHitResult crosshairHit && crosshairHit.getPos() != null) {
            hitPos = crosshairHit.getPos();
        } else {
            Box box = target.getBoundingBox();
            double cx = MathHelper.clamp(eyePos.x, box.minX, box.maxX);
            double cy = MathHelper.clamp(eyePos.y, box.minY, box.maxY);
            double cz = MathHelper.clamp(eyePos.z, box.minZ, box.maxZ);
            hitPos = new Vec3d(cx, cy, cz);
        }

        double dist = eyePos.distanceTo(hitPos);
        if (!Double.isNaN(dist) && !Double.isInfinite(dist) && dist >= 0.0 && dist <= 12.0) {
            this.lastReachBlocks = dist;
            this.lastHitTimeMs = System.currentTimeMillis();
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!isEnabled()) {
            return;
        }
        if (lastReachBlocks > 0.0 && (System.currentTimeMillis() - lastHitTimeMs) > TIMEOUT_MS) {
            lastReachBlocks = 0.0;
        }
    }

    @Override
    public void onDisable() {
        resetReach();
    }

    private void resetReach() {
        this.lastReachBlocks = 0.0;
        this.lastHitTimeMs = 0L;
    }

    private boolean isCombatActive() {
        return lastReachBlocks > 0.0 && (System.currentTimeMillis() - lastHitTimeMs) <= TIMEOUT_MS;
    }

    private String formatLabel(double reach) {
        return String.format(Locale.ROOT, "%.2f blocks", Math.max(0.0, reach));
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        String sample = formatLabel(2.84);
        int w = client != null && client.textRenderer != null ? client.textRenderer.getWidth(sample) : 64;
        return Math.max(66, w + 16);
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        return 18;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null || client.textRenderer == null) {
            return;
        }
        boolean active = isCombatActive();
        if (!editing && !active && hideWhenIdle.isEnabled()) {
            return;
        }

        int w = getBaseWidth(client);
        int h = getBaseHeight(client);
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }

        double shownReach = editing && !active ? 2.84 : (active ? lastReachBlocks : 0.0);
        String label = formatLabel(shownReach);
        int textY = (h - client.textRenderer.fontHeight) / 2 + 1;
        int col = (active || editing) ? resolveHudTextColor(textColor) : FireTheme.textMuted();
        context.drawCenteredTextWithShadow(client.textRenderer, label, w / 2, textY, col);
    }
}
