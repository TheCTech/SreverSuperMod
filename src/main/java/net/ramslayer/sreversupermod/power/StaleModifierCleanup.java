package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.type.AttributePowerType;
import io.github.apace100.apoli.util.AttributedEntityAttributeModifier;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Removes attribute modifiers with our mod's id that no current power owns.
// Apoli only removes a power's modifiers when the power is lost. When a power file is renamed or deleted,
// players who had it keep its modifier saved forever (e.g. the old bomb/thick_shell +80 max health),
// so this runs on join, on respawn and after /reload.
public class StaleModifierCleanup {

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> clean(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> clean(newPlayer));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) ->
            server.getPlayerManager().getPlayerList().forEach(StaleModifierCleanup::clean));
    }

    public static void clean(ServerPlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        if (component == null) return;

        // Ids still in use: every attribute power the player has (active or not), plus modifiers managed in code
        Set<Identifier> owned = new HashSet<>(AdvancementCategories.modifierIds());
        for (AttributePowerType power : component.getPowerTypes(AttributePowerType.class, true)) {
            for (AttributedEntityAttributeModifier modifier : power.attributedModifiers()) {
                owned.add(modifier.modifier().id());
            }
        }

        float prevMax = player.getMaxHealth();
        Registries.ATTRIBUTE.streamEntries().forEach(attribute -> {
            EntityAttributeInstance instance = player.getAttributeInstance(attribute);
            if (instance == null) return;
            for (EntityAttributeModifier modifier : List.copyOf(instance.getModifiers())) {
                Identifier id = modifier.id();
                if (id.getNamespace().equals(SreverSuperMod.MOD_ID) && !owned.contains(id)) {
                    instance.removeModifier(id);
                    SreverSuperMod.LOGGER.info("Removed leftover attribute modifier {} from {}", id, player.getName().getString());
                }
            }
        });

        if (player.getMaxHealth() != prevMax && player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
