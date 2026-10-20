package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;

import java.util.Set;

// Unlocks one or more kinds of target list entry (names, tags, mobs or ! negation), see TowerSettings
public class TargetingModuleBlock extends FunctionModuleBlock {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},  // plug
            {4, 3, 12, 12, 13, 15}   // body
    };

    public TargetingModuleBlock(Settings settings, Identifier... unlocks) {
        this(settings, Set.of(unlocks));
    }

    public TargetingModuleBlock(Settings settings, Set<Identifier> unlocks) {
        super(settings, new ModuleDefinition(Set.of(), Set.of(), Set.of(), unlocks), SHAPE);
    }
}
