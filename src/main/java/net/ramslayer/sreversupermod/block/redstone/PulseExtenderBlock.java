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

// Turns every rising edge on its input into an output pulse of a fixed length, however long or short
// the input was. The length is set with right-click and shown by the torch position like a repeater.
public class PulseExtenderBlock extends AbstractRedstoneGateBlock {
    public static final MapCodec<PulseExtenderBlock> CODEC = createCodec(PulseExtenderBlock::new);
    public static final IntProperty STAGE = IntProperty.of("stage", 1, 4);
    // Remembers the last input so only a fresh signal starts a pulse
    private static final BooleanProperty INPUT = BooleanProperty.of("input");
    // Pulse length per stage: 1 redstone tick (2 game ticks), 1s, 2s, 5s
    private static final int[] LENGTHS = {2, 20, 40, 100};
    // Wait 1 redstone tick before the pulse starts, like a repeater
    private static final int DELAY = 2;

    public PulseExtenderBlock(Settings settings) {
        super(settings);
        setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(POWERED, false)
                .with(STAGE, 2).with(INPUT, false));
    }

    @Override
    protected MapCodec<PulseExtenderBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected int getUpdateDelayInternal(BlockState state) {
        return DELAY;
    }

    public static int getLength(BlockState state) {
        return LENGTHS[state.get(STAGE) - 1];
    }

    @Override
    protected void updatePowered(World world, BlockPos pos, BlockState state) {
        boolean input = hasPower(world, pos, state);
        if (input == state.get(INPUT)) {
            return;
        }
        world.setBlockState(pos, state.with(INPUT, input), Block.NOTIFY_LISTENERS);
        if (input && !state.get(POWERED) && !world.getBlockTickScheduler().isTicking(pos, this)) {
            world.scheduleBlockTick(pos, this, DELAY);
        }
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        boolean on = !state.get(POWERED);
        BlockState newState = state.with(POWERED, on);
        world.setBlockState(pos, newState, Block.NOTIFY_LISTENERS);
        updateTarget(world, pos, newState);
        if (on) {
            world.scheduleBlockTick(pos, this, getLength(state));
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
            player.sendMessage(Text.translatable("message.sreversupermod.pulse_extender.length", getLength(newState) / 20.0), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, STAGE, INPUT);
    }
}
