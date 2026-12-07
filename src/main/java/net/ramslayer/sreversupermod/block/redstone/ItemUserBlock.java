package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

// An upgraded Block Placer: right-clicks with its item like a player would. Powering it presses
// right-click and unpowering it lets go, so a longer pulse draws a bow further. A soul orb in its
// second slot makes it act as the orb's player.
public class ItemUserBlock extends DispenserBlock {
    public static final MapCodec<ItemUserBlock> CODEC = createCodec(ItemUserBlock::new);

    public ItemUserBlock(Settings settings) {
        super(settings);
    }

    @Override
    public MapCodec<ItemUserBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (world.getBlockEntity(pos) instanceof ItemUserBlockEntity blockEntity) {
            player.openHandledScreen(blockEntity);
        }
        return ActionResult.CONSUME;
    }

    @Override
    protected void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        boolean powered = world.isReceivingRedstonePower(pos) || world.isReceivingRedstonePower(pos.up());
        boolean triggered = state.get(TRIGGERED);
        if (powered && !triggered) {
            world.scheduleBlockTick(pos, this, 4);
            world.setBlockState(pos, state.with(TRIGGERED, true), Block.NOTIFY_LISTENERS);
        } else if (!powered && triggered) {
            BlockState released = state.with(TRIGGERED, false);
            world.setBlockState(pos, released, Block.NOTIFY_LISTENERS);
            if (world instanceof ServerWorld serverWorld && world.getBlockEntity(pos) instanceof ItemUserBlockEntity blockEntity) {
                blockEntity.release(serverWorld, pos, released);
            }
        }
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!(world.getBlockEntity(pos) instanceof ItemUserBlockEntity blockEntity)) {
            return;
        }
        if (blockEntity.isCharging()) {
            blockEntity.finishEatingIfDone(world, pos, state);
        } else {
            blockEntity.use(world, pos, state);
        }
    }

    @Override
    protected void dispense(ServerWorld world, BlockState state, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof ItemUserBlockEntity blockEntity) {
            blockEntity.use(world, pos, state);
        }
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ItemUserBlockEntity(pos, state);
    }
}
