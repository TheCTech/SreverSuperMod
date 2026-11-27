package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.ramslayer.sreversupermod.power.WeakLungs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class WeakLungsMaxAirMixin {
    @Inject(method = "getMaxAir", at = @At("RETURN"), cancellable = true)
    private void weakLungsMaxAir(CallbackInfoReturnable<Integer> cir) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof PlayerEntity && WeakLungs.hasPower(entity)) {
            cir.setReturnValue(Math.min(cir.getReturnValueI(), WeakLungs.MAX_AIR));
        }
    }
}
