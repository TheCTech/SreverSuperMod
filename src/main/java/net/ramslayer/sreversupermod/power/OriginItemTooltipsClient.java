package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.ramslayer.sreversupermod.item.infusion.InfusionItem;
import net.ramslayer.sreversupermod.item.infusion.Infusions;

// The red "Only ... can use this" line on Redstone Sniffer and Iron Miner items, like the towers and the Potato Hoe have
public class OriginItemTooltipsClient {
    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            if (player == null || lines.isEmpty()) {
                return;
            }
            String key = null;
            if (SnifferAccess.isSnifferItem(stack) && !SnifferAccess.hasPower(player)) {
                key = "tooltip.sreversupermod.redstone_sniffer.only";
            } else if (stack.getItem() instanceof InfusionItem && !Infusions.hasOrigin(player)) {
                key = "tooltip.sreversupermod.iron_miner.only";
            }
            if (key != null) {
                lines.add(1, Text.translatable(key).formatted(Formatting.RED));
            }
        });
    }
}
