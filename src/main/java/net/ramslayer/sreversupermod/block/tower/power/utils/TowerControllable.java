package net.ramslayer.sreversupermod.block.tower.power.utils;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

// Mobs that a tower can take control of for a while (added to them with mixins)
public interface TowerControllable {
    // Stays controlled until this world time, the tower keeps pushing it forward while the mob is in range
    void sreversupermod$setControlledUntil(long time);

    boolean sreversupermod$isControlled();

    // Which mobs it attacks while controlled, refreshed together with the control time
    void sreversupermod$setTargetFilter(TowerTargetFilter filter, @Nullable TowerTargetFilter.Context tower);

    // Player who gets the kills of the mob's attacks, null for nobody, refreshed together with the control time
    void sreversupermod$setKillCredit(@Nullable UUID player);

    @Nullable UUID sreversupermod$getKillCredit();
}
