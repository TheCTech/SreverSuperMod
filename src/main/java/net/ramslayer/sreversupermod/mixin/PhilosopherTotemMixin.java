package net.ramslayer.sreversupermod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.ramslayer.sreversupermod.power.DeathProficiency;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Totems crafted by an Ancient Philosopher don't count as totems for anyone without Death Proficiency
@Mixin(LivingEntity.class)
public abstract class PhilosopherTotemMixin {
    @WrapOperation(method = "tryUseTotem", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z"))
    private boolean sreversupermod$philosopherTotemOnly(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) && DeathProficiency.canUseTotem((LivingEntity) (Object) this, stack);
    }
}
