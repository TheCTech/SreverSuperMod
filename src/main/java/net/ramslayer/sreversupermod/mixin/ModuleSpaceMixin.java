package net.ramslayer.sreversupermod.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerModuleBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public class ModuleSpaceMixin {

    @Inject(method = "canPlace", at = @At("RETURN"), cancellable = true)
    private void blockModuleSpace(ItemPlacementContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && TowerModuleBlock.isInsideModule(context.getWorld(), context.getBlockPos())) {
            cir.setReturnValue(false);
        }
    }
}
