package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;

public interface TowerPower {
    void apply(ServerWorld world, TowerBaseBlockEntity base);

    default int getInterval() {return 20;}
}