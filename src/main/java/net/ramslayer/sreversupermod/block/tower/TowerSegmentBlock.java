package net.ramslayer.sreversupermod.block.tower;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.WorldAccess;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerModuleBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.TopAntennaBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class TowerSegmentBlock extends TowerBlock {
    public static final int MAX_SEGMENTS = 24;

    public static final TagKey<Block> TOWER_BLOCKS = TagKey.of(RegistryKeys.BLOCK, SreverSuperMod.id("tower_blocks"));

    public static final BooleanProperty NORTH = Properties.NORTH;
    public static final BooleanProperty EAST = Properties.EAST;
    public static final BooleanProperty SOUTH = Properties.SOUTH;
    public static final BooleanProperty WEST = Properties.WEST;

    private static final VoxelShape POST_SHAPE = Block.createCuboidShape(2, 0, 2, 14, 16, 14);
    private static final VoxelShape NORTH_SHAPE = Block.createCuboidShape(5, 4, 0, 11, 12, 2);
    private static final VoxelShape EAST_SHAPE = Block.createCuboidShape(14, 4, 5, 16, 12, 11);
    private static final VoxelShape SOUTH_SHAPE = Block.createCuboidShape(5, 4, 14, 11, 12, 16);
    private static final VoxelShape WEST_SHAPE = Block.createCuboidShape(0, 4, 5, 2, 12, 11);

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public TowerSegmentBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(NORTH, false).with(EAST, false).with(SOUTH, false).with(WEST, false));
        for (BlockState state : getStateManager().getStates()) {
            shapes.put(state, createShape(state));
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    @Override
    protected void addStatTooltip(List<Text> lines) {
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_per_tower", MAX_SEGMENTS));
    }

    private static VoxelShape createShape(BlockState state) {
        VoxelShape shape = POST_SHAPE;
        if (state.get(NORTH)) shape = VoxelShapes.union(shape, NORTH_SHAPE);
        if (state.get(EAST)) shape = VoxelShapes.union(shape, EAST_SHAPE);
        if (state.get(SOUTH)) shape = VoxelShapes.union(shape, SOUTH_SHAPE);
        if (state.get(WEST)) shape = VoxelShapes.union(shape, WEST_SHAPE);
        return shape;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes.get(state);
    }

    @Override
    protected boolean isSideInvisible(BlockState state, BlockState stateFrom, Direction direction) {
        // The Top Antenna only covers part of the top, so the segment's top face stays visible under it
        if (direction.getAxis().isVertical() && stateFrom.getBlock() instanceof TowerBlock
                && !(stateFrom.getBlock() instanceof TopAntennaBlock)) {
            return true;
        }
        return super.isSideInvisible(state, stateFrom, direction);
    }


    private static boolean connectsTo(BlockState neighbor) {
        return neighbor.isIn(TOWER_BLOCKS)
                && !(neighbor.getBlock() instanceof TowerModuleBlock module && !module.isMainPart(neighbor));
    }

    @Nullable
    private static BooleanProperty propertyFor(Direction direction) {
        return switch (direction) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> null;
        };
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos base = findBase(ctx.getWorld(), ctx.getBlockPos());
        if (!canEdit(ctx.getWorld(), base, ctx.getPlayer())) {
            sendNotOwnerMessage(ctx.getWorld(), ctx.getPlayer());
            return null;
        }
        if (base != null && ctx.getBlockPos().getY() - base.getY() > MAX_SEGMENTS) {
            sendLimitMessage(ctx, this, MAX_SEGMENTS);
            return null;
        }
        BlockState state = getDefaultState();
        BlockPos pos = ctx.getBlockPos();
        for (Direction direction : Direction.Type.HORIZONTAL) {
            boolean connected = connectsTo(ctx.getWorld().getBlockState(pos.offset(direction)));
            state = state.with(propertyFor(direction), connected);
        }
        return state;
    }

    // Only the top segment, once nothing is attached to it
    @Override
    protected boolean isExposed(BlockView world, BlockPos pos, BlockState state) {
        Block above = world.getBlockState(pos.up()).getBlock();
        if (above instanceof TowerSegmentBlock || above instanceof TopAntennaBlock) {
            return false;
        }
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(pos.offset(direction)).getBlock() instanceof TowerModuleBlock) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        BooleanProperty property = propertyFor(direction);
        if (property != null) {
            state = state.with(property, connectsTo(neighborState));
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        return below.getBlock() instanceof TowerBaseBlock || below.getBlock() instanceof TowerSegmentBlock;
    }


    @Nullable
    @Override
    public BlockPos findBase(BlockView world, BlockPos pos) {
        BlockPos.Mutable current = pos.mutableCopy();
        while (true) {
            current.move(0, -1, 0);
            Block block = world.getBlockState(current).getBlock();
            if (block instanceof TowerBaseBlock) {
                return current.toImmutable();
            }
            if (!(block instanceof TowerSegmentBlock)) {
                return null;
            }
        }
    }
}
