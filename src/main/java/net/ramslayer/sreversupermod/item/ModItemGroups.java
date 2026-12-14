package net.ramslayer.sreversupermod.item;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.item.infusion.Infusions;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ModItemGroups {
    public static final ItemGroup SREVER_SUPER_MOD_GROUP = Registry.register(Registries.ITEM_GROUP,
            Identifier.of(SreverSuperMod.MOD_ID, "srever_super_mod"),
            FabricItemGroup.builder().icon(() -> new ItemStack(ModItems.BASKETBALL))
                    .displayName(Text.translatable("itemgroup.sreversupermod.srever_super_mod"))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.BASKETBALL);
                        entries.add(ModItems.POTATO_HOE);
                        entries.add(ModItems.GOLDEN_POTATO);
                        entries.add(ModItems.IRON_BREAD);
                        entries.add(ModItems.ONE_HIT_WONDER);
                        entries.add(ModItems.METAL_SCRAP);
                        entries.add(ModItems.RICH_METAL_SCRAP);
                        entries.add(ModItems.GOVERNMENT_GRADE_METAL_SCRAP);
                        entries.add(ModItems.WIRE);
                        entries.add(ModItems.CIRCUIT_BOARD);
                        entries.add(ModItems.REINFORCEMENT_KIT);
                        entries.add(ModItems.POWER_CORE);
                        entries.add(ModItems.GLOW_POWDER);
                        entries.add(ModItems.BLANK_MODULE);
                        entries.add(ModItems.ALUMINIUM_FOIL);
                        entries.add(ModItems.POTION_BLEND);
                        entries.add(ModItems.VACCINE);
                        entries.add(ModItems.REDSTONE_REMOTE);
                        entries.add(ModItems.SOUL_ORB);
                        entries.add(ModItems.HOLOGRAM);
                        entries.add(ModItems.PHOTO_ALBUM);
                        entries.add(ModItems.WITCH_HUT_VOUCHER);
                        entries.add(ModItems.ANCIENT_CITY_VOUCHER);
                        entries.add(ModItems.SPOTTED_PAINT);
                        entries.add(ModBlocks.TOWER_BASE);
                        entries.add(ModBlocks.TOWER_SEGMENT);
                        entries.add(ModBlocks.GLOWING_MODULE);
                        entries.add(ModBlocks.ADVANCED_GLOWING_MODULE);
                        entries.add(ModBlocks.SOPHISTICATED_GLOWING_MODULE);
                        entries.add(ModBlocks.SIMPLE_HARMING_MODULE);
                        entries.add(ModBlocks.ADVANCED_HARMING_MODULE);
                        entries.add(ModBlocks.SOPHISTICATED_HARMING_MODULE);
                        entries.add(ModBlocks.SIMPLE_LIGHTNING_MODULE);
                        entries.add(ModBlocks.ADVANCED_LIGHTNING_MODULE);
                        entries.add(ModBlocks.SOPHISTICATED_LIGHTNING_MODULE);
                        entries.add(ModBlocks.SIMPLE_GROUNDING_MODULE);
                        entries.add(ModBlocks.ADVANCED_GROUNDING_MODULE);
                        entries.add(ModBlocks.SOPHISTICATED_GROUNDING_MODULE);
                        entries.add(ModBlocks.HEALING_MODULE);
                        entries.add(ModBlocks.ADVANCED_HEALING_MODULE);
                        entries.add(ModBlocks.SOPHISTICATED_HEALING_MODULE);
                        entries.add(ModBlocks.REPAIR_MODULE);
                        entries.add(ModBlocks.ADVANCED_REPAIR_MODULE);
                        entries.add(ModBlocks.SOPHISTICATED_REPAIR_MODULE);
                        entries.add(ModBlocks.PIG_CONTROL_MODULE);
                        entries.add(ModBlocks.SIMPLE_PROJECTOR_MODULE);
                        entries.add(ModBlocks.ADVANCED_PROJECTOR_MODULE);
                        entries.add(ModBlocks.SOPHISTICATED_PROJECTOR_MODULE);
                        entries.add(ModBlocks.CARTRIDGE_MODULE);
                        entries.add(ModItems.DATA_CARD);
                        entries.add(ModBlocks.KILL_CREDIT_MODULE);
                        entries.add(ModBlocks.ENTITY_TARGETING_MODULE);
                        entries.add(ModBlocks.TAG_TARGETING_MODULE);
                        entries.add(ModBlocks.NAME_TARGETING_MODULE);
                        entries.add(ModBlocks.NEGATION_TARGETING_MODULE);
                        entries.add(ModBlocks.ADVANCED_TARGETING_MODULE);
                        entries.add(ModBlocks.ANTENNA);
                        entries.add(ModBlocks.ANTENNA_SMALL);
                        entries.add(ModBlocks.ANTENNA_BIG);
                        entries.add(ModBlocks.ANTENNA_TOP);
                        entries.add(ModBlocks.FEEDBACK_COMPARATOR);
                        entries.add(ModBlocks.BLOCK_PLACER);
                        entries.add(ModBlocks.ITEM_USER);
                        entries.add(ModBlocks.REDSTONE_TIMER);
                        entries.add(ModBlocks.PULSE_EXTENDER);
                        entries.add(ModBlocks.PULSE_COUNTER);
                        entries.add(ModBlocks.CHUNK_LOADER);
                        entries.add(ModBlocks.WIRELESS_TRANSMITTER);
                        entries.add(ModBlocks.WIRELESS_RECEIVER);
                        Infusions.allItems().forEach(entries::add);
                    }).build());


    public static void registerItemGroups() {
        SreverSuperMod.LOGGER.info("Registering Item Groups");
    }
}