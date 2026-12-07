package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

// Force-loads its chunk the normal way, exactly like /forceload: the game saves forced chunks itself,
// so they stay loaded after a restart. The positions of the loaders that are on are kept too, so turning
// off or breaking one of two loaders in the same chunk doesn't unload it.
// A redstone signal turns it off; redstone dust connects to it (see RedstoneWireConnectionMixin).
// The model sticks 4px into the space above, so nothing but a lever standing on top can be placed there
// (see ChunkLoaderPlacementMixin). A lever on top switches it to the _lever models.
public class ChunkLoaderBlock extends Block {
    public static final MapCodec<ChunkLoaderBlock> CODEC = createCodec(ChunkLoaderBlock::new);
    public static final BooleanProperty POWERED = Properties.POWERED;
    // A lever stands on top of it
    public static final BooleanProperty LEVER = BooleanProperty.of("lever");
    // 20px high, the same as the model
    private static final VoxelShape SHAPE = Block.createCuboidShape(0, 0, 0, 16, 20, 16);
    private static final String STATE_ID = "sreversupermod_chunk_loaders";

    public ChunkLoaderBlock(Settings settings) {
        super(settings);
        setDefaultState(stateManager.getDefaultState().with(POWERED, false).with(LEVER, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(POWERED, LEVER);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        // The top of the model needs the space above to be free
        if (!ctx.getWorld().getBlockState(pos.up()).isReplaceable()) {
            return null;
        }
        return getDefaultState().with(POWERED, ctx.getWorld().isReceivingRedstonePower(pos));
    }

    // Whether this is a lever standing on top of a chunk loader, the only thing allowed above one
    public static boolean isLeverOnTop(BlockState aboveState) {
        return aboveState.isOf(Blocks.LEVER) && aboveState.get(LeverBlock.FACE) == BlockFace.FLOOR;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP) {
            return state.with(LEVER, isLeverOnTop(neighborState));
        }
        return state;
    }

    // The top is a full face, so a lever can stand on it
    @Override
    protected VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
        return VoxelShapes.fullCube();
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }
        boolean powered = world.isReceivingRedstonePower(pos);
        if (powered != state.get(POWERED)) {
            world.setBlockState(pos, state.with(POWERED, powered), Block.NOTIFY_LISTENERS);
            if (powered) {
                stopLoading(serverWorld, pos);
            } else {
                startLoading(serverWorld, pos);
            }
        }
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (world instanceof ServerWorld serverWorld && !oldState.isOf(this) && !state.get(POWERED)) {
            startLoading(serverWorld, pos);
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (world instanceof ServerWorld serverWorld && !newState.isOf(this)) {
            stopLoading(serverWorld, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    private static void startLoading(ServerWorld world, BlockPos pos) {
        LoaderState loaderState = getState(world);
        if (loaderState.loaders.add(pos.asLong())) {
            loaderState.markDirty();
        }
        ChunkPos chunk = new ChunkPos(pos);
        world.setChunkForced(chunk.x, chunk.z, true);
    }

    private static void stopLoading(ServerWorld world, BlockPos pos) {
        LoaderState loaderState = getState(world);
        if (!loaderState.loaders.remove(pos.asLong())) {
            return;
        }
        loaderState.markDirty();
        ChunkPos chunk = new ChunkPos(pos);
        boolean otherLoaderInChunk = loaderState.loaders.longStream()
                .anyMatch(packed -> new ChunkPos(BlockPos.fromLong(packed)).equals(chunk));
        if (!otherLoaderInChunk) {
            world.setChunkForced(chunk.x, chunk.z, false);
        }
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
