package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerEffects;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class SimpleHarmingPower implements TowerPower {
    private static final int MAX_TARGETS = 16;

    @Override
    public void apply(ServerWorld world, TowerBaseBlockEntity base) {
        List<LivingEntity> targets = base.getEntitiesInRange(world, LivingEntity.class, e -> !e.isInCreativeMode() && !e.isSpectator() && !(e instanceof ArmorStandEntity));
        Vec3d start = TowerEffects.beamStart(base);
        Collections.shuffle(targets, new Random(world.getRandom().nextLong()));
        for (LivingEntity entity : targets.subList(0, Math.min(MAX_TARGETS, targets.size()))) {
            entity.damage(world.getDamageSources().magic(), 5);
            TowerEffects.drawBeam(world, start, TowerEffects.beamTarget(entity), ParticleTypes.ELECTRIC_SPARK);
            world.playSound(null, entity.getBlockPos(), SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, SoundCategory.BLOCKS, 0.5f, 1.5f);
        }
    }

    @Override
    public int getInterval() {
        return 40;
    }
}
