package net.ramslayer.sreversupermod.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.antenas.BigAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.BasicAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.SmallAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.modules.PigControlModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.TargetingModuleBlock;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;
import net.ramslayer.sreversupermod.block.tower.modules.SimpleHarmingModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.TestModuleBlock;
import net.ramslayer.sreversupermod.block.tower.TowerSegmentBlock;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;

public class ModBlocks {

    public static final Block TOWER_BASE = registerBlock("tower_base", new TowerBaseBlock(towerSettings()));
    public static final Block TOWER_SEGMENT = registerBlock("tower_segment", new TowerSegmentBlock(towerSettings().nonOpaque()));
    public static final Block TEST_MODULE = registerBlock("test_module", new TestModuleBlock(towerSettings().nonOpaque()));
    public static final Block SIMPLE_HARMING_MODULE = registerBlock("simple_harming_module", new SimpleHarmingModuleBlock(towerSettings().nonOpaque()));
    public static final Block PIG_CONTROL_MODULE = registerBlock("pig_control_module", new PigControlModuleBlock(towerSettings().nonOpaque()));
    public static final Block NAME_TARGETING_MODULE = registerBlock("name_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.NAME_TARGETING));
    public static final Block TAG_TARGETING_MODULE = registerBlock("tag_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.TAG_TARGETING));
    public static final Block ENTITY_TARGETING_MODULE = registerBlock("entity_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.ENTITY_TARGETING));
    public static final Block NEGATION_TARGETING_MODULE = registerBlock("negation_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.NEGATION));
    public static final Block ADVANCED_TARGETING_MODULE = registerBlock("advanced_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.ALL_TARGETING));
    public static final Block ANTENNA =registerBlock("antenna", new BasicAntennaBlock(towerSettings().nonOpaque()));
    public static final Block ANTENNA_SMALL = registerBlock("antenna_small", new SmallAntennaBlock(towerSettings().nonOpaque()));
    public static final Block ANTENNA_BIG = registerBlock("antenna_big", new BigAntennaBlock(towerSettings().nonOpaque()));


    private static AbstractBlock.Settings towerSettings() {
        return AbstractBlock.Settings.create().strength(50f, 3600000f).pistonBehavior(PistonBehavior.BLOCK)
                .sounds(BlockSoundGroup.METAL).requiresTool();
    }

    private static Block registerBlock(String name, Block block) {
        registerBlockItem(name, block);
        return Registry.register(Registries.BLOCK, Identifier.of(SreverSuperMod.MOD_ID, name), block);
    }

    private static void registerBlockItem(String name, Block block) {
        Registry.register(Registries.ITEM, Identifier.of(SreverSuperMod.MOD_ID, name),
            new BlockItem(block, new Item.Settings()));
    }

    public static void registerModBlocks() {
        SreverSuperMod.LOGGER.info("Registering blocks");
        TowerBlock.register();

//        ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(entries -> {
//            entries.add(ModBlocks.TOWER_SEGMENT);
//        });
    }
}
