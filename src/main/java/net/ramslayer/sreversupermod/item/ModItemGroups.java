package net.ramslayer.sreversupermod.item;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ModItemGroups {
    public static final ItemGroup TEST_ITEM_GROUP = Registry.register(Registries.ITEM_GROUP,
            Identifier.of(SreverSuperMod.MOD_ID, "test_item_group"),
            FabricItemGroup.builder().icon(() -> new ItemStack(ModItems.TEST_ITEM))
                    .displayName(Text.translatable("itemgroup.sreversupermod.test_item_group"))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.TEST_ITEM);
                        entries.add(ModItems.BASKETBALL);
                        entries.add(ModItems.POTATO_HOE);
                        entries.add(ModItems.GOLDEN_POTATO);
                        entries.add(ModItems.ONE_HIT_WONDER);
                        entries.add(ModBlocks.TOWER_BASE);
                        entries.add(ModBlocks.TOWER_SEGMENT);
                        entries.add(ModBlocks.TEST_MODULE);
                        entries.add(ModBlocks.SIMPLE_HARMING_MODULE);
                        entries.add(ModBlocks.PIG_CONTROL_MODULE);
                        entries.add(ModBlocks.ENTITY_TARGETING_MODULE);
                        entries.add(ModBlocks.TAG_TARGETING_MODULE);
                        entries.add(ModBlocks.NAME_TARGETING_MODULE);
                        entries.add(ModBlocks.NEGATION_TARGETING_MODULE);
                        entries.add(ModBlocks.ADVANCED_TARGETING_MODULE);
                        entries.add(ModBlocks.ANTENNA);
                        entries.add(ModBlocks.ANTENNA_SMALL);
                        entries.add(ModBlocks.ANTENNA_BIG);
                    }).build());


    public static void registerItemGroups() {
        SreverSuperMod.LOGGER.info("Registering Item Groups");
    }
}