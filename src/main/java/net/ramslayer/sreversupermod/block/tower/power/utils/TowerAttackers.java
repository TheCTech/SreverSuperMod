package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Who recently hit a player, for the attacker target entry of their towers (the towers remember their own attackers).
// An attacker stays one for a minute after its last hit, shots count for the shooter.
public final class TowerAttackers {
    public static final int MEMORY_TICKS = 60 * 20;
    // Hit player -> attacker -> server tick of the last hit
    private static final Map<UUID, Map<UUID, Integer>> BY_VICTIM = new HashMap<>();

    private TowerAttackers() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
            if (entity instanceof ServerPlayerEntity player && source.getAttacker() instanceof LivingEntity attacker && attacker != player) {
                record(BY_VICTIM.computeIfAbsent(player.getUuid(), uuid -> new HashMap<>()), attacker, player.getServer());
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BY_VICTIM.clear());
    }

    public static void record(Map<UUID, Integer> attackers, Entity attacker, MinecraftServer server) {
        int now = server.getTicks();
        attackers.values().removeIf(time -> now - time > MEMORY_TICKS);
        attackers.put(attacker.getUuid(), now);
    }

    public static boolean isRecent(@Nullable Map<UUID, Integer> attackers, Entity entity, MinecraftServer server) {
        Integer time = attackers == null ? null : attackers.get(entity.getUuid());
        return time != null && server.getTicks() - time <= MEMORY_TICKS;
    }

    public static boolean hasHit(UUID player, Entity entity, MinecraftServer server) {
        return isRecent(BY_VICTIM.get(player), entity, server);
    }
}
