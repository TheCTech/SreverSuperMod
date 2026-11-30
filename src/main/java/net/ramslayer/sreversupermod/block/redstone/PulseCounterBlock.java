package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractRedstoneGateBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

// Counts the pulses coming into its back and turns its front output on every TARGET-th pulse, for as long as that pulse lasts.
// Right-click raises the target (1 to 16), sneak + right-click lowers it; changing it resets the count.
public class PulseCounterBlock extends AbstractRedstoneGateBlock {
    public static final MapCodec<PulseCounterBlock> CODEC = createCodec(PulseCounterBlock::new);
    public static final IntProperty TARGET = IntProperty.of("target", 1, 16);
    public static final IntProperty COUNT = IntProperty.of("count", 0, 15);
    // Remembers the last input so only a fresh signal is counted
    public static final BooleanProperty INPUT = BooleanProperty.of("input");
    // The next input pulse will fire the output (shown with the two big torches lit)
    public static final BooleanProperty READY = BooleanProperty.of("ready");
    private static final int PULSE_TICKS = 2;

    public PulseCounterBlock(Settings settings) {
        super(settings);
        setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(POWERED, false)
                .with(TARGET, 2).with(COUNT, 0).with(INPUT, false).with(READY, false));
    }

    @Override
    protected MapCodec<PulseCounterBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected int getUpdateDelayInternal(BlockState state) {
        return PULSE_TICKS;
    }

    @Override
    protected void updatePowered(World world, BlockPos pos, BlockState state) {
        boolean input = hasPower(world, pos, state);
        if (input == state.get(INPUT)) {
            return;
        }
        BlockState newState = state.with(INPUT, input);
        if (input) {
            int count = state.get(COUNT) + 1;
            if (count >= state.get(TARGET)) {
                // Stays "ready" until the output pulse has finished
                count = 0;
                world.scheduleBlockTick(pos, this, PULSE_TICKS);
            } else {
                newState = newState.with(READY, isReady(count, state.get(TARGET)));
            }
            newState = newState.with(COUNT, count);
        } else if (state.get(POWERED) && !world.getBlockTickScheduler().isTicking(pos, this)) {
            // The input that fired it has ended, so the output ends too
            world.scheduleBlockTick(pos, this, PULSE_TICKS);
        }
        world.setBlockState(pos, newState, Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        boolean on = !state.get(POWERED);
        if (!on && state.get(INPUT)) {
            // Output stays on for as long as the firing input is held
            return;
        }
        BlockState newState = state.with(POWERED, on);
        if (!on) {
            newState = newState.with(READY, isReady(state.get(COUNT), state.get(TARGET)));
        }
        world.setBlockState(pos, newState, Block.NOTIFY_LISTENERS);
        updateTarget(world, pos, newState);
        if (on) {
            world.scheduleBlockTick(pos, this, PULSE_TICKS);
        }
    }

    private static boolean isReady(int count, int target) {
        return count == target - 1;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
        if (!world.isClient) {
            world.setBlockState(pos, state.with(INPUT, hasPower(world, pos, state)), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getAbilities().allowModifyWorld) {
            return ActionResult.PASS;
        }
        int target = state.get(TARGET);
        if (player.isSneaking()) {
            target = target == 1 ? 16 : target - 1;
        } else {
            target = target == 16 ? 1 : target + 1;
        }
        world.playSound(player, pos, SoundEvents.BLOCK_COMPARATOR_CLICK, SoundCategory.BLOCKS, 0.3F, 0.4F + target * 0.04F);
        if (!world.isClient) {
            world.setBlockState(pos, state.with(TARGET, target).with(COUNT, 0).with(READY, isReady(0, target)), Block.NOTIFY_LISTENERS);
            player.sendMessage(Text.translatable("message.sreversupermod.pulse_counter.target", target), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, TARGET, COUNT, INPUT, READY);
    }
}
