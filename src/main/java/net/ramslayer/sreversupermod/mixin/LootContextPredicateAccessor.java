package net.ramslayer.sreversupermod.mixin;

import net.minecraft.loot.condition.LootCondition;
import net.minecraft.predicate.entity.LootContextPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

// Lets VisitCredit read the conditions of location criteria to find the ones a biome or structure completes
@Mixin(LootContextPredicate.class)
public interface LootContextPredicateAccessor {
    @Accessor("conditions")
    List<LootCondition> sreversupermod$getConditions();
}
