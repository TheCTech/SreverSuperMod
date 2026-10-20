package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;

import java.util.Comparator;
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
        if (!definition.unlocksSettings().isEmpty()) {
            List<Text> names = definition.unlocksSettings().stream()
                    .sorted(Comparator.comparingInt(TowerSettings::sortIndex).thenComparing(Identifier::toString))
                    .map(setting -> (Text) Text.translatable(TowerSettings.translationKey(setting)))
                    .toList();
            String key = names.size() == 1 ? "tooltip.sreversupermod.tower.unlocks_setting" : "tooltip.sreversupermod.tower.unlocks_settings";
            lines.add(Text.translatable(key, Texts.join(names, Text.literal(", "))));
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
