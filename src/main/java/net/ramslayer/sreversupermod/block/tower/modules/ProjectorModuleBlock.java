package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.power.ProjectorPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Simple, advanced and sophisticated projector modules, only one of them works on a tower.
// They project holograms of the mobs on the tower's Data Cards (Cartridge Modules), the mode is picked in the tower menu.
public class ProjectorModuleBlock extends FunctionModuleBlock {
    public enum Mode implements StringIdentifiable {
        RANDOM,     // the top block of any spot in range
        NEAR_TOWER, // the top block of a spot within 16 blocks of the tower
        TARGETING;  // the top block 14-16 blocks from an entity from the power's target list

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Text getName() {
            return Text.translatable("tower_mode.sreversupermod.projector." + asString());
        }
    }

    private static final double[] PLUG = {5, 4, 15, 11, 12, 16};
    private static final double[] BODY = {4, 3, 12, 12, 13, 15};
    private static final double[] SCREEN = {5, 5, 11, 11, 11, 12};
    private static final double[] MIDDLE_SPIKE = {7.5, 13, 12.5, 8.5, 16, 13.5};
    // The side spikes lean outwards
    private static final double[] LEFT_SPIKE = {3.5, 12, 12.5, 5.5, 15, 13.5};
    private static final double[] RIGHT_SPIKE = {10.5, 12, 12.5, 12.5, 15, 13.5};

    // Simple has the middle spike, advanced the two side ones, sophisticated all three
    private static double[][] shapeFor(ProjectorPower.Tier tier) {
        return switch (tier) {
            case SIMPLE -> new double[][]{PLUG, BODY, SCREEN, MIDDLE_SPIKE};
            case ADVANCED -> new double[][]{PLUG, BODY, SCREEN, LEFT_SPIKE, RIGHT_SPIKE};
            case SOPHISTICATED -> new double[][]{PLUG, BODY, SCREEN, MIDDLE_SPIKE, LEFT_SPIKE, RIGHT_SPIKE};
        };
    }

    private final ProjectorPower.Tier tier;

    public ProjectorModuleBlock(Settings settings, Identifier power, Set<Identifier> otherTiers, ProjectorPower.Tier tier) {
        super(settings, new ModuleDefinition(Set.of(power), Set.of(), otherTiers), shapeFor(tier));
        this.tier = tier;
    }

    public ProjectorPower.Tier getTier() {
        return tier;
    }

    // Shared by the module tooltip and the power's stats in the tower menu
    public static void addTierStats(ProjectorPower.Tier tier, List<Text> lines) {
        lines.add(Text.translatable("tooltip.sreversupermod.projector.wave_multiplier", TowerPower.formatNumber(tier.getWaveMultiplier())));
        lines.add(Text.translatable("tooltip.sreversupermod.projector.time_multiplier", TowerPower.formatNumber(tier.getTimeMultiplier())));
        List<Text> modes = Arrays.stream(Mode.values()).filter(tier::hasMode).map(Mode::getName).toList();
        lines.add(Text.translatable("tooltip.sreversupermod.projector.modes", Texts.join(modes, Text.literal(", "))));
        if (tier.allowsBosses()) {
            lines.add(Text.translatable("tooltip.sreversupermod.projector.bosses"));
        }
    }

    @Override
    protected void addPowerStats(List<Text> lines) {
        addTierStats(tier, lines);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType options) {
        super.appendTooltip(stack, context, tooltip, options);
        tooltip.add(Text.translatable("tooltip.sreversupermod.projector.use").formatted(Formatting.GRAY));
    }
}
