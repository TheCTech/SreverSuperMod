package net.ramslayer.sreversupermod.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.ramslayer.sreversupermod.SreverSuperMod;

public class ModEffects {
    // The Bomb, Devour: each level lets her eat mobs with half a heart more health
    public static final RegistryEntry<StatusEffect> APPETITE = register("appetite", new ModStatusEffect(StatusEffectCategory.BENEFICIAL, 0xC0392B));

    private static RegistryEntry<StatusEffect> register(String name, StatusEffect effect) {
        return Registry.registerReference(Registries.STATUS_EFFECT, SreverSuperMod.id(name), effect);
    }

    public static void registerModEffects() {
        SreverSuperMod.LOGGER.info("Registering effects for " + SreverSuperMod.MOD_ID);
    }

    // StatusEffect's constructor is protected
    private static class ModStatusEffect extends StatusEffect {
        ModStatusEffect(StatusEffectCategory category, int color) {
            super(category, color);
        }
    }
}
