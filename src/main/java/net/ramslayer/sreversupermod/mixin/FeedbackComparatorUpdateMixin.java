package net.ramslayer.sreversupermod.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.ModBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla only tells real comparators when a container's contents change; tell feedback comparators too.
@Mixin(World.class)
public abstract class FeedbackComparatorUpdateMixin {
    @Inject(method = "updateComparators", at = @At("TAIL"))
    private void sreversupermod$updateFeedbackComparators(BlockPos pos, Block block, CallbackInfo ci) {
        World world = (World) (Object) this;
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos neighborPos = pos.offset(direction);
            if (!world.isChunkLoaded(neighborPos)) {
                continue;
            }
            BlockState neighbor = world.getBlockState(neighborPos);
            if (neighbor.isOf(ModBlocks.FEEDBACK_COMPARATOR)) {
                world.updateNeighbor(neighbor, neighborPos, block, pos, false);
            } else if (neighbor.isSolidBlock(world, neighborPos)) {
                neighborPos = neighborPos.offset(direction);
                neighbor = world.getBlockState(neighborPos);
                if (neighbor.isOf(ModBlocks.FEEDBACK_COMPARATOR)) {
                    world.updateNeighbor(neighbor, neighborPos, block, pos, false);
                }
            }
        }
    }
}
