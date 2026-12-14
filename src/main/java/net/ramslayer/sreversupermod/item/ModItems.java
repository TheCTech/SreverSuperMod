package net.ramslayer.sreversupermod.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.PickaxeItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.item.hologram.HologramItem;
import net.ramslayer.sreversupermod.item.ironbread.IronBreadItem;
import net.ramslayer.sreversupermod.item.memento.AncientCityVoucherItem;
import net.ramslayer.sreversupermod.item.memento.PhotoAlbumItem;
import net.ramslayer.sreversupermod.item.memento.SpottedPaintItem;
import net.ramslayer.sreversupermod.item.memento.WitchHutVoucherItem;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHoeItem;
import net.ramslayer.sreversupermod.item.remote.RedstoneRemoteItem;
import net.ramslayer.sreversupermod.item.scrap.ScrapItem;
import net.ramslayer.sreversupermod.item.soulorb.SoulOrbItem;
import net.ramslayer.sreversupermod.item.datacard.DataCardItem;
import net.ramslayer.sreversupermod.item.tinfoil.AluminiumFoilItem;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHatItem;
import net.ramslayer.sreversupermod.item.vaccine.VaccineItem;

public class ModItems {
    public static final Item TEST_ITEM = registerItem("test_item", new Item(new Item.Settings()));
    public static final Item BASKETBALL = registerItem("basketball", new Item(new Item.Settings().maxCount(1)));

    public static final Item POTATO_HOE = registerItem("potato_hoe",
            new PotatoHoeItem(ModToolMaterials.POTATO, new Item.Settings()
                    .attributeModifiers(PotatoHoeItem.NO_CLASS_MODIFIERS)));

    public static final Item GOLDEN_POTATO = registerItem("golden_potato", new Item(new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(6).saturationModifier(1.2f).build())));

    public static final Item IRON_BREAD = registerItem("iron_bread", new IronBreadItem(new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(6).saturationModifier(0.8f).build())));

    public static final Item ONE_HIT_WONDER = registerItem("one_hit_wonder",
            new OneHitWonderItem(ModToolMaterials.ONE_HIT_WONDER, new Item.Settings()
                    .attributeModifiers(PickaxeItem.createAttributeModifiers(ModToolMaterials.ONE_HIT_WONDER, 1.0F, -2.8F))));

    public static final Item METAL_SCRAP = registerItem("metal_scrap", new ScrapItem("metal_scrap", new Item.Settings()));
    public static final Item RICH_METAL_SCRAP = registerItem("rich_metal_scrap", new ScrapItem("rich_metal_scrap", new Item.Settings()));
    public static final Item GOVERNMENT_GRADE_METAL_SCRAP = registerItem("government_grade_metal_scrap", new ScrapItem("government_grade_metal_scrap", new Item.Settings()));

    public static final Item BATTERY = registerItem("battery", new Item(new Item.Settings()));
    public static final Item WIRE = registerItem("wire", new Item(new Item.Settings()));
    public static final Item CIRCUIT_BOARD = registerItem("circuit_board", new Item(new Item.Settings()));
    public static final Item REINFORCEMENT_KIT = registerItem("reinforcement_kit", new Item(new Item.Settings().rarity(Rarity.EPIC)
            .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)));
    public static final Item POWER_CORE = registerItem("power_core", new Item(new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item GLOW_POWDER = registerItem("glow_powder", new Item(new Item.Settings()));
    public static final Item BLANK_MODULE = registerItem("blank_module", new Item(new Item.Settings()));

    public static final Item ALUMINIUM_FOIL = registerItem("aluminium_foil", new AluminiumFoilItem(new Item.Settings().maxCount(16)));
    public static final Item TIN_FOIL_HAT = registerItem("tin_foil_hat", new TinFoilHatItem(new Item.Settings().maxDamage(32)));

    public static final Item POTION_BLEND = registerItem("potion_blend", new Item(new Item.Settings().maxCount(1)));
    public static final Item VACCINE = registerItem("vaccine", new VaccineItem(new Item.Settings().maxCount(1)));

    public static final Item REDSTONE_REMOTE = registerItem("redstone_remote", new RedstoneRemoteItem(new Item.Settings().maxCount(1)));
    public static final Item DATA_CARD = registerItem("data_card", new DataCardItem(new Item.Settings().maxCount(1)));
    public static final Item SOUL_ORB = registerItem("soul_orb", new SoulOrbItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON)));
    public static final Item HOLOGRAM = registerItem("hologram", new HologramItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON)));

    public static final Item PHOTO_ALBUM = registerItem("photo_album", new PhotoAlbumItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON)));
    public static final Item WITCH_HUT_VOUCHER = registerItem("witch_hut_voucher", new WitchHutVoucherItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON)));
    public static final Item ANCIENT_CITY_VOUCHER = registerItem("ancient_city_voucher", new AncientCityVoucherItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON)));
    public static final Item SPOTTED_PAINT = registerItem("spotted_paint", new SpottedPaintItem(new Item.Settings().maxCount(16)));

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(SreverSuperMod.MOD_ID, name), item);
    }

    public static void registerModItems() {
        SreverSuperMod.LOGGER.info("Registering items");
        SreverSuperMod.LOGGER.debug("Registered {}", ReinforcementSmithingRecipe.SERIALIZER);

//        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
//            entries.add(TEST_ITEM);
//        });
    }
}
