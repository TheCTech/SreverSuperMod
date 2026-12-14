package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.power.RedstoneSnifferAdvancements;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

// Gives off a full redstone signal on every side while its channel is on. Checks the channel every
// redstone tick, so it also catches up after its chunk was unloaded.
public class WirelessReceiverBlock extends WirelessBlock {
    public static final MapCodec<WirelessReceiverBlock> CODEC = createCodec(WirelessReceiverBlock::new);
    private static final int CHECK_TICKS = 2;

    public WirelessReceiverBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<WirelessReceiverBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        WirelessChannels channels = WirelessChannels.get(world.getServer());
        boolean active = channels.isActive(getChannel(world, pos));
        if (active && !state.get(POWERED)) {
            remoteAdvancement(channels.activePulseSource(getChannel(world, pos)), world, pos);
        }
        if (active != state.get(POWERED)) {
            world.setBlockState(pos, state.with(POWERED, active), Block.NOTIFY_ALL);
        }
        world.scheduleBlockTick(pos, this, CHECK_TICKS);
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!oldState.isOf(this) && !world.isClient) {
            world.scheduleBlockTick(pos, this, 1);
        }
    }

    @Override
    protected boolean emitsRedstonePower(BlockState state) {
        return true;
    }

    @Override
    protected int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        return state.get(POWERED) ? 15 : 0;
    }

    // Redstone Sniffer advancement: a remote pressed far away (or in another dimension) turned this receiver on
    private static void remoteAdvancement(WirelessChannels.PulseSource source, ServerWorld world, BlockPos pos) {
        if (source == null) {
            return;
        }
        ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(source.player());
        if (player != null && (source.pos().dimension() != world.getRegistryKey()
                || !source.pos().pos().isWithinDistance(pos, RedstoneSnifferAdvancements.FAR))) {
            RedstoneSnifferAdvancements.grant(player, "remote_far");
        }
    }
}
