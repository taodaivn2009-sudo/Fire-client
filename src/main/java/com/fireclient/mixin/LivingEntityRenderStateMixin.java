package com.fireclient.mixin;

import com.fireclient.render.HealthRenderStateAccess;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Stores extracted LivingEntity health metrics on LivingEntityRenderState for Minecraft 1.21.4.
 */
@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements HealthRenderStateAccess {

    @Unique
    private boolean fireclient$hasHealthData = false;

    @Unique
    private float fireclient$health = 0.0f;

    @Unique
    private float fireclient$maxHealth = 20.0f;

    @Unique
    private float fireclient$absorption = 0.0f;

    @Override
    public void fireclient$setHealthData(boolean visible, float health, float maxHealth, float absorption) {
        this.fireclient$hasHealthData = visible;
        this.fireclient$health = health;
        this.fireclient$maxHealth = maxHealth;
        this.fireclient$absorption = absorption;
    }

    @Override
    public boolean fireclient$hasHealthData() {
        return this.fireclient$hasHealthData;
    }

    @Override
    public float fireclient$getHealth() {
        return this.fireclient$health;
    }

    @Override
    public float fireclient$getMaxHealth() {
        return this.fireclient$maxHealth;
    }

    @Override
    public float fireclient$getAbsorption() {
        return this.fireclient$absorption;
    }
}
