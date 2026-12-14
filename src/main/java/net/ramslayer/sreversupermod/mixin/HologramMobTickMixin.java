package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.WardenBrain;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Remembers which entity is ticking, so HologramMobGriefingMixin knows when a hologram is asking,
// removes tower holograms whose time is up, and keeps projected wardens from digging away
@Mixin(ServerWorld.class)
public abstract class HologramMobTickMixin {
    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$startTick(Entity entity, CallbackInfo ci) {
        if (HologramMobs.fadeIfDue((ServerWorld) (Object) this, entity)) {
            ci.cancel();
            return;
        }
        // Projected wardens never dig back underground (they'd vanish long before their time is up)
        if (entity instanceof WardenEntity warden && HologramMobs.isFading(warden)) {
            WardenBrain.resetDigCooldown(warden);
        }
        HologramMobs.setTicking(entity);
    }

    @Inject(method = "tickEntity", at = @At("RETURN"))
    private void sreversupermod$endTick(Entity entity, CallbackInfo ci) {
        HologramMobs.setTicking(null);
    }

    @Inject(method = "tickPassenger", at = @At("HEAD"))
    private void sreversupermod$startPassengerTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
        HologramMobs.setTicking(passenger);
    }

    // Passengers tick from inside their vehicle's tick, so the vehicle is ticking again after
    @Inject(method = "tickPassenger", at = @At("RETURN"))
    private void sreversupermod$endPassengerTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
        HologramMobs.setTicking(vehicle);
    }
}
