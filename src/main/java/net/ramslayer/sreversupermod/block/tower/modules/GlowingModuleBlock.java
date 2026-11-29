package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.GlowingPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;

import java.util.List;
import java.util.Set;

// Glowing, advanced and sophisticated glowing modules, only one of them works on a tower
public class GlowingModuleBlock extends FunctionModuleBlock {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},  // plug
            {4, 3, 12, 12, 13, 15}   // body
    };

    private final Identifier power;

    public GlowingModuleBlock(Settings settings, Identifier power, Set<Identifier> otherTiers) {
        super(settings, new ModuleDefinition(Set.of(power), Set.of(), otherTiers), SHAPE);
        this.power = power;
    }

    @Override
    protected void addPowerStats(List<Text> lines) {
        if (!(TowerPowers.get(power) instanceof GlowingPower glowing)) {
            return;
        }
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_targets", glowing.getMaxTargets()));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.glow_interval", TowerPower.formatNumber(GlowingPower.INTERVAL / 20.0)));
    }
}
