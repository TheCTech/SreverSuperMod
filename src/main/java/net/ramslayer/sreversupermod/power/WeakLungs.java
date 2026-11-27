package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;


public class WeakLungs {
    public static final Identifier POWER = SreverSuperMod.id("conspiracy_theorist/weak_lungs");
    public static final int MAX_AIR = 225;
    public static final int LAST_BUBBLE = MAX_AIR / 10;
    public static final int DRAIN_INTERVAL = 2;
    public static final int SLOW_DRAIN_INTERVAL = Math.max(1, (MAX_AIR - LAST_BUBBLE) * DRAIN_INTERVAL / (2 * LAST_BUBBLE));
    public static final int REGEN_PER_TICK = 1;

    public static boolean hasPower(Entity entity) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    public static int nextAirOnLand(Entity entity, int air) {
        air = Math.min(air, MAX_AIR);
        int interval = air > LAST_BUBBLE ? DRAIN_INTERVAL : SLOW_DRAIN_INTERVAL;
        if (entity.age % interval == 0) {
            return Math.max(air - 1, 0);
        }
        return air;
    }
}
