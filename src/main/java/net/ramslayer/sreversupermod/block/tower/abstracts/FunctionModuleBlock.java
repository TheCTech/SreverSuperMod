package net.ramslayer.sreversupermod.block.tower.abstracts;


public abstract class FunctionModuleBlock extends TowerModuleBlock {
    public FunctionModuleBlock(Settings settings, ModuleDefinition definition, double[][] shape) {
        super(settings, definition, shape);
    }

    @Override
    public int getMaxPerTower() {
        return 1;
    }
}
