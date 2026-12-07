package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

// Turns its channel on while it receives a redstone signal.
public class WirelessTransmitterBlock extends WirelessBlock {
    public static final MapCodec<WirelessTransmitterBlock> CODEC = createCodec(WirelessTransmitterBlock::new);

    public WirelessTransmitterBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<WirelessTransmitterBlock> getCodec() {
        return CODEC;
    }

    private void update(World world, BlockPos pos, BlockState state) {
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }
        boolean powered = world.isReceivingRedstonePower(pos);
        if (powered != state.get(POWERED)) {
            state = state.with(POWERED, powered);
            world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
        }
        WirelessChannels.get(serverWorld.getServer()).setTransmitter(GlobalPos.create(world.getRegistryKey(), pos.toImmutable()),
                powered ? getChannel(world, pos) : -1);
    }

    @Override
    protected void onChannelChanged(ServerWorld world, BlockPos pos, BlockState state) {
        update(world, pos, state);
    }

    @Override
    protected void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        update(world, pos, state);
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!oldState.isOf(this)) {
            update(world, pos, state);
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.isOf(this) && world instanceof ServerWorld serverWorld) {
            WirelessChannels.get(serverWorld.getServer()).setTransmitter(GlobalPos.create(world.getRegistryKey(), pos.toImmutable()), -1);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
