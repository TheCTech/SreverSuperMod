package net.ramslayer.sreversupermod.effect;

import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Iron Miner: Forged Focus is deliberately a long brew (the person he's based on hates brewing):
// Awkward + Iron Block -> Rust, + Blaze Powder -> Molten, + Iron Nugget -> Tempered, + Iron Ingot -> Forged Focus (12 min)
// Anyone can brew them, including the splash, lingering and tipped arrow variants
public class ModPotions {
    public static final RegistryEntry<Potion> RUST = register("rust", new Potion("rust"));
    public static final RegistryEntry<Potion> MOLTEN = register("molten", new Potion("molten"));
    public static final RegistryEntry<Potion> TEMPERED = register("tempered", new Potion("tempered"));
    public static final RegistryEntry<Potion> FORGED_FOCUS = register("forged_focus",
            new Potion("forged_focus", new StatusEffectInstance(ModEffects.FORGED_FOCUS, 12 * 60 * 20)));

    private static RegistryEntry<Potion> register(String name, Potion potion) {
        return Registry.registerReference(Registries.POTION, SreverSuperMod.id(name), potion);
    }

    public static void registerModPotions() {
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.registerPotionRecipe(Potions.AWKWARD, Items.IRON_BLOCK, RUST);
            builder.registerPotionRecipe(RUST, Items.BLAZE_POWDER, MOLTEN);
            builder.registerPotionRecipe(MOLTEN, Items.IRON_NUGGET, TEMPERED);
            builder.registerPotionRecipe(TEMPERED, Items.IRON_INGOT, FORGED_FOCUS);
        });
    }

    public static boolean isModPotion(ItemStack stack) {
        PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (contents == null || contents.potion().isEmpty()) {
            return false;
        }
        RegistryEntry<Potion> potion = contents.potion().get();
        return potion.equals(RUST) || potion.equals(MOLTEN) || potion.equals(TEMPERED) || potion.equals(FORGED_FOCUS);
    }

}
