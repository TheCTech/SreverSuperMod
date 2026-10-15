package net.ramslayer.sreversupermod.block.tower.antenas;

import net.ramslayer.sreversupermod.block.tower.abstracts.AntennaBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;

public class SmallAntennaBlock extends AntennaBlock {
    private static final double[][] SHAPE = {
            {5, 4, 14, 11, 12, 16},     // plug
            {3, 3, 12, 13, 13, 14}      // dish
    };

    public SmallAntennaBlock(Settings settings) {
        super(settings, ModuleDefinition.EMPTY, SHAPE, 4, 4);
    }
}
