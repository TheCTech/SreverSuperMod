package net.ramslayer.sreversupermod.item;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

public class ModItems {
    public static final Item TEST_ITEM = registerItem("test_item", new Item(new Item.Settings()));
    public static final Item BASKETBALL = registerItem("basketball", new Item(new Item.Settings()));

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(SreverSuperMod.MOD_ID, name), item);
    }

    public static void registerModItems() {
        SreverSuperMod.LOGGER.info("Registering items");

//        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
//            entries.add(TEST_ITEM);
//        });
    }
}
