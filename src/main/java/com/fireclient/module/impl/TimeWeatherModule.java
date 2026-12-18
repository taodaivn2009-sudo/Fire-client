package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.Module;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.ModeSetting;
import com.fireclient.setting.NumberSetting;

/**
 * Client-only Time & Weather Changer module (sends zero packets).
 * Hooks ClientWorld.Properties#getTimeOfDay and World#getRainGradient / getThunderGradient
 * (strictly on ClientWorld instances).
 */
public final class TimeWeatherModule extends Module {

    public static final String TIME_DEFAULT = "default";
    public static final String TIME_DAY = "day";
    public static final String TIME_NOON = "noon";
    public static final String TIME_SUNSET = "sunset";
    public static final String TIME_NIGHT = "night";
    public static final String TIME_CUSTOM = "custom";

    public static final String WEATHER_DEFAULT = "default";
    public static final String WEATHER_CLEAR = "clear";
    public static final String WEATHER_RAIN = "rain";
    public static final String WEATHER_THUNDER = "thunder";

    private final ModeSetting timeMode;
    private final NumberSetting customTime;
    private final ModeSetting weatherMode;

    public TimeWeatherModule() {
        super(
                "time_weather",
                "fireclient.module.time_weather.name",
                "fireclient.module.time_weather.desc",
                ModuleCategory.VISUAL,
                ModuleIcon.TIME_WEATHER,
                Keybind.none(),
                false
        );

        this.timeMode = addSetting(new ModeSetting(
                "time_mode",
                "fireclient.setting.time_weather.time_mode",
                "fireclient.setting.time_weather.time",
                TIME_DAY,
                TIME_DEFAULT,
                TIME_DAY,
                TIME_NOON,
                TIME_SUNSET,
                TIME_NIGHT,
                TIME_CUSTOM
        ));
        this.customTime = addSetting(new NumberSetting(
                "custom_time",
                "fireclient.setting.time_weather.custom_time",
                6000.0,
                0.0,
                24000.0,
                100.0,
                true
        ));
        this.weatherMode = addSetting(new ModeSetting(
                "weather_mode",
                "fireclient.setting.time_weather.weather_mode",
                "fireclient.setting.time_weather.weather",
                WEATHER_DEFAULT,
                WEATHER_DEFAULT,
                WEATHER_CLEAR,
                WEATHER_RAIN,
                WEATHER_THUNDER
        ));
    }

    public boolean shouldOverrideTime() {
        return isEnabled() && !timeMode.is(TIME_DEFAULT);
    }

    public long getOverrideTimeOfDay() {
        return switch (timeMode.getValue()) {
            case TIME_DAY -> 1000L;
            case TIME_NOON -> 6000L;
            case TIME_SUNSET -> 12500L;
            case TIME_NIGHT -> 18000L;
            case TIME_CUSTOM -> Math.max(0L, Math.min(24000L, customTime.getIntValue()));
            default -> 6000L;
        };
    }

    public boolean shouldOverrideWeather() {
        return isEnabled() && !weatherMode.is(WEATHER_DEFAULT);
    }

    public float getRainGradient() {
        return switch (weatherMode.getValue()) {
            case WEATHER_CLEAR -> 0.0f;
            case WEATHER_RAIN, WEATHER_THUNDER -> 1.0f;
            default -> 0.0f;
        };
    }

    public float getThunderGradient() {
        return weatherMode.is(WEATHER_THUNDER) ? 1.0f : 0.0f;
    }
}
