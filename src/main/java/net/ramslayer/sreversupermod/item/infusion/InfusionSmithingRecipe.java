package net.ramslayer.sreversupermod.item.infusion;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SmithingRecipe;
import net.minecraft.recipe.input.SmithingRecipeInput;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.World;

import java.util.Optional;

// One smithing recipe for every tool + infusion pair (recipe/infusion.json): empty template, "base" tools,
// "addition" infusions. The tool keeps its other enchants and gets the infusion's enchant at the infusion's tier.
// No result if the tool already has that tier or higher, or an incompatible enchant (Fortune / Silk Touch).
// REI shows every pair through compat/rei/SreverReiPlugin. Replaced lower tiers are refunded by InfusionSmithingRefundMixin.
public class InfusionSmithingRecipe implements SmithingRecipe {
    private final Ingredient base;
    private final Ingredient addition;

    public InfusionSmithingRecipe(Ingredient base, Ingredient addition) {
        this.base = base;
        this.addition = addition;
    }

    public Ingredient getBase() {
        return base;
    }

    public Ingredient getAddition() {
        return addition;
    }

    @Override
    public boolean testTemplate(ItemStack stack) {
        return stack.isEmpty();
    }

    @Override
    public boolean testBase(ItemStack stack) {
        return base.test(stack);
    }

    @Override
    public boolean testAddition(ItemStack stack) {
        return addition.test(stack) && stack.getItem() instanceof InfusionItem;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, World world) {
        return testTemplate(input.template()) && testBase(input.base()) && testAddition(input.addition());
    }

    @Override
    public ItemStack craft(SmithingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return apply(input.base(), input.addition(), lookup);
    }

    public static ItemStack apply(ItemStack base, ItemStack addition, RegistryWrapper.WrapperLookup lookup) {
        if (base.isEmpty() || !(addition.getItem() instanceof InfusionItem infusion)) {
            return ItemStack.EMPTY;
        }
        Optional<RegistryEntry.Reference<Enchantment>> optional = lookup.getWrapperOrThrow(RegistryKeys.ENCHANTMENT)
                .getOptional(infusion.getEnchantment());
        if (optional.isEmpty()) {
            return ItemStack.EMPTY;
        }
        RegistryEntry<Enchantment> enchantment = optional.get();
        if (!enchantment.value().isSupportedItem(base)) {
            return ItemStack.EMPTY;
        }
        if (EnchantmentHelper.getLevel(enchantment, base) >= infusion.getTier()) {
            return ItemStack.EMPTY;
        }
        for (RegistryEntry<Enchantment> other : EnchantmentHelper.getEnchantments(base).getEnchantments()) {
            if (!other.equals(enchantment) && !Enchantment.canBeCombined(enchantment, other)) {
                return ItemStack.EMPTY;
            }
        }
        ItemStack result = base.copyWithCount(1);
        EnchantmentHelper.apply(result, builder -> builder.set(enchantment, infusion.getTier()));
        return result;
    }

    @Override
    public ItemStack getResult(RegistryWrapper.WrapperLookup lookup) {
        ItemStack[] bases = base.getMatchingStacks();
        ItemStack[] additions = addition.getMatchingStacks();
        return bases.length > 0 && additions.length > 0 ? apply(bases[0], additions[0], lookup) : ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Infusions.SMITHING_SERIALIZER;
    }

    public static class Serializer implements RecipeSerializer<InfusionSmithingRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        private static final MapCodec<InfusionSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("base").forGetter(InfusionSmithingRecipe::getBase),
                Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("addition").forGetter(InfusionSmithingRecipe::getAddition)
        ).apply(instance, InfusionSmithingRecipe::new));
        private static final PacketCodec<RegistryByteBuf, InfusionSmithingRecipe> PACKET_CODEC = PacketCodec.tuple(
                Ingredient.PACKET_CODEC, InfusionSmithingRecipe::getBase,
                Ingredient.PACKET_CODEC, InfusionSmithingRecipe::getAddition,
                InfusionSmithingRecipe::new);

        @Override
        public MapCodec<InfusionSmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public PacketCodec<RegistryByteBuf, InfusionSmithingRecipe> packetCodec() {
            return PACKET_CODEC;
        }
    }
}
