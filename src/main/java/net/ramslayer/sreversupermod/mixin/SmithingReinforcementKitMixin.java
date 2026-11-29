package net.ramslayer.sreversupermod.mixin;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.SmithingTransformRecipe;
import net.minecraft.recipe.input.SmithingRecipeInput;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.ramslayer.sreversupermod.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The recipe/reinforcement/*.json results list only Unbreaking V + Mending (that's what REI shows),
// which would replace the gear's other enchantments. Keep them and add the two on top instead.
@Mixin(SmithingTransformRecipe.class)
public class SmithingReinforcementKitMixin {

    @Inject(method = "craft(Lnet/minecraft/recipe/input/SmithingRecipeInput;Lnet/minecraft/registry/RegistryWrapper$WrapperLookup;)Lnet/minecraft/item/ItemStack;", at = @At("RETURN"), cancellable = true)
    private void keepOtherEnchantments(SmithingRecipeInput input, RegistryWrapper.WrapperLookup lookup, CallbackInfoReturnable<ItemStack> cir) {
        if (!input.addition().isOf(ModItems.REINFORCEMENT_KIT) || input.base().isEmpty()) {
            return;
        }
        ItemStack result = input.base().copyWithCount(1);
        RegistryWrapper.Impl<Enchantment> enchantments = lookup.getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        RegistryEntry<Enchantment> unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING);
        RegistryEntry<Enchantment> mending = enchantments.getOrThrow(Enchantments.MENDING);

        EnchantmentHelper.apply(result, builder -> {
            builder.set(unbreaking, Math.max(5, builder.getLevel(unbreaking)));
            builder.set(mending, 1);
        });
        cir.setReturnValue(result);
    }
}
