package net.ramslayer.sreversupermod.block.tower.antenas;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.ramslayer.sreversupermod.block.tower.TowerSegmentBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;
import org.jetbrains.annotations.Nullable;

import java.util.List;


// Sits on the topmost segment, raises the top of the tower's range and lets the owner shift the whole range up
public class TopAntennaBlock extends TowerBlock implements BlockEntityProvider {
    // How far the top of the range goes up
    public static final int RANGE_UP_BONUS = 32;

    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(3, 0, 3, 13, 3, 13),     // collar
            Block.createCuboidShape(5, 3, 5, 11, 16, 11));   // mast

    public TopAntennaBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected void addStatTooltip(List<Text> lines) {
        lines.add(Text.translatable("tooltip.sreversupermod.tower.range_up", RANGE_UP_BONUS));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.range_offset"));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.top_only"));
        lines.add(Text.translatable("tooltip.sreversupermod.tower.max_per_tower", 1));
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        BlockPos base = findBase(ctx.getWorld(), pos);
        PlayerEntity player = ctx.getPlayer();
        if (base == null) {
            if (player != null && !ctx.getWorld().isClient) {
                player.sendMessage(Text.translatable("message.sreversupermod.tower.top_antenna_placement", getName()), true);
            }
            return null;
        }
        if (!canEdit(ctx.getWorld(), base, player)) {
            sendNotOwnerMessage(ctx.getWorld(), player);
            return null;
        }
        return getDefaultState();
    }

    // Only right on top of a segment, nothing can go on a segment above it so it is always the top one
    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).getBlock() instanceof TowerSegmentBlock;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !canPlaceAt(state, world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Nullable
    @Override
    public BlockPos findBase(BlockView world, BlockPos pos) {
        BlockPos below = pos.down();
        if (world.getBlockState(below).getBlock() instanceof TowerSegmentBlock segment) {
            return segment.findBase(world, below);
        }
        return null;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TopAntennaBlockEntity(pos, state);
    }
}
