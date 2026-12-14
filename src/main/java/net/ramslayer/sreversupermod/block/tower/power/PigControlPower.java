package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerControllable;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

// Pigs in range attack other mobs like wolves, the target filter picks which mobs they go for (never other pigs)
public class PigControlPower implements TowerPower {
    private static final int MAX_PIGS = 128;
    // How long control lasts after the last refresh, a bit longer than the interval so it does not flicker
    private static final int CONTROL_TICKS = 60;
    // Only what attacked the tower or its owner, until changed in the tower menu
    private static final TowerTargetFilter DEFAULT_TARGETS = new TowerTargetFilter(List.of(TowerTargetFilter.ATTACKER));

    @Override
    public boolean apply(ServerWorld world, TowerBaseBlockEntity base) {
        TowerTargetFilter filter = base.getTargetFilter(TowerPowers.PIG_CONTROL);
        UUID killCredit = base.getKillCredit(TowerPowers.PIG_CONTROL);
        List<PigEntity> pigs = base.getEntitiesInRange(world, PigEntity.class, PigEntity::isAlive);
        // Pigs that are already controlled stay controlled, new ones fill up the rest
        Collections.shuffle(pigs, new Random(world.getRandom().nextLong()));
        pigs.sort((a, b) -> Boolean.compare(isControlled(b), isControlled(a)));
        for (PigEntity pig : pigs.subList(0, Math.min(MAX_PIGS, pigs.size()))) {
            TowerControllable controllable = (TowerControllable) pig;
            controllable.sreversupermod$setControlledUntil(world.getTime() + CONTROL_TICKS);
            controllable.sreversupermod$setTargetFilter(filter, base);
            controllable.sreversupermod$setKillCredit(killCredit);
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pig.getX(), pig.getEyeY() + 0.3, pig.getZ(), 3, 0.2, 0.1, 0.2, 0);
        }
        return !pigs.isEmpty();
    }

    @Override
    public boolean usesTargets() {
        return true;
    }

    @Override
    public boolean usesKillCredit() {
        return true;
    }

    @Override
    public TowerTargetFilter getDefaultTargets() {
        return DEFAULT_TARGETS;
    }

    // Also checked in PigControlMixin's target goal
    @Override
    public Set<EntityType<?>> getAlwaysExcluded() {
        return Set.of(EntityType.PIG);
    }

    private static boolean isControlled(PigEntity pig) {
        return ((TowerControllable) pig).sreversupermod$isControlled();
    }
}
