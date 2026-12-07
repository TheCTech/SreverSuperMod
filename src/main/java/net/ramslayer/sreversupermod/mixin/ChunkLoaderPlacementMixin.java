package net.ramslayer.sreversupermod.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.block.redstone.ChunkLoaderBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The chunk loader's model sticks 4px into the space above it, so only a lever standing on top of it
// can be placed there. Levers only go on its top and bottom, never on its sides.
@Mixin(BlockItem.class)
public abstract class ChunkLoaderPlacementMixin {
    @Inject(method = "canPlace", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$keepChunkLoaderTopFree(ItemPlacementContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (context.getWorld().getBlockState(context.getBlockPos().down()).isOf(ModBlocks.CHUNK_LOADER)
                && !ChunkLoaderBlock.isLeverOnTop(state)) {
            cir.setReturnValue(false);
        } else if (state.isOf(Blocks.LEVER) && state.get(LeverBlock.FACE) == BlockFace.WALL
                && context.getWorld().getBlockState(context.getBlockPos().offset(state.get(LeverBlock.FACING).getOpposite())).isOf(ModBlocks.CHUNK_LOADER)) {
            cir.setReturnValue(false);
        }
    }
}
