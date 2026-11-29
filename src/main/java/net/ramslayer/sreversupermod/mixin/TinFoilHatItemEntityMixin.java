package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A Tin Foil Hat dropped on the ground (taken off, thrown or dropped on death) crumples right away
@Mixin(ItemEntity.class)
public abstract class TinFoilHatItemEntityMixin {
    @Shadow
    public abstract ItemStack getStack();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void crumpleTinFoilHat(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (getStack().isOf(ModItems.TIN_FOIL_HAT) && self.getWorld() instanceof ServerWorld world) {
            TinFoilHat.crumple(world, self.getPos());
            self.discard();
            ci.cancel();
        }
    }
}
