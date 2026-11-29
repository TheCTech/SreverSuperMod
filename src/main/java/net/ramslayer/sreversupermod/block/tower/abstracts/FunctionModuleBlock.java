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

    // Stats of the granted power, shown under the Grants line
    protected void addPowerStats(List<Text> lines) {
    }

    @Override
    protected void addStatTooltip(List<Text> lines) {
        ModuleDefinition definition = getDefinition();
        for (Identifier power : definition.unlocks()) {
            lines.add(Text.translatable("tooltip.sreversupermod.tower.grants",
                    Text.translatable("tower_power." + power.getNamespace() + "." + power.getPath())));
        }
        addPowerStats(lines);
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
        if (!definition.incompatible().isEmpty()) {
            List<Text> names = definition.incompatible().stream()
                    .sorted(Comparator.comparing(Identifier::toString))
                    .map(module -> (Text) Registries.BLOCK.get(module).getName())
                    .toList();
            lines.add(Text.translatable("tooltip.sreversupermod.tower.incompatible", Texts.join(names, Text.literal(", "))));
        }
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_per_tower", getMaxPerTower()));
    }
}
