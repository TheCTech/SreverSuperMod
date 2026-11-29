package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// LivingEntity.setAttacking sets the hit timer to the mob's age, so the kill credit sets both fields itself
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("attackingPlayer")
    void sreversupermod$setAttackingPlayer(PlayerEntity player);

    @Accessor("playerHitTimer")
    void sreversupermod$setPlayerHitTimer(int ticks);
}
