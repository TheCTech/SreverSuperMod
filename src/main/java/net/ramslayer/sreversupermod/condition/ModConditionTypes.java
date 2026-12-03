package net.ramslayer.sreversupermod.condition;

import io.github.apace100.apoli.condition.ConditionConfiguration;
import io.github.apace100.apoli.condition.type.ItemConditionTypes;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Custom Apoli condition types usable from power JSONs
public class ModConditionTypes {
    public static final ConditionConfiguration<ArmorMaterialItemConditionType> ARMOR_MATERIAL = ItemConditionTypes.register(
            ConditionConfiguration.of(SreverSuperMod.id("armor_material"), ArmorMaterialItemConditionType.DATA_FACTORY));
    public static final ConditionConfiguration<ShoeSizeItemConditionType> SHOE_SIZE = ItemConditionTypes.register(
            ConditionConfiguration.of(SreverSuperMod.id("shoe_size"), ShoeSizeItemConditionType.DATA_FACTORY));

    public static void register() {
        SreverSuperMod.LOGGER.info("Registering condition types");
    }
}
