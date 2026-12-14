package net.ramslayer.sreversupermod.mixin;

import net.minecraft.world.GameRules;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a hologram (or something it shot) ticks, mobGriefing reads as off. Every vanilla block
 * change by a mob checks it: creeper and ghast fireball explosions, fire from fireballs, ravagers
 * breaking leaves, the wither breaking blocks, endermen taking blocks, zombies breaking doors,
 * silverfish, trampling farmland, and so on. Explosions still hurt entities, they just keep blocks.
 */
@Mixin(GameRules.class)
public abstract class HologramMobGriefingMixin {
    @Inject(method = "getBoolean", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$hologramsCantGrief(GameRules.Key<GameRules.BooleanRule> rule, CallbackInfoReturnable<Boolean> cir) {
        if (rule == GameRules.DO_MOB_GRIEFING && HologramMobs.tickingEntityCantGrief()) {
            cir.setReturnValue(false);
        }
    }
}
