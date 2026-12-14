package net.ramslayer.sreversupermod.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.redstone.BlockPlacerBlock;
import net.ramslayer.sreversupermod.block.redstone.ItemUserBlock;
import net.ramslayer.sreversupermod.block.redstone.ChunkLoaderBlock;
import net.ramslayer.sreversupermod.block.redstone.PulseCounterBlock;
import net.ramslayer.sreversupermod.block.redstone.PulseExtenderBlock;
import net.ramslayer.sreversupermod.block.redstone.RedstoneTimerBlock;
import net.ramslayer.sreversupermod.block.redstone.FeedbackComparatorBlock;
import net.ramslayer.sreversupermod.block.redstone.WirelessBlock;
import net.ramslayer.sreversupermod.block.redstone.WirelessReceiverBlock;
import net.ramslayer.sreversupermod.block.redstone.WirelessTransmitterBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.BigAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.BasicAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.SmallAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.TopAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.modules.KillCreditModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.CartridgeModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.ProjectorModuleBlock;
import net.ramslayer.sreversupermod.block.tower.power.ProjectorPower;
import net.ramslayer.sreversupermod.block.tower.modules.PigControlModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.TargetingModuleBlock;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;
import net.ramslayer.sreversupermod.block.tower.modules.HarmingModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.GroundingModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.LightningModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.HealingModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.RepairModuleBlock;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.modules.GlowingModuleBlock;
import net.ramslayer.sreversupermod.block.tower.TowerSegmentBlock;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlock;
import net.ramslayer.sreversupermod.block.tower.TowerChunkLoader;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;

import java.util.Set;

public class ModBlocks {

