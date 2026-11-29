package net.ramslayer.sreversupermod.block.tower.modules;

import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;

import java.util.Set;

// Grants no power, it unlocks the kill credit switch of the powers that kill (harming, pig control)
public class KillCreditModuleBlock extends FunctionModuleBlock {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},       // plug
            {4, 3, 12, 12, 13, 15},       // body
            {7.5, 13, 12.5, 8.5, 16, 13.5}, // antenna
            {5, 5, 11, 11, 11, 12}        // front
    };

    public KillCreditModuleBlock(Settings settings) {
        super(settings, new ModuleDefinition(Set.of(), Set.of(), Set.of(), Set.of(TowerSettings.KILL_CREDIT)), SHAPE);
    }
}
