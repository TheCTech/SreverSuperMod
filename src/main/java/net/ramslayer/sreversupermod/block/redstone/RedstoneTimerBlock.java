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

// A self-running clock. Pulses its front output every interval (set with right-click, shown by the
// torch position like a repeater). A signal into the back pauses it, shown by the repeater lock bar.
public class RedstoneTimerBlock extends AbstractRedstoneGateBlock {
    public static final MapCodec<RedstoneTimerBlock> CODEC = createCodec(RedstoneTimerBlock::new);
    public static final IntProperty STAGE = IntProperty.of("stage", 1, 4);
    public static final BooleanProperty PAUSED = BooleanProperty.of("paused");
    // Ticks between the start of one pulse and the next, per stage: 0.5s, 1s, 2s, 5s
    private static final int[] INTERVALS = {10, 20, 40, 100};
    private static final int PULSE_TICKS = 2;
    // How long each output pulse lasts: 2 redstone ticks
    private static final int PULSE_LENGTH = 4;

    public RedstoneTimerBlock(Settings settings) {
        super(settings);
        setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(POWERED, false)
                .with(STAGE, 2).with(PAUSED, false));
    }

    @Override
    protected MapCodec<RedstoneTimerBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected int getUpdateDelayInternal(BlockState state) {
        return PULSE_TICKS;
    }

    public static int getInterval(BlockState state) {
        return INTERVALS[state.get(STAGE) - 1];
    }

    @Override
    protected void updatePowered(World world, BlockPos pos, BlockState state) {
        boolean paused = hasPower(world, pos, state);
        if (paused == state.get(PAUSED)) {
            return;
        }
        BlockState newState = state.with(PAUSED, paused);
        if (paused) {
            newState = newState.with(POWERED, false);
        }
        world.setBlockState(pos, newState, Block.NOTIFY_LISTENERS);
        if (paused) {
            updateTarget(world, pos, newState);
        } else {
            world.scheduleBlockTick(pos, this, PULSE_TICKS);
        }
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(PAUSED)) {
            return;
        }
        boolean on = !state.get(POWERED);
        BlockState newState = state.with(POWERED, on);
        world.setBlockState(pos, newState, Block.NOTIFY_LISTENERS);
        updateTarget(world, pos, newState);
        world.scheduleBlockTick(pos, this, on ? PULSE_LENGTH : getInterval(state) - PULSE_LENGTH);
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!oldState.isOf(this) && !world.isClient) {
            world.scheduleBlockTick(pos, this, PULSE_TICKS);
        }
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
        if (!world.isClient) {
            updatePowered(world, pos, state);
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getAbilities().allowModifyWorld) {
            return ActionResult.PASS;
        }
        BlockState newState = state.cycle(STAGE);
        world.playSound(player, pos, SoundEvents.BLOCK_COMPARATOR_CLICK, SoundCategory.BLOCKS, 0.3F, 0.5F + newState.get(STAGE) * 0.1F);
        if (!world.isClient) {
            world.setBlockState(pos, newState, Block.NOTIFY_ALL);
            player.sendMessage(Text.translatable("message.sreversupermod.redstone_timer.interval", getInterval(newState) / 20.0), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, STAGE, PAUSED);
    }
}
