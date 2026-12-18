package com.fireclient.module.impl;

import com.fireclient.FireClient;
import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Hit Sound module: plays a customizable client-side audio cue whenever the player hits a target.
 */
public final class HitSoundModule extends Module {

    public static final String SOUND_ORB = "orb";
    public static final String SOUND_ARROW = "arrow";
    public static final String SOUND_PLING = "pling";
    public static final String SOUND_CRIT = "crit";
    public static final String SOUND_ANVIL = "anvil";
    public static final String SOUND_BELL = "bell";

    private final ModeSetting soundType;
    private final NumberSetting volume;
    private final NumberSetting pitch;

    private long lastSoundTimeMs = 0L;

    public HitSoundModule() {
        super(
                "hit_sound",
                "fireclient.module.hit_sound.name",
                "fireclient.module.hit_sound.desc",
                ModuleCategory.COMBAT,
                ModuleIcon.HIT_SOUND,
                Keybind.none(),
                false
        );

        this.soundType = addSetting(new ModeSetting(
                "sound_type",
                "fireclient.setting.hit_sound.type",
                "fireclient.setting.hit_sound.type",
                SOUND_ORB,
                SOUND_ORB,
                SOUND_ARROW,
                SOUND_PLING,
                SOUND_CRIT,
                SOUND_ANVIL,
                SOUND_BELL
        ));
        this.volume = addSetting(new NumberSetting(
                "volume",
                "fireclient.setting.hit_sound.volume",
                0.8,
                0.1,
                2.0,
                0.1,
                false
        ));
        this.pitch = addSetting(new NumberSetting(
                "pitch",
                "fireclient.setting.hit_sound.pitch",
                1.2,
                0.5,
                2.0,
                0.1,
                false
        ));
    }

    @Override
    public void onInit(FireClient client) {
        if (client != null && client.getEventManager() != null) {
            client.getEventManager().registerEntityAttackListener(this::onAttackEntity);
        }
    }

    private void onAttackEntity(MinecraftClient client, Entity target) {
        if (!isEnabled() || client == null || client.getSoundManager() == null) {
            return;
        }
        if (!(target instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastSoundTimeMs < 110L) {
            return;
        }
        lastSoundTimeMs = now;

        SoundEvent event = resolveSound();
        client.getSoundManager().play(PositionedSoundInstance.master(event, pitch.getFloatValue(), volume.getFloatValue()));
    }

    private SoundEvent resolveSound() {
        return switch (soundType.getValue()) {
            case SOUND_ARROW -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            case SOUND_PLING -> SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
            case SOUND_CRIT -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
            case SOUND_ANVIL -> SoundEvents.BLOCK_ANVIL_LAND;
            case SOUND_BELL -> SoundEvents.BLOCK_BELL_USE;
            default -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
        };
    }
}
