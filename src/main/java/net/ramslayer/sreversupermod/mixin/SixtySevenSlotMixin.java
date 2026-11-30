package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.ramslayer.sreversupermod.power.SixtySeven;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets clicks, shift-clicks and hotbar swaps in any screen fill Mario's own inventory slots to 67.
 * Slots of chests and other containers are untouched, so they still take 64.
 * Uses the slot's own cap (getMaxItemCount()), so armor slots still hold 1.
 */
@Mixin(Slot.class)
public abstract class SixtySevenSlotMixin {
    @Shadow @Final public Inventory inventory;

    @Shadow public abstract int getMaxItemCount();

    @Inject(method = "getMaxItemCount(Lnet/minecraft/item/ItemStack;)I", at = @At("RETURN"), cancellable = true)
    private void sixtySevenMaxItemCount(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (this.inventory instanceof PlayerInventory playerInventory) {
            cir.setReturnValue(SixtySeven.maxCount(playerInventory.player, stack, this.getMaxItemCount(), cir.getReturnValueI()));
        }
    }
}
