package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Keeps the synced hologram flag in step with the "hologram" tag, and stops holograms dropping items
@Mixin(Entity.class)
public abstract class HologramMobEntityMixin {
    @Inject(method = "addCommandTag", at = @At("RETURN"))
    private void sreversupermod$hologramTagAdded(String tag, CallbackInfoReturnable<Boolean> cir) {
        if (HologramMobs.TAG.equals(tag)) {
            HologramMobs.syncTag((Entity) (Object) this);
        }
    }

    @Inject(method = "removeCommandTag", at = @At("RETURN"))
    private void sreversupermod$hologramTagRemoved(String tag, CallbackInfoReturnable<Boolean> cir) {
        if (HologramMobs.TAG.equals(tag)) {
            HologramMobs.syncTag((Entity) (Object) this);
        }
    }

    // /summon with {Tags:["hologram"]}, /data merge, and entities loading from disk
    @Inject(method = "readNbt", at = @At("TAIL"))
    private void sreversupermod$hologramTagLoaded(NbtCompound nbt, CallbackInfo ci) {
        HologramMobs.syncTag((Entity) (Object) this);
    }

    // Loot, equipment, eggs, wool and anything else a hologram would drop
    @Inject(method = "dropStack(Lnet/minecraft/item/ItemStack;F)Lnet/minecraft/entity/ItemEntity;", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$hologramDropsNothing(ItemStack stack, float yOffset, CallbackInfoReturnable<ItemEntity> cir) {
        if (HologramMobs.isHologram((Entity) (Object) this)) {
            cir.setReturnValue(null);
        }
    }
}
