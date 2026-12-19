package com.fireclient.render;

/**
 * Duck interface mixed into Minecraft 1.21.4's ItemEntityRenderState so onGround,
 * resting yaw, and airborne tumble angle are extracted in updateRenderState() and
 * read in ItemEntityRenderer#render() without accessing ItemEntity directly.
 */
public interface ItemPhysicsStateAccess {

    void fireclient$setItemPhysics(boolean onGround, float restYawDegrees, float airPitchDegrees);

    boolean fireclient$isOnGround();

    float fireclient$getRestYawDegrees();

    float fireclient$getAirPitchDegrees();
}
