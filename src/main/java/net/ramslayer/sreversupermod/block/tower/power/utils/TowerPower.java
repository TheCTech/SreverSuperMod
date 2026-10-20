package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.entity.EntityType;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;

import java.util.Set;

public interface TowerPower {
    void apply(ServerWorld world, TowerBaseBlockEntity base);

    default int getInterval() {return 20;}

    // Shows the targeting settings in the power edit screen, the power reads them with base.getTargetFilter
    default boolean usesTargets() {return false;}

    // Used while no module unlocks targeting, and the list editing starts from once one does (empty targets nothing)
    default TowerTargetFilter getDefaultTargets() {return TowerTargetFilter.EMPTY;}

    // Mob types the power never targets, whatever the list says, they can't be added to its list either
    default Set<EntityType<?>> getAlwaysExcluded() {return Set.of();}
}