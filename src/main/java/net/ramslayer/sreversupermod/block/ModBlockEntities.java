package net.ramslayer.sreversupermod.block;

import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.redstone.BlockPlacerBlockEntity;
import net.ramslayer.sreversupermod.block.redstone.ItemUserBlockEntity;
import net.ramslayer.sreversupermod.block.redstone.WirelessBlockEntity;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.antenas.TopAntennaBlockEntity;
import net.ramslayer.sreversupermod.block.tower.modules.CartridgeModuleBlockEntity;

public class ModBlockEntities {

    public static final BlockEntityType<TowerBaseBlockEntity> TOWER_BASE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            SreverSuperMod.id("tower_base"), BlockEntityType.Builder.create(TowerBaseBlockEntity::new, ModBlocks.TOWER_BASE).build(null));
    public static final BlockEntityType<BlockPlacerBlockEntity> BLOCK_PLACER = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            SreverSuperMod.id("block_placer"), BlockEntityType.Builder.create(BlockPlacerBlockEntity::new, ModBlocks.BLOCK_PLACER).build(null));
    public static final BlockEntityType<ItemUserBlockEntity> ITEM_USER = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            SreverSuperMod.id("item_user"), BlockEntityType.Builder.create(ItemUserBlockEntity::new, ModBlocks.ITEM_USER).build(null));
    public static final BlockEntityType<WirelessBlockEntity> WIRELESS = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            SreverSuperMod.id("wireless"), BlockEntityType.Builder.create(WirelessBlockEntity::new,
                    ModBlocks.WIRELESS_TRANSMITTER, ModBlocks.WIRELESS_RECEIVER).build(null));

    public static final BlockEntityType<CartridgeModuleBlockEntity> CARTRIDGE_MODULE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            SreverSuperMod.id("cartridge_module"), BlockEntityType.Builder.create(CartridgeModuleBlockEntity::new, ModBlocks.CARTRIDGE_MODULE).build(null));
    public static final BlockEntityType<TopAntennaBlockEntity> ANTENNA_TOP = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            SreverSuperMod.id("antenna_top"), BlockEntityType.Builder.create(TopAntennaBlockEntity::new, ModBlocks.ANTENNA_TOP).build(null));

    public static void registerModBlockEntities() {
        SreverSuperMod.LOGGER.info("Registering block entities");
    }
}