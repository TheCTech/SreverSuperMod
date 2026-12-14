package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A hologram dies with no loot, equipment or XP
@Mixin(LivingEntity.class)
public abstract class HologramMobDropsMixin {
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$hologramNoDeathDrops(ServerWorld world, DamageSource damageSource, CallbackInfo ci) {
        if (HologramMobs.isHologram((Entity) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "dropXp", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$hologramNoXp(@Nullable Entity attacker, CallbackInfo ci) {
        if (HologramMobs.isHologram((Entity) (Object) this)) {
            ci.cancel();
        }
    }
}
