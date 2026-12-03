package net.ramslayer.sreversupermod.item.infusion;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.effect.ModEffects;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Iron Miner infusions: tiered items that put the custom iron enchants on iron tools in a smithing table
// (one recipe: recipe/infusion.json, see InfusionSmithingRecipe). Crafting is in powers/iron_miner/worthy.json.
// The enchantments themselves are data driven (data/sreversupermod/enchantment/*.json).
public class Infusions {
    public static final Identifier WORTHY_POWER = SreverSuperMod.id("iron_miner/worthy");

    // tools whose infusions always work, every other tool needs the Forged Focus effect
    public static final TagKey<Item> ALWAYS_ACTIVE = TagKey.of(RegistryKeys.ITEM, SreverSuperMod.id("infusion_always_active"));

    public static final RegistryKey<Enchantment> IRON_FORTUNE = key("iron_fortune");
    public static final RegistryKey<Enchantment> AUTOSMELT = key("autosmelt");
    public static final RegistryKey<Enchantment> IRON_RADAR = key("iron_radar");

    public static final RecipeSerializer<InfusionSmithingRecipe> SMITHING_SERIALIZER = Registry.register(
            Registries.RECIPE_SERIALIZER, SreverSuperMod.id("infusion"), InfusionSmithingRecipe.Serializer.INSTANCE);

    // enchantment -> items by tier (index 0 = tier I)
    private static final Map<RegistryKey<Enchantment>, List<InfusionItem>> ITEMS = new LinkedHashMap<>();

    static {
        registerTiers("iron_fortune_infusion", IRON_FORTUNE, 10);
        registerTiers("autosmelt_infusion", AUTOSMELT, 3);
        registerTiers("iron_radar_infusion", IRON_RADAR, 3);
    }

    private static RegistryKey<Enchantment> key(String name) {
        return RegistryKey.of(RegistryKeys.ENCHANTMENT, SreverSuperMod.id(name));
    }

    private static void registerTiers(String name, RegistryKey<Enchantment> enchantment, int maxTier) {
        List<InfusionItem> tiers = new ArrayList<>();
        for (int tier = 1; tier <= maxTier; tier++) {
            InfusionItem item = new InfusionItem(enchantment, tier, new Item.Settings().rarity(Rarity.RARE));
            tiers.add(Registry.register(Registries.ITEM, SreverSuperMod.id(name + "_" + tier), item));
        }
        ITEMS.put(enchantment, tiers);
    }

    public static List<InfusionItem> allItems() {
        return ITEMS.values().stream().flatMap(List::stream).toList();
    }

    public static boolean isInfusionEnchantment(RegistryEntry<Enchantment> entry) {
        return ITEMS.keySet().stream().anyMatch(entry::matchesKey);
    }

    public static ItemStack infusionStack(RegistryEntry<Enchantment> entry, int tier) {
        for (Map.Entry<RegistryKey<Enchantment>, List<InfusionItem>> e : ITEMS.entrySet()) {
            if (entry.matchesKey(e.getKey())) {
                List<InfusionItem> tiers = e.getValue();
                return new ItemStack(tiers.get(Math.min(tier, tiers.size()) - 1));
            }
        }
        return ItemStack.EMPTY;
    }

    public static int level(ItemStack stack, RegistryKey<Enchantment> key) {
        var enchantments = EnchantmentHelper.getEnchantments(stack);
        for (RegistryEntry<Enchantment> entry : enchantments.getEnchantments()) {
            if (entry.matchesKey(key)) {
                return enchantments.getLevel(entry);
            }
        }
        return 0;
    }

    // A tool with any infusion enchant on it, only the worthy can hold it
    public static boolean isInfused(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasEnchantments()) {
            return false;
        }
        return EnchantmentHelper.getEnchantments(stack).getEnchantments().stream().anyMatch(Infusions::isInfusionEnchantment);
    }

    // Enchanted books of the infusion enchants only exist through /give, they are hidden from REI and the creative tab
    public static boolean isInfusionBook(ItemStack stack) {
        ItemEnchantmentsComponent stored = stack.get(DataComponentTypes.STORED_ENCHANTMENTS);
        return stored != null && stored.getEnchantments().stream().anyMatch(Infusions::isInfusionEnchantment);
    }

    public static boolean isActive(ItemStack tool, Entity holder) {
        return tool.isIn(ALWAYS_ACTIVE)
                || (holder instanceof LivingEntity living && living.hasStatusEffect(ModEffects.FORGED_FOCUS));
    }

    // can hold infused tools: the origin, or anyone under Forged Focus
    public static boolean isWorthy(PlayerEntity player) {
        return hasOrigin(player) || player.hasStatusEffect(ModEffects.FORGED_FOCUS);
    }

    public static boolean hasOrigin(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(WORTHY_POWER).map(component::hasPower).orElse(false);
    }

    public static void register() {
        SreverSuperMod.LOGGER.info("Registering infusions");
        InfusionLootFunction.register();
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.getDisplayStacks().removeIf(Infusions::isInfusionBook);
            entries.getSearchTabStacks().removeIf(Infusions::isInfusionBook);
        });
        InfusionExtraction.register();
        NotWorthy.register();
        IronRadar.register();
    }
}
