package net.ramslayer.sreversupermod.condition;

import io.github.apace100.apoli.condition.ConditionConfiguration;
import io.github.apace100.apoli.condition.context.ItemConditionContext;
import io.github.apace100.apoli.condition.type.ItemConditionType;
import io.github.apace100.apoli.data.TypedDataObjectFactory;
import io.github.apace100.calio.data.SerializableData;
import io.github.apace100.calio.data.SerializableDataTypes;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.trim.ArmorTrim;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.List;

// Item condition "sreversupermod:armor_material": true if the item is armor made of one of the "materials"
// (armor material ids like minecraft:iron, minecraft:chainmail) or has a trim made of one of the "trims"
// (trim material ids like minecraft:iron). Both lists are optional.
public class ArmorMaterialItemConditionType extends ItemConditionType {

    public static final TypedDataObjectFactory<ArmorMaterialItemConditionType> DATA_FACTORY = TypedDataObjectFactory.simple(
            new SerializableData()
                    .add("materials", SerializableDataTypes.IDENTIFIERS, List.of())
                    .add("trims", SerializableDataTypes.IDENTIFIERS, List.of()),
            data -> new ArmorMaterialItemConditionType(data.get("materials"), data.get("trims")),
            (conditionType, serializableData) -> serializableData.instance()
                    .set("materials", conditionType.materials)
                    .set("trims", conditionType.trims)
    );

    private final List<Identifier> materials;
    private final List<Identifier> trims;

    public ArmorMaterialItemConditionType(List<Identifier> materials, List<Identifier> trims) {
        this.materials = materials;
        this.trims = trims;
    }

    @Override
    public boolean test(ItemConditionContext context) {
        return matches(context.stack(), materials, trims);
    }

    public static boolean matches(ItemStack stack, List<Identifier> materials, List<Identifier> trims) {
        if (stack.getItem() instanceof ArmorItem armor && materials.stream().anyMatch(armor.getMaterial()::matchesId)) {
            return true;
        }
        ArmorTrim trim = stack.get(DataComponentTypes.TRIM);
        return trim != null && trims.stream().anyMatch(trim.getMaterial()::matchesId);
    }

    @Override
    public @NotNull ConditionConfiguration<?> getConfig() {
        return ModConditionTypes.ARMOR_MATERIAL;
    }
}
