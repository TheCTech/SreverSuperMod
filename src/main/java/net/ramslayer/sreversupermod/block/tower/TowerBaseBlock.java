package net.ramslayer.sreversupermod.block.tower;

import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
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

    // TODO: Remove test item debug info
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(ModItems.TEST_ITEM)) {
            return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
        }
        if (!world.isClient && world.getBlockEntity(pos) instanceof TowerBaseBlockEntity base) {
            base.sendDebugInfo(player);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof TowerBaseBlockEntity base) {
            base.scanNow();
            player.openHandledScreen(base);
        }
        return ActionResult.success(world.isClient);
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
