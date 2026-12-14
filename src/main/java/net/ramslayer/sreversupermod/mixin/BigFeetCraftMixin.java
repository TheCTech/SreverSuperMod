package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.power.fifaplayer.BigFeet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Gives boots crafted by the Big Feet origin a random shoe size
@Mixin(Item.class)
public class BigFeetCraftMixin {
    @Inject(method = "onCraftByPlayer", at = @At("HEAD"))
    private void sreversupermod$rollShoeSize(ItemStack stack, World world, PlayerEntity player, CallbackInfo ci) {
        if (!world.isClient) {
            BigFeet.onCrafted(stack, player);
        }
    }
}
