package com.fireclient.render;

/**
 * Duck interface mixed into Minecraft 1.21.4's LivingEntityRenderState so health,
 * maxHealth, and absorption are safely extracted in updateRenderState() and read
 * in render() without ever holding a LivingEntity reference during rendering.
 */
public interface HealthRenderStateAccess {

    void fireclient$setHealthData(boolean visible, float health, float maxHealth, float absorption);

    boolean fireclient$hasHealthData();

    float fireclient$getHealth();

    float fireclient$getMaxHealth();

    float fireclient$getAbsorption();
}
