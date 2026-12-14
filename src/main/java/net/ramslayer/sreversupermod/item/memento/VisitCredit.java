package net.ramslayer.sreversupermod.item.memento;

import net.minecraft.advancement.AdvancementCriterion;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.advancement.criterion.TickCriterion;
import net.minecraft.loot.condition.EntityPropertiesLootCondition;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.predicate.entity.LocationPredicate;
import net.minecraft.predicate.entity.LootContextPredicate;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.Structure;
import net.ramslayer.sreversupermod.mixin.LootContextPredicateAccessor;

import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

// Grants every "minecraft:location" criterion (vanilla Adventuring Time, M Temp's every structure...)
// that standing in a biome or structure would complete, as if the player had been there.
public class VisitCredit {

    // Returns how many criteria were newly granted
    public static int grantBiome(ServerPlayerEntity player, RegistryKey<Biome> biome) {
        return grant(player, location -> matches(location.biomes(), biome));
    }

    public static int grantStructure(ServerPlayerEntity player, RegistryKey<Structure> structure) {
        return grant(player, location -> matches(location.structures(), structure));
    }

    private static <T> boolean matches(Optional<RegistryEntryList<T>> list, RegistryKey<T> key) {
        return list.isPresent() && list.get().stream().anyMatch(entry -> entry.matchesKey(key));
    }

    private static int grant(ServerPlayerEntity player, Predicate<LocationPredicate> test) {
        int granted = 0;
        for (AdvancementEntry entry : player.server.getAdvancementLoader().getAdvancements()) {
            for (Map.Entry<String, AdvancementCriterion<?>> criterion : entry.value().criteria().entrySet()) {
                if (criterion.getValue().trigger() != Criteria.LOCATION
                        || !(criterion.getValue().conditions() instanceof TickCriterion.Conditions conditions)
                        || !matchesPlayer(conditions.player(), test)) {
                    continue;
                }
                if (player.getAdvancementTracker().grantCriterion(entry, criterion.getKey())) {
                    granted++;
                }
            }
        }
        return granted;
    }

    private static boolean matchesPlayer(Optional<LootContextPredicate> player, Predicate<LocationPredicate> test) {
        if (player.isEmpty()) {
            return false;
        }
        for (LootCondition condition : ((LootContextPredicateAccessor) player.get()).sreversupermod$getConditions()) {
            if (condition instanceof EntityPropertiesLootCondition properties
                    && properties.predicate()
                    .flatMap(predicate -> predicate.location().located())
                    .filter(test).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
