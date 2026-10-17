package net.ramslayer.sreversupermod.block.tower.modules;

import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;

import java.util.Set;

public class SimpleHarmingModuleBlock extends FunctionModuleBlock {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},  // plug
            {4, 3, 12, 12, 13, 15}   // body
    };

    public SimpleHarmingModuleBlock(Settings settings) {
        super(settings, new ModuleDefinition(Set.of(TowerPowers.SIMPLE_HARMING), Set.of(), Set.of()), SHAPE);
    }
}
