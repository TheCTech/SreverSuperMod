package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.ramslayer.sreversupermod.effect.ModEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Overburdened: double damage taken, after armor and enchantments
@Mixin(LivingEntity.class)
public class LivingEntityOverburdenedMixin {
    @Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
    private void sreversupermod$overburdened(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (((LivingEntity) (Object) this).hasStatusEffect(ModEffects.OVERBURDENED)) {
            cir.setReturnValue(cir.getReturnValueF() * 2);
        }
    }
}