    public static final Block TOWER_BASE = registerBlock("tower_base", new TowerBaseBlock(towerSettings().nonOpaque()));
    public static final Block TOWER_SEGMENT = registerBlock("tower_segment", new TowerSegmentBlock(towerSettings().nonOpaque()));
    public static final Block GLOWING_MODULE = registerBlock("glowing_module", new GlowingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.GLOWING, Set.of(SreverSuperMod.id("advanced_glowing_module"), SreverSuperMod.id("sophisticated_glowing_module"))));
    public static final Block ADVANCED_GLOWING_MODULE = registerBlock("advanced_glowing_module", new GlowingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.ADVANCED_GLOWING, Set.of(SreverSuperMod.id("glowing_module"), SreverSuperMod.id("sophisticated_glowing_module"))));
    public static final Block SOPHISTICATED_GLOWING_MODULE = registerBlock("sophisticated_glowing_module", new GlowingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SOPHISTICATED_GLOWING, Set.of(SreverSuperMod.id("glowing_module"), SreverSuperMod.id("advanced_glowing_module"))));
    public static final Block SIMPLE_HARMING_MODULE = registerBlock("simple_harming_module", new HarmingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SIMPLE_HARMING, Set.of(SreverSuperMod.id("advanced_harming_module"), SreverSuperMod.id("sophisticated_harming_module"))));
    public static final Block ADVANCED_HARMING_MODULE = registerBlock("advanced_harming_module", new HarmingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.ADVANCED_HARMING, Set.of(SreverSuperMod.id("simple_harming_module"), SreverSuperMod.id("sophisticated_harming_module"))));
    public static final Block SOPHISTICATED_HARMING_MODULE = registerBlock("sophisticated_harming_module", new HarmingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SOPHISTICATED_HARMING, Set.of(SreverSuperMod.id("simple_harming_module"), SreverSuperMod.id("advanced_harming_module"))));
    public static final Block SIMPLE_LIGHTNING_MODULE = registerBlock("simple_lightning_module", new LightningModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SIMPLE_LIGHTNING, Set.of(SreverSuperMod.id("advanced_lightning_module"), SreverSuperMod.id("sophisticated_lightning_module")),
            LightningModuleBlock.SIMPLE_SHAPE));
    public static final Block ADVANCED_LIGHTNING_MODULE = registerBlock("advanced_lightning_module", new LightningModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.ADVANCED_LIGHTNING, Set.of(SreverSuperMod.id("simple_lightning_module"), SreverSuperMod.id("sophisticated_lightning_module")),
            LightningModuleBlock.ADVANCED_SHAPE));
    public static final Block SOPHISTICATED_LIGHTNING_MODULE = registerBlock("sophisticated_lightning_module", new LightningModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SOPHISTICATED_LIGHTNING, Set.of(SreverSuperMod.id("simple_lightning_module"), SreverSuperMod.id("advanced_lightning_module")),
            LightningModuleBlock.SOPHISTICATED_SHAPE));
    public static final Block SIMPLE_GROUNDING_MODULE = registerBlock("simple_grounding_module", new GroundingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SIMPLE_GROUNDING, Set.of(SreverSuperMod.id("advanced_grounding_module"), SreverSuperMod.id("sophisticated_grounding_module"))));
    public static final Block ADVANCED_GROUNDING_MODULE = registerBlock("advanced_grounding_module", new GroundingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.ADVANCED_GROUNDING, Set.of(SreverSuperMod.id("simple_grounding_module"), SreverSuperMod.id("sophisticated_grounding_module"))));
    public static final Block SOPHISTICATED_GROUNDING_MODULE = registerBlock("sophisticated_grounding_module", new GroundingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SOPHISTICATED_GROUNDING, Set.of(SreverSuperMod.id("simple_grounding_module"), SreverSuperMod.id("advanced_grounding_module"))));
    public static final Block HEALING_MODULE = registerBlock("healing_module", new HealingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.HEALING, Set.of(SreverSuperMod.id("advanced_healing_module"), SreverSuperMod.id("sophisticated_healing_module"))));
    public static final Block ADVANCED_HEALING_MODULE = registerBlock("advanced_healing_module", new HealingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.ADVANCED_HEALING, Set.of(SreverSuperMod.id("healing_module"), SreverSuperMod.id("sophisticated_healing_module"))));
    public static final Block SOPHISTICATED_HEALING_MODULE = registerBlock("sophisticated_healing_module", new HealingModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SOPHISTICATED_HEALING, Set.of(SreverSuperMod.id("healing_module"), SreverSuperMod.id("advanced_healing_module"))));
    public static final Block REPAIR_MODULE = registerBlock("repair_module", new RepairModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.REPAIR, Set.of(SreverSuperMod.id("advanced_repair_module"), SreverSuperMod.id("sophisticated_repair_module"))));
    public static final Block ADVANCED_REPAIR_MODULE = registerBlock("advanced_repair_module", new RepairModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.ADVANCED_REPAIR, Set.of(SreverSuperMod.id("repair_module"), SreverSuperMod.id("sophisticated_repair_module"))));
    public static final Block SOPHISTICATED_REPAIR_MODULE = registerBlock("sophisticated_repair_module", new RepairModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SOPHISTICATED_REPAIR, Set.of(SreverSuperMod.id("repair_module"), SreverSuperMod.id("advanced_repair_module"))));
    public static final Block PIG_CONTROL_MODULE = registerBlock("pig_control_module", new PigControlModuleBlock(towerSettings().nonOpaque()));
    public static final Block SIMPLE_PROJECTOR_MODULE = registerBlock("simple_projector_module", new ProjectorModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SIMPLE_PROJECTOR, Set.of(SreverSuperMod.id("advanced_projector_module"), SreverSuperMod.id("sophisticated_projector_module")), ProjectorPower.Tier.SIMPLE));
    public static final Block ADVANCED_PROJECTOR_MODULE = registerBlock("advanced_projector_module", new ProjectorModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.ADVANCED_PROJECTOR, Set.of(SreverSuperMod.id("simple_projector_module"), SreverSuperMod.id("sophisticated_projector_module")), ProjectorPower.Tier.ADVANCED));
    public static final Block SOPHISTICATED_PROJECTOR_MODULE = registerBlock("sophisticated_projector_module", new ProjectorModuleBlock(towerSettings().nonOpaque(),
            TowerPowers.SOPHISTICATED_PROJECTOR, Set.of(SreverSuperMod.id("simple_projector_module"), SreverSuperMod.id("advanced_projector_module")), ProjectorPower.Tier.SOPHISTICATED));
    public static final Block CARTRIDGE_MODULE = registerBlock("cartridge_module", new CartridgeModuleBlock(towerSettings().nonOpaque()));
    public static final Block KILL_CREDIT_MODULE = registerBlock("kill_credit_module", new KillCreditModuleBlock(towerSettings().nonOpaque()));
    public static final Block NAME_TARGETING_MODULE = registerBlock("name_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.NAME_TARGETING));
    public static final Block TAG_TARGETING_MODULE = registerBlock("tag_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.TAG_TARGETING));
    public static final Block ENTITY_TARGETING_MODULE = registerBlock("entity_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.ENTITY_TARGETING));
    public static final Block NEGATION_TARGETING_MODULE = registerBlock("negation_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.NEGATION));
    public static final Block ADVANCED_TARGETING_MODULE = registerBlock("advanced_targeting_module", new TargetingModuleBlock(towerSettings().nonOpaque(), TowerSettings.ALL_TARGETING));
    public static final Block ANTENNA =registerBlock("antenna", new BasicAntennaBlock(towerSettings().nonOpaque()));
    public static final Block ANTENNA_SMALL = registerBlock("antenna_small", new SmallAntennaBlock(towerSettings().nonOpaque()));
    public static final Block ANTENNA_BIG = registerBlock("antenna_big", new BigAntennaBlock(towerSettings().nonOpaque()));
    public static final Block ANTENNA_TOP = registerBlock("antenna_top", new TopAntennaBlock(towerSettings().nonOpaque()));

    public static final Block FEEDBACK_COMPARATOR = registerBlock("feedback_comparator",
            new FeedbackComparatorBlock(AbstractBlock.Settings.copy(Blocks.COMPARATOR)));
    public static final Block BLOCK_PLACER = registerBlock("block_placer",
            new BlockPlacerBlock(AbstractBlock.Settings.copy(Blocks.DISPENSER).mapColor(MapColor.STONE_GRAY)));
    public static final Block ITEM_USER = registerBlock("item_user",
            new ItemUserBlock(AbstractBlock.Settings.copy(Blocks.DISPENSER).mapColor(MapColor.STONE_GRAY)));
    public static final Block REDSTONE_TIMER = registerBlock("redstone_timer",
            new RedstoneTimerBlock(AbstractBlock.Settings.copy(Blocks.REPEATER)));
    public static final Block PULSE_EXTENDER = registerBlock("pulse_extender",
            new PulseExtenderBlock(AbstractBlock.Settings.copy(Blocks.REPEATER)));
    public static final Block PULSE_COUNTER = registerBlock("pulse_counter",
            new PulseCounterBlock(AbstractBlock.Settings.copy(Blocks.COMPARATOR)));
    public static final Block CHUNK_LOADER = registerBlock("chunk_loader",
            new ChunkLoaderBlock(AbstractBlock.Settings.copy(Blocks.LODESTONE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
    public static final Block WIRELESS_TRANSMITTER = registerBlock("wireless_transmitter",
            new WirelessTransmitterBlock(AbstractBlock.Settings.copy(Blocks.OBSERVER).mapColor(MapColor.STONE_GRAY)
                    .luminance(state -> state.get(WirelessBlock.POWERED) ? 7 : 0)));
    public static final Block WIRELESS_RECEIVER = registerBlock("wireless_receiver",
            new WirelessReceiverBlock(AbstractBlock.Settings.copy(Blocks.OBSERVER).mapColor(MapColor.STONE_GRAY)
                    .luminance(state -> state.get(WirelessBlock.POWERED) ? 7 : 0)));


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
        TowerChunkLoader.register();

//        ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(entries -> {
//            entries.add(ModBlocks.TOWER_SEGMENT);
//        });
    }
}
