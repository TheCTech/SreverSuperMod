package net.ramslayer.sreversupermod.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import net.ramslayer.sreversupermod.power.BombLandingClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The Bomb, Heavy Landing: shakes the camera after a nearby bomb lands
@Mixin(Camera.class)
public abstract class BombCameraShakeMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    public abstract float getYaw();

    @Shadow
    public abstract float getPitch();

    @Inject(method = "update", at = @At("TAIL"))
    private void bombShake(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        float yaw = BombLandingClient.yawOffset();
        float pitch = BombLandingClient.pitchOffset();
        if (yaw != 0.0F || pitch != 0.0F) {
            setRotation(getYaw() + yaw, MathHelper.clamp(getPitch() + pitch, -90.0F, 90.0F));
        }
    }
}
