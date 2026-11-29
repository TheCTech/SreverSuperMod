package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.ramslayer.sreversupermod.power.AdvancementCategories;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Speedrunner Husbandry category: each Husbandry advancement makes hunger drain slower
@Mixin(PlayerEntity.class)
public class HusbandryExhaustionMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float husbandryExhaustion(float exhaustion) {
        return exhaustion * AdvancementCategories.exhaustionMultiplier((PlayerEntity) (Object) this);
    }
}
