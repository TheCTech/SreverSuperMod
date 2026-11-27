package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.ramslayer.sreversupermod.power.WeakLungs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class WeakLungsSprintDrainMixin {
    // No air regen on land while sprinting, slower regen otherwise
    @Inject(method = "getNextAirOnLand", at = @At("HEAD"), cancellable = true)
    private void weakLungsRegen(int air, CallbackInfoReturnable<Integer> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof PlayerEntity) || !WeakLungs.hasPower(entity)) {
            return;
        }
        if (entity.isSprinting()) {
            cir.setReturnValue(air);
        } else {
            cir.setReturnValue(Math.min(air + WeakLungs.REGEN_PER_TICK, entity.getMaxAir()));
        }
    }

    // Vanilla only touches air on land while it's below max, so drain after the tick instead
    @Inject(method = "baseTick", at = @At("RETURN"))
    private void weakLungsSprintDrain(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (weakLungsRunning() && !entity.isSubmergedIn(FluidTags.WATER)) {
            entity.setAir(WeakLungs.nextAirOnLand(entity, entity.getAir()));
        }
    }

    private boolean weakLungsRunning() {
        LivingEntity entity = (LivingEntity) (Object) this;
        return entity instanceof PlayerEntity && entity.isSprinting() && WeakLungs.hasPower(entity);
    }
}
