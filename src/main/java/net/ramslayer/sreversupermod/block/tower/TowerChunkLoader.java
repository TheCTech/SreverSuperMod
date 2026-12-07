package net.ramslayer.sreversupermod.block.tower;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Keeps every tower's base chunk ticking, so towers work whatever the players' simulation distance is.
 *
 * Uses its own light ticket instead of /forceload: radius 1 makes only the base chunk block ticking
 * (block entities and random ticks run, mobs there don't), its neighbours are just kept loaded.
 * Tickets aren't saved, so the tower positions are kept in a per-dimension saved state and the
 * tickets are added again when the world loads.
 *
 * Tickets are only ever added from the world tick, never while a chunk is loading:
 * adding them doesn't load anything right away, so this can't lock up the server like /forceload did.
 *
 * Dormant towers (the owner isn't a Conspiracy Theorist anymore) lose their ticket. They wake up by themselves
 * once a player loads their chunk again while the owner is online with the power.
 */
public final class TowerChunkLoader {
    // One ticket per tower (the argument is the base position), so two towers in one chunk don't share one
    private static final ChunkTicketType<BlockPos> TICKET = ChunkTicketType.create("sreversupermod_tower", Comparator.comparingLong(BlockPos::asLong));
    // 33 - 1 = level 32: the base chunk is block ticking
    private static final int TICKET_RADIUS = 1;
    private static final String STATE_ID = "sreversupermod_tower_chunks";

    // Bases seen while their chunk was loading, registered on the next world tick
    private static final Map<RegistryKey<World>, Set<BlockPos>> PENDING = new HashMap<>();

    private TowerChunkLoader() {
    }

    public static void register() {
        // Re-adds the tickets of every known tower when the dimension loads
        ServerWorldEvents.LOAD.register((server, world) -> {
            TowerChunkState state = getState(world);
            for (long packed : state.bases) {
                if (!state.dormant.contains(packed)) {
                    addTicket(world, BlockPos.fromLong(packed));
                }
            }
        });
        ServerWorldEvents.UNLOAD.register((server, world) -> PENDING.remove(world.getRegistryKey()));
        // Placed towers and worldgen towers both get here the first time their chunk loads
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, world) -> {
            if (blockEntity instanceof TowerBaseBlockEntity) {
                PENDING.computeIfAbsent(world.getRegistryKey(), key -> new HashSet<>()).add(blockEntity.getPos().toImmutable());
            }
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            Set<BlockPos> pending = PENDING.remove(world.getRegistryKey());
            if (pending == null) {
                return;
            }
            TowerChunkState state = getState(world);
            for (BlockPos pos : pending) {
                // Still a tower base, and not registered yet
                if (world.getBlockEntity(pos) instanceof TowerBaseBlockEntity && state.bases.add(pos.asLong())) {
                    state.markDirty();
                    addTicket(world, pos);
                }
            }
        });
    }

    // Called by the tower when its owner loses or gets back the Conspiracy Theorist origin
    public static void setDormant(ServerWorld world, BlockPos pos, boolean dormant) {
        TowerChunkState state = getState(world);
        long packed = pos.asLong();
        if (dormant) {
            state.dormant.add(packed);
            if (state.bases.contains(packed)) {
                world.getChunkManager().removeTicket(TICKET, new ChunkPos(pos), TICKET_RADIUS, pos.toImmutable());
            }
        } else {
            state.dormant.remove(packed);
            if (state.bases.contains(packed)) {
                addTicket(world, pos);
            }
        }
        state.markDirty();
    }

    // Called when a tower base is removed
    public static void release(ServerWorld world, BlockPos pos) {
        Set<BlockPos> pending = PENDING.get(world.getRegistryKey());
        if (pending != null) {
            pending.remove(pos);
        }
        TowerChunkState state = getState(world);
        if (state.dormant.remove(pos.asLong())) {
            state.markDirty();
        }
        if (state.bases.remove(pos.asLong())) {
            state.markDirty();
            // Only this tower's ticket goes, another tower in the same chunk keeps it loaded
            world.getChunkManager().removeTicket(TICKET, new ChunkPos(pos), TICKET_RADIUS, pos.toImmutable());
        }
    }

    private static void addTicket(ServerWorld world, BlockPos pos) {
        world.getChunkManager().addTicket(TICKET, new ChunkPos(pos), TICKET_RADIUS, pos.toImmutable());
    }

    private static TowerChunkState getState(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TowerChunkState.TYPE, STATE_ID);
    }

    private static class TowerChunkState extends PersistentState {
        static final Type<TowerChunkState> TYPE = new Type<>(TowerChunkState::new, TowerChunkState::fromNbt, null);

        final LongSet bases = new LongOpenHashSet();
        // Dormant bases, these have no ticket
        final LongSet dormant = new LongOpenHashSet();

        static TowerChunkState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
            TowerChunkState state = new TowerChunkState();
            for (long packed : nbt.getLongArray("bases")) {
                state.bases.add(packed);
            }
            for (long packed : nbt.getLongArray("dormant")) {
                state.dormant.add(packed);
            }
            return state;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
            nbt.putLongArray("bases", bases.toLongArray());
            nbt.putLongArray("dormant", dormant.toLongArray());
            return nbt;
        }
    }
}
