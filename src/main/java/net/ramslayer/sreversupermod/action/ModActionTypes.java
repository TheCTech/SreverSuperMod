package net.ramslayer.sreversupermod.action;

import io.github.apace100.apoli.action.ActionConfiguration;
import io.github.apace100.apoli.action.type.EntityActionTypes;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Custom Apoli action types usable from power JSONs
public class ModActionTypes {
    public static final ActionConfiguration<ToxicExplosionEntityActionType> TOXIC_EXPLOSION = EntityActionTypes.register(
            ActionConfiguration.simple(SreverSuperMod.id("toxic_explosion"), ToxicExplosionEntityActionType::new));

    public static void register() {
        SreverSuperMod.LOGGER.info("Registering action types");
    }
}
