package net.ramslayer.sreversupermod.power.fifaplayer;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class BigFeetClient {
    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            int size = BigFeet.getSize(stack);
            if (size > 0) {
                lines.add(Text.translatable("tooltip.sreversupermod.fifa_player.shoe_size", size).formatted(Formatting.GRAY));
            }
        });
    }
}
