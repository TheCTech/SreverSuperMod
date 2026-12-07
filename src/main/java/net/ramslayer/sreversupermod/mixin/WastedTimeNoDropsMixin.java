package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.power.WastedTime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Pillagers summoned by Wasted Time drop nothing on death: no loot, no equipment (banner, crossbow), no XP
@Mixin(LivingEntity.class)
public abstract class WastedTimeNoDropsMixin {
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$wastedTimeNoDrops(ServerWorld world, DamageSource damageSource, CallbackInfo ci) {
        if (((LivingEntity) (Object) this).getCommandTags().contains(WastedTime.SUMMONED_TAG)) {
            ci.cancel();
        }
    }
}
