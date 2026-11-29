package net.ramslayer.sreversupermod.block.tower;

import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;
import net.ramslayer.sreversupermod.item.ModItems;
import org.jetbrains.annotations.Nullable;


public class TowerBaseBlock extends TowerBlock implements BlockEntityProvider {
    public TowerBaseBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockPos findBase(BlockView world, BlockPos pos) {
        return pos;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);

        if (!world.isClient && placer instanceof PlayerEntity player && world.getBlockEntity(pos) instanceof TowerBaseBlockEntity base) {
            base.setOwner(player.getUuid());
        }
    }

    // Lets the tower's chunk unload again once the base is gone (broken, collapsed or replaced)
    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world instanceof ServerWorld serverWorld) {
            TowerChunkLoader.release(serverWorld, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!canEdit(world, pos, player)) {
            sendNotOwnerMessage(world, player);
            return ActionResult.success(world.isClient);
        }
        if (!world.isClient && world.getBlockEntity(pos) instanceof TowerBaseBlockEntity base) {
            base.scanNow();
            player.openHandledScreen(base);
        }
        return ActionResult.success(world.isClient);
    }


    // Only once all segments are gone
    @Override
    protected boolean isExposed(BlockView world, BlockPos pos, BlockState state) {
        return !(world.getBlockState(pos.up()).getBlock() instanceof TowerSegmentBlock);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TowerBaseBlockEntity(pos, state);
    }


    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient || type != ModBlockEntities.TOWER_BASE) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<TowerBaseBlockEntity>) TowerBaseBlockEntity::tick;
    }
}
