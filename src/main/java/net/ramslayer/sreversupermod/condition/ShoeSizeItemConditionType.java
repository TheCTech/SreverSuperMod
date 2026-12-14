package net.ramslayer.sreversupermod.condition;

import io.github.apace100.apoli.condition.ConditionConfiguration;
import io.github.apace100.apoli.condition.context.ItemConditionContext;
import io.github.apace100.apoli.condition.type.ItemConditionType;
import io.github.apace100.apoli.data.TypedDataObjectFactory;
import io.github.apace100.calio.data.SerializableData;
import io.github.apace100.calio.data.SerializableDataTypes;
import net.ramslayer.sreversupermod.power.fifaplayer.BigFeet;
import org.jetbrains.annotations.NotNull;

// Item condition "sreversupermod:shoe_size": true if the item has a shoe size of at least "min"
public class ShoeSizeItemConditionType extends ItemConditionType {

    public static final TypedDataObjectFactory<ShoeSizeItemConditionType> DATA_FACTORY = TypedDataObjectFactory.simple(
            new SerializableData()
                    .add("min", SerializableDataTypes.INT, BigFeet.FITTING_SIZE),
            data -> new ShoeSizeItemConditionType(data.getInt("min")),
            (conditionType, serializableData) -> serializableData.instance()
                    .set("min", conditionType.min)
    );

    private final int min;

    public ShoeSizeItemConditionType(int min) {
        this.min = min;
    }

    @Override
    public boolean test(ItemConditionContext context) {
        return BigFeet.getSize(context.stack()) >= min;
    }

    @Override
    public @NotNull ConditionConfiguration<?> getConfig() {
        return ModConditionTypes.SHOE_SIZE;
    }
}
