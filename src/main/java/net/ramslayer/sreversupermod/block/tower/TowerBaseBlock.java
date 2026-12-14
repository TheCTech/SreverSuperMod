package net.ramslayer.sreversupermod.block.tower;

import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;
import net.ramslayer.sreversupermod.item.ModItems;
import org.jetbrains.annotations.Nullable;


public class TowerBaseBlock extends TowerBlock implements BlockEntityProvider {
    // Two tower bases can't be closer than this horizontally (straight-line X/Z distance, height is ignored)
    public static final int MIN_TOWER_SPACING = 32;
    public TowerBaseBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockPos findBase(BlockView world, BlockPos pos) {
        return pos;
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos nearby = findNearbyBase(ctx.getWorld(), ctx.getBlockPos());
        if (nearby != null) {
            PlayerEntity player = ctx.getPlayer();
            if (player != null && !ctx.getWorld().isClient) {
                int distance = (int) Math.floor(horizontalDistance(ctx.getBlockPos(), nearby));
                player.sendMessage(Text.translatable("message.sreversupermod.tower.too_close", MIN_TOWER_SPACING, distance), true);
            }
            return null;
        }
        return super.getPlacementState(ctx);
    }

    // Another tower base closer than MIN_TOWER_SPACING horizontally, at any height, or null
    @Nullable
    public static BlockPos findNearbyBase(World world, BlockPos pos) {
        // Covers every chunk a base within MIN_TOWER_SPACING could be in
        int chunkRadius = (MIN_TOWER_SPACING >> 4) + 1;
        int centerX = pos.getX() >> 4;
        int centerZ = pos.getZ() >> 4;
        for (int cx = centerX - chunkRadius; cx <= centerX + chunkRadius; cx++) {
            for (int cz = centerZ - chunkRadius; cz <= centerZ + chunkRadius; cz++) {
                // Only loaded chunks, placing a block never loads anything
                Chunk chunk = world.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                for (BlockPos other : chunk.getBlockEntityPositions()) {
                    if (!other.equals(pos) && horizontalDistance(pos, other) < MIN_TOWER_SPACING
                            && world.getBlockState(other).getBlock() instanceof TowerBaseBlock) {
                        return other;
                    }
                }
            }
        }
        return null;
    }

    private static double horizontalDistance(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);

        if (!world.isClient && placer instanceof PlayerEntity player && world.getBlockEntity(pos) instanceof TowerBaseBlockEntity base) {
            base.setOwner(player.getUuid());
            if (player instanceof ServerPlayerEntity serverPlayer) {
                TowerAdvancements.onPlaced(serverPlayer);
            }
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
