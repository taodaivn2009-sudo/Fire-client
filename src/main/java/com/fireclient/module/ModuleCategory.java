package com.fireclient.module;

/**
 * Extensible category taxonomy for FireClient modules.
 * Add new categories here to automatically expose new filter pills in the Mod Menu.
 */
public enum ModuleCategory {
    ALL("all", "fireclient.category.all"),
    PVP("pvp", "fireclient.category.pvp"),
    HUD("hud", "fireclient.category.hud"),
    VISUAL("visual", "fireclient.category.visual"),
    MISC("misc", "fireclient.category.misc");

    private final String id;
    private final String translationKey;

    ModuleCategory(String id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return translationKey;
    }
}
