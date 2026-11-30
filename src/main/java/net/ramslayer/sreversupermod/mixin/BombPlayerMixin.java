package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.ramslayer.sreversupermod.power.BombPowers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The Bomb, Big Stomach: tells the hunger manager which player it belongs to, so it can check the power
@Mixin(PlayerEntity.class)
public class BombPlayerMixin {
    @Shadow
    protected HungerManager hungerManager;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void bombInitOwner(CallbackInfo ci) {
        ((BombPowers.MaxFoodHolder) hungerManager).sreversupermod$setOwner((PlayerEntity) (Object) this);
    }

    // The hunger manager is handed over to the new player entity when coming back from the End
    @Inject(method = "tick", at = @At("HEAD"))
    private void bombTickOwner(CallbackInfo ci) {
        ((BombPowers.MaxFoodHolder) hungerManager).sreversupermod$setOwner((PlayerEntity) (Object) this);
    }
}
