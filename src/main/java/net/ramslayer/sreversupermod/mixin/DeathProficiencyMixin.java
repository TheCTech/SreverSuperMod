package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.ramslayer.sreversupermod.power.DeathProficiency;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Pulls the Ancient Philosopher's kept items out of the inventory right before it is dropped on death
@Mixin(PlayerEntity.class)
public abstract class DeathProficiencyMixin {
    @Inject(method = "dropInventory", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;dropAll()V"))
    private void sreversupermod$keepItems(CallbackInfo ci) {
        DeathProficiency.keepItems((PlayerEntity) (Object) this);
    }
}
