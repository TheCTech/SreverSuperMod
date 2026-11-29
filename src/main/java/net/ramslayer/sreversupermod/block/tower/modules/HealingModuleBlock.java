package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.HealingPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;

import java.util.List;
import java.util.Set;

// Healing, advanced and sophisticated healing modules, only one of them works on a tower
public class HealingModuleBlock extends FunctionModuleBlock {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},  // plug
            {4, 3, 12, 12, 13, 15},  // body
            {5, 5, 11, 11, 11, 12}   // screen
    };

    private final Identifier power;

    public HealingModuleBlock(Settings settings, Identifier power, Set<Identifier> otherTiers) {
        super(settings, new ModuleDefinition(Set.of(power), Set.of(), otherTiers), SHAPE);
        this.power = power;
    }

    @Override
    protected void addPowerStats(List<Text> lines) {
        if (!(TowerPowers.get(power) instanceof HealingPower healing)) {
            return;
        }
        lines.add(Text.translatable("tooltip.sreversupermod.tower.heal",
                TowerPower.formatNumber(healing.getHeal(0)), TowerPower.formatNumber(healing.getHeal(HealingPower.MAX_RANGE))));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.hit_interval",
                TowerPower.formatNumber(healing.getInterval(0) / 20.0), TowerPower.formatNumber(healing.getInterval(HealingPower.MAX_RANGE) / 20.0)));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_targets", healing.getMaxTargets()));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.signal_spread", healing.getFullStrengthRange()));
    }
}
