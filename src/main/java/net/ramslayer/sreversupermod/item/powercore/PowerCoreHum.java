package net.ramslayer.sreversupermod.item.powercore;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.ramslayer.sreversupermod.item.ModItems;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// Plays a power-up sound when a player takes a Power Core into their main hand
public class PowerCoreHum {
    private static final Set<UUID> HOLDING = new HashSet<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                boolean holding = !player.isSpectator() && player.getMainHandStack().isOf(ModItems.POWER_CORE);
                if (holding && HOLDING.add(player.getUuid())) {
                    player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.6f, 1.6f);
                } else if (!holding) {
                    HOLDING.remove(player.getUuid());
                }
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> HOLDING.remove(handler.getPlayer().getUuid()));
    }
}
