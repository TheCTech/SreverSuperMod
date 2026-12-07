package net.ramslayer.sreversupermod.entity.hologram;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.ramslayer.sreversupermod.mixin.ActiveTargetGoalAccessor;
import net.ramslayer.sreversupermod.mixin.MobEntityAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps track of the holograms in each world, so the spawning mixins can treat them like players,
 * and gives them the parts of a player that aren't the entity itself:
 * - a chunk ticket that keeps the 3x3 chunks around it ticking, so mobs there move and can spawn
 * - a target goal on every mob that hunts players, so mobs go after it
 */
public final class HologramTracker {
    // One ticket per hologram (the argument is its entity id)
    private static final ChunkTicketType<Integer> TICKET = ChunkTicketType.create("sreversupermod_hologram", Integer::compareTo);
    /**
     * Ticket level 33 - 3 = 30 on the hologram's chunk, so the 3x3 chunks around it are entity ticking (level 31):
     * mobs there move and spawn. The ring around those is only block ticking and the next one only loaded,
     * which every ticket needs so the ticking chunks have loaded neighbours.
     */
    private static final int TICKET_RADIUS = 3;

    private static final Map<ServerWorld, Set<HologramEntity>> HOLOGRAMS = new HashMap<>();

    private HologramTracker() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof HologramEntity hologram) {
                HOLOGRAMS.computeIfAbsent(world, w -> new LinkedHashSet<>()).add(hologram);
            } else if (entity instanceof MobEntity mob) {
                addTargetGoals(mob);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof HologramEntity hologram) {
                Set<HologramEntity> set = HOLOGRAMS.get(world);
                if (set != null) {
                    set.remove(hologram);
                }
                removeTicket(world, hologram);
            }
        });
        ServerWorldEvents.UNLOAD.register((server, world) -> HOLOGRAMS.remove(world));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> HOLOGRAMS.clear());
    }

    public static Set<HologramEntity> getHolograms(ServerWorld world) {
        return HOLOGRAMS.getOrDefault(world, Collections.emptySet());
    }

    // Whether the chunk is in the 3x3 around a hologram, where mobs can spawn like near a player
    public static boolean isNearChunk(ServerWorld world, ChunkPos pos) {
        for (HologramEntity hologram : getHolograms(world)) {
            if (hologram.isAlive() && hologram.getChunkPos().getChebyshevDistance(pos) <= 1) {
                return true;
            }
        }
        return false;
    }

    // The squared distance to the closest hologram, or infinity if there's none
    public static double closestSquaredDistance(ServerWorld world, double x, double y, double z) {
        double closest = Double.POSITIVE_INFINITY;
        for (HologramEntity hologram : getHolograms(world)) {
            if (hologram.isAlive()) {
                closest = Math.min(closest, hologram.squaredDistanceTo(x, y, z));
            }
        }
        return closest;
    }

    /**
     * The spawn and despawn checks give up when the world has no player in it.
     * With a hologram there, they get some online player instead (from any world),
     * and the distance mixins then only count the hologram's distance.
     */
    @Nullable
    public static PlayerEntity standInPlayer(ServerWorld world) {
        if (getHolograms(world).stream().noneMatch(HologramEntity::isAlive)) {
            return null;
        }
        List<ServerPlayerEntity> players = world.getServer().getPlayerManager().getPlayerList();
        return players.isEmpty() ? null : players.getFirst();
    }

    // A player's distance for spawning and despawning, counting holograms as players
    public static double playerOrHologramDistance(ServerWorld world, PlayerEntity player, double playerDistance, double x, double y, double z) {
        double hologram = closestSquaredDistance(world, x, y, z);
        return player.getWorld() == world ? Math.min(playerDistance, hologram) : hologram;
    }

    // Keeps the ticket on the hologram's current chunk
    static void updateTicket(ServerWorld world, HologramEntity hologram) {
        ChunkPos chunk = hologram.getChunkPos();
        if (chunk.equals(hologram.ticketChunk)) {
            return;
        }
        removeTicket(world, hologram);
        world.getChunkManager().addTicket(TICKET, chunk, TICKET_RADIUS, hologram.getId());
        hologram.ticketChunk = chunk;
    }

    private static void removeTicket(ServerWorld world, HologramEntity hologram) {
        if (hologram.ticketChunk != null) {
            world.getChunkManager().removeTicket(TICKET, hologram.ticketChunk, TICKET_RADIUS, hologram.getId());
            hologram.ticketChunk = null;
        }
    }

    /**
     * Gives the mob a hologram target goal next to each plain "attack the nearest player" goal it has, with the same priority.
     * Goals that only target players in special cases (endermen being stared at, witches in raids...) are left alone.
     * Spiders use their own goal that stops in daylight, so theirs gets the same daylight check.
     */
    private static void addTargetGoals(MobEntity mob) {
        List<Integer> priorities = new ArrayList<>();
        for (PrioritizedGoal prioritized : ((MobEntityAccessor) mob).sreversupermod$getTargetSelector().getGoals()) {
            if (prioritized.getGoal() instanceof ActiveTargetGoal<?> goal) {
                Class<?> targetClass = ((ActiveTargetGoalAccessor) goal).sreversupermod$getTargetClass();
                if (targetClass == HologramEntity.class) {
                    return;
                }
                if (targetClass == PlayerEntity.class && (goal.getClass() == ActiveTargetGoal.class || mob instanceof SpiderEntity)) {
                    priorities.add(prioritized.getPriority());
                }
            }
        }
        for (int priority : priorities) {
            ActiveTargetGoal<HologramEntity> goal = mob instanceof SpiderEntity
                    ? new ActiveTargetGoal<>(mob, HologramEntity.class, true, target -> mob.getBrightnessAtEyes() < 0.5F)
                    : new ActiveTargetGoal<>(mob, HologramEntity.class, true);
            ((MobEntityAccessor) mob).sreversupermod$getTargetSelector().add(priority, goal);
        }
    }
}
