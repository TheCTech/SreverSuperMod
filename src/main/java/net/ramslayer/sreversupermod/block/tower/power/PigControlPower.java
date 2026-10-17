package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.passive.PigEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerControllable;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;

import java.util.Collections;
import java.util.List;
import java.util.Random;

// Pigs in range attack other mobs like wolves
public class PigControlPower implements TowerPower {
    private static final int MAX_PIGS = 1600;
    // How long control lasts after the last refresh, a bit longer than the interval so it does not flicker
    private static final int CONTROL_TICKS = 60;

    @Override
    public void apply(ServerWorld world, TowerBaseBlockEntity base) {
        List<PigEntity> pigs = base.getEntitiesInRange(world, PigEntity.class, PigEntity::isAlive);
        // Pigs that are already controlled stay controlled, new ones fill up the rest
        Collections.shuffle(pigs, new Random(world.getRandom().nextLong()));
        pigs.sort((a, b) -> Boolean.compare(isControlled(b), isControlled(a)));
        for (PigEntity pig : pigs.subList(0, Math.min(MAX_PIGS, pigs.size()))) {
            ((TowerControllable) pig).sreversupermod$setControlledUntil(world.getTime() + CONTROL_TICKS);
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pig.getX(), pig.getEyeY() + 0.3, pig.getZ(), 3, 0.2, 0.1, 0.2, 0);
        }
    }

    private static boolean isControlled(PigEntity pig) {
        return ((TowerControllable) pig).sreversupermod$isControlled();
    }
}
