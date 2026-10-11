package net.ramslayer.sreversupermod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHoeItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FarmlandBlock.class)
public class FarmlandTrampleMixin {

    // Farmers step: philosophers at the unlock level never turn farmland back into dirt by landing on it
    @WrapOperation(method = "onLandedUpon", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/FarmlandBlock;setToDirt(Lnet/minecraft/entity/Entity;Lnet/minecraft/block/BlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)V"))
    private void skipTrampleWithFarmersStep(Entity entity, BlockState state, World world, BlockPos pos, Operation<Void> original) {
        if (!PotatoHoeItem.hasFarmersStep(entity)) {
            original.call(entity, state, world, pos);
        }
    }
}