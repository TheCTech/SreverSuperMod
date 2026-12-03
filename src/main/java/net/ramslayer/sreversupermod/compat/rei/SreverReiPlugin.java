package net.ramslayer.sreversupermod.compat.rei;

import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.plugin.common.displays.DefaultSmithingDisplay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmithingRecipe;
import net.minecraft.registry.RegistryWrapper;
import net.ramslayer.sreversupermod.item.ReinforcementSmithingRecipe;
import net.ramslayer.sreversupermod.item.infusion.InfusionSmithingRecipe;
import net.ramslayer.sreversupermod.item.infusion.Infusions;

import java.util.List;
import java.util.Optional;

// REI (dev client only): one smithing display per (base, addition) pair of every infusion / reinforcement recipe,
// so each slot holds a single stack and nothing cycles. A single cycling display can't stay in sync: every slot
// cycles on its own timer, and when the recipe screen is opened for an item (e.g. usages of an infusion) REI pins
// the slot holding that item to it while the other slots keep cycling from the start, showing mismatched triples
public class SreverReiPlugin implements REIClientPlugin {

    @Override
    public void registerEntries(EntryRegistry registry) {
        registry.removeEntryIf(entry -> entry.getValue() instanceof ItemStack stack
                && Infusions.isInfusionBook(stack));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return;
        }
        RegistryWrapper.WrapperLookup lookup = client.world.getRegistryManager();
        for (RecipeEntry<SmithingRecipe> entry : client.world.getRecipeManager().listAllOfType(RecipeType.SMITHING)) {
            if (entry.value() instanceof ReinforcementSmithingRecipe reinforcement) {
                for (ItemStack base : reinforcement.getBase().getMatchingStacks()) {
                    for (ItemStack addition : reinforcement.getAddition().getMatchingStacks()) {
                        add(registry, entry, base, addition, ReinforcementSmithingRecipe.apply(base, lookup));
                    }
                }
            } else if (entry.value() instanceof InfusionSmithingRecipe recipe) {
                for (ItemStack base : recipe.getBase().getMatchingStacks()) {
                    for (ItemStack addition : recipe.getAddition().getMatchingStacks()) {
                        add(registry, entry, base, addition, InfusionSmithingRecipe.apply(base, addition, lookup));
                    }
                }
            }
        }
    }

    // only two inputs (no template slot; these recipes take none), so DefaultSmithingCategory uses its plain layout
    private static void add(DisplayRegistry registry, RecipeEntry<SmithingRecipe> entry,
                            ItemStack base, ItemStack addition, ItemStack result) {
        if (result.isEmpty()) {
            return;
        }
        List<EntryIngredient> inputs = List.of(EntryIngredients.of(base.copy()), EntryIngredients.of(addition.copy()));
        registry.add(new DefaultSmithingDisplay(inputs, List.of(EntryIngredients.of(result)), Optional.of(entry.id())));
    }
}
