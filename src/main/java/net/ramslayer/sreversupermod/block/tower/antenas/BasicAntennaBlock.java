package net.ramslayer.sreversupermod.block.tower.antenas;

import net.ramslayer.sreversupermod.block.tower.abstracts.AntennaBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;

public class BasicAntennaBlock extends AntennaBlock {
    private static final double[][] SHAPE = {
            {5, 4, 13, 11, 12, 16},     // plug
            {4, 3, 11, 12, 13, 13},     // mount
            {-2, -2, 9, 18, 18, 11}     // dish
    };

    public BasicAntennaBlock(Settings settings) {
        super(settings, ModuleDefinition.EMPTY, SHAPE, 8, 12);
    }
}
