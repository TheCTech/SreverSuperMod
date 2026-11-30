package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.ramslayer.sreversupermod.power.SixtySeven;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * PlayerInventory inherits getMaxCount(ItemStack) from Inventory's default method, so it is overridden here.
 * This covers item pickups and any code that inserts straight into the player's inventory.
 */
@Mixin(PlayerInventory.class)
public abstract class SixtySevenPlayerInventoryMixin implements Inventory {
    @Shadow @Final public PlayerEntity player;

    @Override
    public int getMaxCount(ItemStack stack) {
        int original = Math.min(this.getMaxCountPerStack(), stack.getMaxCount());
        return SixtySeven.maxCount(this.player, stack, this.getMaxCountPerStack(), original);
    }
}
