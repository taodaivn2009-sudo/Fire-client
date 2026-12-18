package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.NumberSetting;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Granular sound volume manager for noisy gameplay sound groups:
 * Nether Portal, Rain & Thunder, Villagers, Explosions (TNT/Creeper), and Arrows/Combat.
 */
public final class SoundChangerModule extends Module {

    private final NumberSetting netherPortalVolume;
    private final NumberSetting weatherVolume;
    private final NumberSetting villagersVolume;
    private final NumberSetting explosionsVolume;
    private final NumberSetting combatVolume;

    public SoundChangerModule() {
        super(
                "sound_changer",
                "fireclient.module.sound_changer.name",
                "fireclient.module.sound_changer.desc",
                ModuleCategory.UTILITY,
                ModuleIcon.SOUND_CHANGER,
                Keybind.none(),
                false
        );

        this.netherPortalVolume = addSetting(new NumberSetting(
                "nether_portal",
                "fireclient.setting.sound_changer.nether_portal",
                100.0,
                0.0,
                100.0,
                5.0,
                true,
                "%"
        ));
        this.weatherVolume = addSetting(new NumberSetting(
                "weather",
                "fireclient.setting.sound_changer.weather",
                100.0,
                0.0,
                100.0,
                5.0,
                true,
                "%"
        ));
        this.villagersVolume = addSetting(new NumberSetting(
                "villagers",
                "fireclient.setting.sound_changer.villagers",
                100.0,
                0.0,
                100.0,
                5.0,
                true,
                "%"
        ));
        this.explosionsVolume = addSetting(new NumberSetting(
                "explosions",
                "fireclient.setting.sound_changer.explosions",
                100.0,
                0.0,
                100.0,
                5.0,
                true,
                "%"
        ));
        this.combatVolume = addSetting(new NumberSetting(
                "combat",
                "fireclient.setting.sound_changer.combat",
                100.0,
                0.0,
                100.0,
                5.0,
                true,
                "%"
        ));
    }

    /**
     * Returns the configured volume multiplier in [0.0, 1.0] for the given SoundInstance.
     */
    public float getVolumeMultiplier(@Nullable SoundInstance sound) {
        if (!isEnabled() || sound == null) {
            return 1.0f;
        }
        Identifier id = sound.getId();
        String path = id != null ? id.getPath() : "";

        if (isNetherPortalSound(path)) {
            return clampRatio(netherPortalVolume.getFloatValue() / 100.0f);
        }
        if (isWeatherSound(sound, path)) {
            return clampRatio(weatherVolume.getFloatValue() / 100.0f);
        }
        if (isVillagerSound(path)) {
            return clampRatio(villagersVolume.getFloatValue() / 100.0f);
        }
        if (isExplosionSound(path)) {
            return clampRatio(explosionsVolume.getFloatValue() / 100.0f);
        }
        if (isCombatSound(path)) {
            return clampRatio(combatVolume.getFloatValue() / 100.0f);
        }
        return 1.0f;
    }

    private static boolean isNetherPortalSound(String path) {
        return path.startsWith("block.portal.");
    }

    private static boolean isWeatherSound(SoundInstance sound, String path) {
        return sound.getCategory() == SoundCategory.WEATHER
                || path.startsWith("weather.rain")
                || path.startsWith("entity.lightning_bolt.");
    }

    private static boolean isVillagerSound(String path) {
        return path.startsWith("entity.villager.")
                || path.startsWith("entity.wandering_trader.");
    }

    private static boolean isExplosionSound(String path) {
        return path.contains("explode")
                || path.equals("entity.tnt.primed")
                || path.equals("entity.creeper.primed")
                || path.startsWith("entity.wind_charge.wind_burst");
    }

    private static boolean isCombatSound(String path) {
        return path.startsWith("entity.arrow.")
                || path.startsWith("entity.player.attack.")
                || path.startsWith("item.crossbow.")
                || path.startsWith("item.shield.")
                || path.startsWith("item.trident.")
                || path.equals("entity.snowball.throw")
                || path.equals("entity.egg.throw")
                || path.startsWith("entity.fishing_bobber.");
    }

    private static float clampRatio(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return 1.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
