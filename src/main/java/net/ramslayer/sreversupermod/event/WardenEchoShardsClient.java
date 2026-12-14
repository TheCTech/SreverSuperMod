package net.ramslayer.sreversupermod.event;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

// "Drops from the Warden" line on echo shards
public class WardenEchoShardsClient {
    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            if (stack.isOf(Items.ECHO_SHARD) && !lines.isEmpty()) {
                lines.add(1, Text.translatable("tooltip.sreversupermod.echo_shard.warden").formatted(Formatting.GRAY));
            }
        });
    }
}
