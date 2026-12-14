package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.ramslayer.sreversupermod.block.redstone.ItemUserBlockEntity;
import net.ramslayer.sreversupermod.power.RedstoneSnifferAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Redstone Sniffer advancement: an ender pearl thrown by an Item User teleports its bound player from far away
@Mixin(EnderPearlEntity.class)
public class ItemUserPearlMixin {
    @Inject(method = "onCollision", at = @At("HEAD"))
    private void itemUserPearlAdvancement(HitResult hitResult, CallbackInfo ci) {
        EnderPearlEntity pearl = (EnderPearlEntity) (Object) this;
        Entity owner = pearl.getOwner();
        if (!pearl.getWorld().isClient() && owner instanceof ServerPlayerEntity player && player.getWorld() == pearl.getWorld()
                && pearl.getCommandTags().contains(ItemUserBlockEntity.ITEM_USER_PROJECTILE_TAG)
                && player.squaredDistanceTo(pearl) >= RedstoneSnifferAdvancements.FAR * RedstoneSnifferAdvancements.FAR) {
            RedstoneSnifferAdvancements.grant(player, "pearl_far");
        }
    }
}
