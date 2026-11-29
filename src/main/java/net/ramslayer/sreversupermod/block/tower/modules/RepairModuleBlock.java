package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.RepairPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;

import java.util.List;
import java.util.Set;

// Repair, advanced and sophisticated repair modules, only one of them works on a tower
public class RepairModuleBlock extends FunctionModuleBlock {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},  // plug
            {4, 3, 12, 12, 13, 15},  // body
            {5, 5, 11, 11, 11, 12}   // screen
    };

    private final Identifier power;

    public RepairModuleBlock(Settings settings, Identifier power, Set<Identifier> otherTiers) {
        super(settings, new ModuleDefinition(Set.of(power), Set.of(), otherTiers), SHAPE);
        this.power = power;
    }

    @Override
    protected void addPowerStats(List<Text> lines) {
        if (TowerPowers.get(power) instanceof RepairPower repair) {
            lines.add(Text.translatable("tooltip.sreversupermod.tower.repair_interval",
                    repair.getAmount(), repair.getInterval() / 20));
        }
    }
}
