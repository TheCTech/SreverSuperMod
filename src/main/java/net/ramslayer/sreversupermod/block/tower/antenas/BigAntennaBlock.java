package net.ramslayer.sreversupermod.block.tower.antenas;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.ramslayer.sreversupermod.block.tower.abstracts.AntennaBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.abstracts.TallPart;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;


public class BigAntennaBlock extends AntennaBlock {
    public static final EnumProperty<TallPart> PART = EnumProperty.of("part", TallPart.class);

    private static final double[][] TOP_SHAPE = {
            {5, 4, 13, 11, 12, 16},     // plug
            {4, 3, 11, 12, 13, 13},     // mount
            {2, 0, 4, 14, 16, 11},      // body
            {3, 0, 3, 13, 16, 4}        // front
    };
    private static final Map<TallPart, Map<Direction, VoxelShape>> OTHER_SHAPES = new EnumMap<>(TallPart.class);

    static {
        OTHER_SHAPES.put(TallPart.UPPER_FILLER, rotateShape(new double[][]{
                {2, 0, 4, 14, 2, 11},       // body
                {3, 0, 3, 13, 1, 4}         // front
        }));
        OTHER_SHAPES.put(TallPart.BOTTOM, rotateShape(new double[][]{
                {2, 0, 4, 14, 16, 11},      // body
                {3, 0, 3, 13, 16, 4}        // front
        }));
        OTHER_SHAPES.put(TallPart.LOWER_FILLER, rotateShape(new double[][]{
                {2, 0, 4, 14, 16, 11},      // body
                {3, 1, 3, 13, 16, 4}        // front
        }));
    }

    public BigAntennaBlock(Settings settings) {
        super(settings, ModuleDefinition.EMPTY, TOP_SHAPE, 16, 16);
        setDefaultState(getDefaultState().with(PART, TallPart.TOP));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PART);
    }

    @Override
    public boolean isMainPart(BlockState state) {
        return state.get(PART) == TallPart.TOP;
    }

    @Override
    protected VoxelShape getShape(BlockState state) {
        TallPart part = state.get(PART);
        return part == TallPart.TOP ? super.getShape(state) : OTHER_SHAPES.get(part).get(state.get(FACING));
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos top = ctx.getBlockPos();
        World world = ctx.getWorld();
        for (TallPart part : TallPart.values()) {
            BlockPos partPos = top.up(part.offsetFromTop());
            if (part != TallPart.TOP && (world.isOutOfHeightLimit(partPos) || !world.getBlockState(partPos).canReplace(ctx))) {
                return null;
            }
        }
        return super.getPlacementState(ctx);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return state.get(PART) != TallPart.TOP || super.canPlaceAt(state, world, pos);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        for (TallPart part : TallPart.values()) {
            if (part != TallPart.TOP) {
                world.setBlockState(pos.up(part.offsetFromTop()), state.with(PART, part), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (direction.getAxis().isVertical()) {
            TallPart[] parts = TallPart.values();
            int partner = state.get(PART).ordinal() + (direction == Direction.UP ? 1 : -1);
            if (partner >= 0 && partner < parts.length
                    && !(neighborState.isOf(this) && neighborState.get(PART) == parts[partner])) {
                return Blocks.AIR.getDefaultState();
            }
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockPos findBase(BlockView world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(this)) {
            return super.findBase(world, pos.down(state.get(PART).offsetFromTop()));
        }

        for (TallPart part : TallPart.values()) {
            BlockPos base = super.findBase(world, pos.down(part.offsetFromTop()));
            if (base != null) {
                return base;
            }
        }
        return null;
    }
}
