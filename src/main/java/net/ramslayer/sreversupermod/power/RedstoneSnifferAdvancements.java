package net.ramslayer.sreversupermod.power;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

// Redstone Sniffer advancements granted from code (data/sreversupermod/advancement/origins/redstone_sniffer/).
// Only Redstone Sniffers get them.
public class RedstoneSnifferAdvancements {
    // A remote pulse or an Item User pearl counts as far from this many blocks, or from another dimension
    public static final double FAR = 2000;

    public static void grant(PlayerEntity player, String name) {
        if (player instanceof ServerPlayerEntity serverPlayer && Dyslexia.hasPower(serverPlayer)) {
            OriginAdvancements.grant(serverPlayer, "redstone_sniffer/" + name);
        }
    }
}
