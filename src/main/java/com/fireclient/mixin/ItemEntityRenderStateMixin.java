package com.fireclient.mixin;

import com.fireclient.render.ItemPhysicsStateAccess;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Stores extracted onGround and orientation angles on Minecraft 1.21.4's ItemEntityRenderState.
 */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements ItemPhysicsStateAccess {

    @Unique
    private boolean fireclient$onGround = false;

    @Unique
    private float fireclient$restYawDegrees = 0.0f;

    @Unique
    private float fireclient$airPitchDegrees = 0.0f;

    @Override
    public void fireclient$setItemPhysics(boolean onGround, float restYawDegrees, float airPitchDegrees) {
        this.fireclient$onGround = onGround;
        this.fireclient$restYawDegrees = restYawDegrees;
        this.fireclient$airPitchDegrees = airPitchDegrees;
    }

    @Override
    public boolean fireclient$isOnGround() {
        return this.fireclient$onGround;
    }

    @Override
    public float fireclient$getRestYawDegrees() {
        return this.fireclient$restYawDegrees;
    }

    @Override
    public float fireclient$getAirPitchDegrees() {
        return this.fireclient$airPitchDegrees;
    }
}
