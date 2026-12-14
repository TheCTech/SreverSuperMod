package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.GroundingPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;

import java.util.List;
import java.util.Set;

// Simple, advanced and sophisticated grounding modules, only one of them works on a tower
// Placeholder model (the harming module's shape) until it gets its own
public class GroundingModuleBlock extends FunctionModuleBlock {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},  // plug
            {4, 3, 12, 12, 13, 15}   // body
    };

    private final Identifier power;

    public GroundingModuleBlock(Settings settings, Identifier power, Set<Identifier> otherTiers) {
        super(settings, new ModuleDefinition(Set.of(power), Set.of(), otherTiers), SHAPE);
        this.power = power;
    }

    @Override
    protected void addPowerStats(List<Text> lines) {
        if (!(TowerPowers.get(power) instanceof GroundingPower grounding)) {
            return;
        }
        lines.add(Text.translatable("tooltip.sreversupermod.tower.grounding_charge",
                TowerPower.formatNumber(grounding.getChargeTicks() / 20.0)));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.grounding_elytra",
                TowerPower.formatNumber(GroundingPower.ELYTRA_COOLDOWN / 20.0)));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.grounding_cooldown",
                TowerPower.formatNumber(grounding.getCooldown() / 20.0)));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_targets", grounding.getMaxTargets()));
    }
}
