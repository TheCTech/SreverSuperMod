package net.ramslayer.sreversupermod.event;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.KilledByPlayerLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.EnchantedCountIncreaseLootFunction;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;

// The warden drops 2-4 echo shards when killed by a player, +0-1 per Looting level
public class WardenEchoShards {
    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin() || !key.equals(EntityType.WARDEN.getLootTableId())) {
                return;
            }
            tableBuilder.pool(LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(KilledByPlayerLootCondition.builder())
                    .with(ItemEntry.builder(Items.ECHO_SHARD)
                            .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(2, 4)))
                            .apply(EnchantedCountIncreaseLootFunction.builder(registries, UniformLootNumberProvider.create(0, 1)))));
        });
    }
}
