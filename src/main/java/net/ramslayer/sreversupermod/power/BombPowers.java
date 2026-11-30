package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

// The Bomb, Big Stomach: 2 rows of food
public class BombPowers {
    public static final Identifier BIG_STOMACH = SreverSuperMod.id("bomb/big_stomach");
    public static final int VANILLA_MAX_FOOD = 20;
    public static final int BIG_STOMACH_MAX_FOOD = 40;

    public static boolean hasBigStomach(Entity entity) {
        return hasPower(entity, BIG_STOMACH);
    }

    private static boolean hasPower(Entity entity, Identifier id) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(id).map(component::hasPower).orElse(false);
    }

    // Implemented on HungerManager by BombHungerMixin, the owner is set by BombPlayerMixin
    public interface MaxFoodHolder {
        int sreversupermod$getMaxFood();

        void sreversupermod$setOwner(PlayerEntity owner);
    }
}
