package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.tower.TowerSegmentBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(LivingEntity.class)
public class TowerClimbMixin {
    @Shadow
    private Optional<BlockPos> climbingPos;

    @Inject(method = "isClimbing", at = @At("RETURN"), cancellable = true)
    private void climbTowerSegment(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (cir.getReturnValueZ() || entity.isSpectator() || !entity.isPlayer()) {
            return;
        }
        World world = entity.getWorld();
        Box box = entity.getBoundingBox().expand(0.05, 0, 0.05);
        for (BlockPos pos : BlockPos.iterate(BlockPos.ofFloored(box.minX, box.minY, box.minZ), BlockPos.ofFloored(box.maxX, box.maxY, box.maxZ))) {
            if (world.getBlockState(pos).getBlock() instanceof TowerSegmentBlock) {
                BlockPos blockPos = pos.toImmutable();
                boolean touching = world.getBlockState(blockPos).getCollisionShape(world, blockPos).getBoundingBoxes().stream()
                        .anyMatch(part -> part.offset(blockPos).intersects(box));
                if (touching) {
                    climbingPos = Optional.of(blockPos);
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
    }
}
