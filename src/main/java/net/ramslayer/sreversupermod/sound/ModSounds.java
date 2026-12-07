package net.ramslayer.sreversupermod.sound;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

public class ModSounds {
    public static final RegistryEntry.Reference<SoundEvent> RACING_TRANCE = register("racing_trance");
    public static final RegistryEntry.Reference<SoundEvent> POLICE_SIREN = register("police_siren");

    private static RegistryEntry.Reference<SoundEvent> register(String name) {
        Identifier id = SreverSuperMod.id(name);
        return Registry.registerReference(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void registerModSounds() {
        SreverSuperMod.LOGGER.info("Registering sounds for " + SreverSuperMod.MOD_ID);
    }
}
