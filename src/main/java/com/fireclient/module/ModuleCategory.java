package com.fireclient.module;

/**
 * Extensible category taxonomy for FireClient modules.
 * Covers Combat, Survival, Visual, Performance, and HUD categories in the Mod Menu.
 */
public enum ModuleCategory {
    ALL("all", "fireclient.category.all"),
    COMBAT("combat", "fireclient.category.combat"),
    SURVIVAL("survival", "fireclient.category.survival"),
    VISUAL("visual", "fireclient.category.visual"),
    PERFORMANCE("performance", "fireclient.category.performance"),
    HUD("hud", "fireclient.category.hud"),
    UTILITY("utility", "fireclient.category.utility");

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
