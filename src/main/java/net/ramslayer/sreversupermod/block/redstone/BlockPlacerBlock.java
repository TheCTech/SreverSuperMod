package net.ramslayer.sreversupermod.block.redstone;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.power.RedstoneSnifferAdvancements;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.dispenser.BlockPlacementDispenserBehavior;
import net.minecraft.block.dispenser.DispenserBehavior;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPointer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldEvents;
import net.minecraft.world.event.GameEvent;

// A dispenser that only places blocks in front of itself.
public class BlockPlacerBlock extends DispenserBlock {
    public static final MapCodec<BlockPlacerBlock> CODEC = createCodec(BlockPlacerBlock::new);
    private static final DispenserBehavior PLACE = new BlockPlacementDispenserBehavior();

    public BlockPlacerBlock(Settings settings) {
        super(settings);
    }

    @Override
    public MapCodec<BlockPlacerBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void dispense(ServerWorld world, BlockState state, BlockPos pos) {
        if (!(world.getBlockEntity(pos) instanceof BlockPlacerBlockEntity blockEntity)) {
            return;
        }
        int slot = blockEntity.chooseNonEmptySlot(world.random);
        ItemStack stack = slot < 0 ? ItemStack.EMPTY : blockEntity.getStack(slot);
        if (!(stack.getItem() instanceof BlockItem)) {
            world.syncWorldEvent(WorldEvents.DISPENSER_FAILS, pos, 0);
            world.emitGameEvent(GameEvent.BLOCK_ACTIVATE, pos, GameEvent.Emitter.of(state));
            return;
        }
        boolean placingPlacer = stack.getItem() instanceof BlockItem item && item.getBlock() instanceof BlockPlacerBlock;
        blockEntity.setStack(slot, PLACE.dispense(new BlockPointer(world, pos, state, blockEntity), stack));
        if (placingPlacer && world.getBlockState(pos.offset(state.get(FACING))).getBlock() instanceof BlockPlacerBlock) {
            // Redstone Sniffer advancement, for every Sniffer close enough to see it
            for (ServerPlayerEntity player : world.getPlayers(nearby -> nearby.squaredDistanceTo(Vec3d.ofCenter(pos)) <= 16 * 16)) {
                RedstoneSnifferAdvancements.grant(player, "placer_placing_placer");
            }
        }
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new BlockPlacerBlockEntity(pos, state);
    }
}
