package net.ramslayer.sreversupermod.item;

import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class OneHitWonderItem extends PickaxeItem {
    public OneHitWonderItem(ToolMaterial material, Settings settings) {
        super(material, settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.sreversupermod.one_hit_wonder.durability").formatted(Formatting.DARK_RED));
        tooltip.add(Text.translatable("tooltip.sreversupermod.one_hit_wonder.strength").formatted(Formatting.GRAY));
        super.appendTooltip(stack, context, tooltip, type);
    }
}