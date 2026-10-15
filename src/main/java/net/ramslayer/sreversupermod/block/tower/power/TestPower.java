package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;


public class TestPower implements TowerPower {
    @Override
    public void apply(ServerWorld world, TowerBaseBlockEntity base) {
        for (PlayerEntity player : base.getEntitiesInRange(world, PlayerEntity.class, player -> !player.isSpectator())) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0, true, false));
        }
    }
}
