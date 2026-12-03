package net.ramslayer.sreversupermod.item;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SmithingRecipe;
import net.minecraft.recipe.input.SmithingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;

// One smithing recipe for the Reinforcement Kit (recipe/reinforcement.json): empty template, any item in
// #sreversupermod:reinforceable as base, the kit as addition. Keeps the gear's enchants and adds Unbreaking V + Mending.
// REI shows one display per item through compat/rei/SreverReiPlugin.
public class ReinforcementSmithingRecipe implements SmithingRecipe {
    public static final RecipeSerializer<ReinforcementSmithingRecipe> SERIALIZER = Registry.register(
            Registries.RECIPE_SERIALIZER, SreverSuperMod.id("reinforcement"), new Serializer());

    private final Ingredient base;
    private final Ingredient addition;

    public ReinforcementSmithingRecipe(Ingredient base, Ingredient addition) {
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
        return addition.test(stack);
    }

    @Override
    public boolean matches(SmithingRecipeInput input, World world) {
        return testTemplate(input.template()) && testBase(input.base()) && testAddition(input.addition());
    }

    @Override
    public ItemStack craft(SmithingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return apply(input.base(), lookup);
    }

    public static ItemStack apply(ItemStack base, RegistryWrapper.WrapperLookup lookup) {
        if (base.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = base.copyWithCount(1);
        RegistryWrapper.Impl<Enchantment> enchantments = lookup.getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        RegistryEntry<Enchantment> unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING);
        RegistryEntry<Enchantment> mending = enchantments.getOrThrow(Enchantments.MENDING);
        EnchantmentHelper.apply(result, builder -> {
            builder.set(unbreaking, Math.max(5, builder.getLevel(unbreaking)));
            builder.set(mending, 1);
        });
        return result;
    }

    @Override
    public ItemStack getResult(RegistryWrapper.WrapperLookup lookup) {
        ItemStack[] bases = base.getMatchingStacks();
        return bases.length > 0 ? apply(bases[0], lookup) : ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    public static class Serializer implements RecipeSerializer<ReinforcementSmithingRecipe> {
        private static final MapCodec<ReinforcementSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("base").forGetter(ReinforcementSmithingRecipe::getBase),
                Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("addition").forGetter(ReinforcementSmithingRecipe::getAddition)
        ).apply(instance, ReinforcementSmithingRecipe::new));
        private static final PacketCodec<RegistryByteBuf, ReinforcementSmithingRecipe> PACKET_CODEC = PacketCodec.tuple(
                Ingredient.PACKET_CODEC, ReinforcementSmithingRecipe::getBase,
                Ingredient.PACKET_CODEC, ReinforcementSmithingRecipe::getAddition,
                ReinforcementSmithingRecipe::new);

        @Override
        public MapCodec<ReinforcementSmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public PacketCodec<RegistryByteBuf, ReinforcementSmithingRecipe> packetCodec() {
            return PACKET_CODEC;
        }
    }
}
