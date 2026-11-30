package net.ramslayer.sreversupermod.block.redstone;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

// Force-loads its chunk the normal way, exactly like /forceload: the game saves forced chunks itself,
// so they stay loaded after a restart. The loader positions are kept too, so breaking one of two
// loaders in the same chunk doesn't unload it.
public class ChunkLoaderBlock extends Block {
    private static final String STATE_ID = "sreversupermod_chunk_loaders";

    public ChunkLoaderBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (world instanceof ServerWorld serverWorld && !oldState.isOf(this)) {
            LoaderState loaderState = getState(serverWorld);
            if (loaderState.loaders.add(pos.asLong())) {
                loaderState.markDirty();
            }
            ChunkPos chunk = new ChunkPos(pos);
            serverWorld.setChunkForced(chunk.x, chunk.z, true);
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (world instanceof ServerWorld serverWorld && !newState.isOf(this)) {
            LoaderState loaderState = getState(serverWorld);
            if (loaderState.loaders.remove(pos.asLong())) {
                loaderState.markDirty();
            }
            ChunkPos chunk = new ChunkPos(pos);
            boolean otherLoaderInChunk = loaderState.loaders.longStream()
                    .anyMatch(packed -> new ChunkPos(BlockPos.fromLong(packed)).equals(chunk));
            if (!otherLoaderInChunk) {
                serverWorld.setChunkForced(chunk.x, chunk.z, false);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    private static LoaderState getState(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(LoaderState.TYPE, STATE_ID);
    }

    private static class LoaderState extends PersistentState {
        static final Type<LoaderState> TYPE = new Type<>(LoaderState::new, LoaderState::fromNbt, null);

        final LongSet loaders = new LongOpenHashSet();

        static LoaderState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
            LoaderState state = new LoaderState();
            for (long packed : nbt.getLongArray("loaders")) {
                state.loaders.add(packed);
            }
            return state;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
            nbt.putLongArray("loaders", loaders.toLongArray());
            return nbt;
        }
    }
}
