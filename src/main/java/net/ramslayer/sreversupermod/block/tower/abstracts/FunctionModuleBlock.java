package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;


public abstract class FunctionModuleBlock extends TowerModuleBlock {
    public FunctionModuleBlock(Settings settings, ModuleDefinition definition, double[][] shape) {
        super(settings, definition, shape);
    }

    @Override
    public int getMaxPerTower() {
        return 1;
    }

    @Override
    protected void addStatTooltip(List<Text> lines) {
        ModuleDefinition definition = getDefinition();
        for (Identifier power : definition.unlocks()) {
            lines.add(Text.translatable("tooltip.sreversupermod.tower.grants",
                    Text.translatable("tower_power." + power.getNamespace() + "." + power.getPath())));
        }
        for (Identifier module : definition.requires()) {
            lines.add(Text.translatable("tooltip.sreversupermod.tower.requires", Registries.BLOCK.get(module).getName()));
        }
        for (Identifier module : definition.incompatible()) {
            lines.add(Text.translatable("tooltip.sreversupermod.tower.incompatible", Registries.BLOCK.get(module).getName()));
        }
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_per_tower", getMaxPerTower()));
    }
}
