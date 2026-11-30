package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractRedstoneGateBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.CrafterBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.tick.TickPriority;
import org.jetbrains.annotations.Nullable;

// Pulses a signal back into the block it reads. On a crafter: whenever it changes, it checks whether every
// slot that isn't locked holds at least 2 items, and if so pulses, so crafting always leaves 1 of each item
// behind and the recipe pattern stays. On anything else: it keeps pulsing while there is anything inside.
public class FeedbackComparatorBlock extends AbstractRedstoneGateBlock {
    public static final MapCodec<FeedbackComparatorBlock> CODEC = createCodec(FeedbackComparatorBlock::new);
    private static final int PULSE_TICKS = 2;
    private static final int COOLDOWN_TICKS = 6;

    public FeedbackComparatorBlock(Settings settings) {
        super(settings);
        setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(POWERED, false));
    }

    @Override
    protected MapCodec<FeedbackComparatorBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected int getUpdateDelayInternal(BlockState state) {
        return PULSE_TICKS;
    }

    // The block it reads: the one behind, or the one behind a solid block. Null if neither has a comparator output.
    @Nullable
    private static BlockPos getSourcePos(World world, BlockPos pos, BlockState state) {
        Direction facing = state.get(FACING);
        BlockPos behind = pos.offset(facing);
        BlockState behindState = world.getBlockState(behind);
        if (behindState.hasComparatorOutput()) {
            return behind;
        }
        if (behindState.isSolidBlock(world, behind)) {
            BlockPos further = behind.offset(facing);
            if (world.getBlockState(further).hasComparatorOutput()) {
                return further;
            }
        }
        return null;
    }

    @Override
    protected boolean hasPower(World world, BlockPos pos, BlockState state) {
        BlockPos source = getSourcePos(world, pos, state);
        if (source == null) {
            return false;
        }
        if (!(world.getBlockEntity(source) instanceof CrafterBlockEntity crafter)) {
            // Anything else: keeps pulsing while there is anything inside
            return world.getBlockState(source).getComparatorOutput(world, source) > 0;
        }
        boolean anySlot = false;
        for (int slot = 0; slot < crafter.size(); slot++) {
            if (crafter.isSlotDisabled(slot)) {
                continue;
            }
            if (crafter.getStack(slot).getCount() < 2) {
                return false;
            }
            anySlot = true;
        }
        return anySlot;
    }

    @Override
    protected void updatePowered(World world, BlockPos pos, BlockState state) {
        if (!state.get(POWERED) && hasPower(world, pos, state) && !world.getBlockTickScheduler().isTicking(pos, this)) {
            world.scheduleBlockTick(pos, this, PULSE_TICKS, TickPriority.HIGH);
        }
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(POWERED)) {
            // End of the pulse. Wait until the crafter (4 tick delay) has actually crafted before
            // checking again, or a second pulse could fire on items that are about to be used up.
            BlockState off = state.with(POWERED, false);
            world.setBlockState(pos, off, Block.NOTIFY_LISTENERS);
            updateTarget(world, pos, off);
            world.scheduleBlockTick(pos, this, COOLDOWN_TICKS, TickPriority.HIGH);
        } else if (hasPower(world, pos, state)) {
            BlockState on = state.with(POWERED, true);
            world.setBlockState(pos, on, Block.NOTIFY_LISTENERS);
            updateTarget(world, pos, on);
            world.scheduleBlockTick(pos, this, PULSE_TICKS, TickPriority.HIGH);
        }
    }

    // The output goes backwards, into the block it reads from.
    @Override
    protected int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        return state.get(POWERED) && direction == state.get(FACING).getOpposite() ? 15 : 0;
    }

    @Override
    protected void updateTarget(World world, BlockPos pos, BlockState state) {
        Direction facing = state.get(FACING);
        BlockPos target = pos.offset(facing);
        world.updateNeighbor(target, this, pos);
        world.updateNeighborsExcept(target, this, facing.getOpposite());
    }

    @Override
    public boolean isTargetNotAligned(BlockView world, BlockPos pos, BlockState state) {
        return false;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
        if (hasPower(world, pos, state)) {
            world.scheduleBlockTick(pos, this, 1);
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }
}
