package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.LightningPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;

import java.util.List;
import java.util.Set;

// Simple, advanced and sophisticated lightning modules, only one of them works on a tower
public class LightningModuleBlock extends FunctionModuleBlock {
    // Each tier has its own spikes on top, one more per tier
    public static final double[][] SIMPLE_SHAPE = withSpikes(new double[]{7.5, 13, 12.5, 8.5, 16, 13.5});
    public static final double[][] ADVANCED_SHAPE = withSpikes(new double[]{6.5, 12, 13.5, 9.5, 15, 14.5});
    public static final double[][] SOPHISTICATED_SHAPE = withSpikes(new double[]{5.5, 12, 13.5, 10.5, 15, 14.5});

    private static double[][] withSpikes(double[] spikes) {
        return new double[][]{
                {5, 4, 15, 11, 12, 16},  // plug
                {4, 3, 12, 12, 13, 15},  // body
                {5, 5, 11, 11, 11, 12},  // screen
                spikes
        };
    }

    private final Identifier power;

    public LightningModuleBlock(Settings settings, Identifier power, Set<Identifier> otherTiers, double[][] shape) {
        super(settings, new ModuleDefinition(Set.of(power), Set.of(), otherTiers), shape);
        this.power = power;
    }

    @Override
    protected void addPowerStats(List<Text> lines) {
        if (!(TowerPowers.get(power) instanceof LightningPower lightning)) {
            return;
        }
        lines.add(Text.translatable("tooltip.sreversupermod.tower.lightning_interval",
                TowerPower.formatNumber(lightning.getInterval() / 20.0)));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_targets", lightning.getMaxTargets()));
    }
}
