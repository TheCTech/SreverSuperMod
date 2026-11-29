package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.mixin.LivingEntityAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

// Kill credit: the player gets the kill (player-only loot, XP, kill stats and advancements) but not the damage,
// so the mob doesn't get angry at them and the death message still names whatever hit it
public class TowerKillCredit {
    // Same as a player or tamed wolf hit in LivingEntity.damage
    private static final int PLAYER_HIT_TICKS = 100;

    // Call right before the hit, nothing happens if the player is offline
    public static void give(LivingEntity target, @Nullable UUID player) {
        MinecraftServer server = target.getServer();
        if (player == null || server == null) {
            return;
        }
        ServerPlayerEntity online = server.getPlayerManager().getPlayer(player);
        if (online == null || online == target) {
            return;
        }
        LivingEntityAccessor accessor = (LivingEntityAccessor) target;
        accessor.sreversupermod$setAttackingPlayer(online);
        accessor.sreversupermod$setPlayerHitTimer(PLAYER_HIT_TICKS);
    }
}
