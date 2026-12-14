package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Conspiracy Theorist advancements granted from code (data/sreversupermod/advancement/origins/conspiracy_theorist/)
public class ConspiracyTheoristAdvancements {
    // The vaccine's side effect (shared/vaccinated grants it 30 seconds after the jab)
    public static final Identifier SENSORY_OVERLOAD = SreverSuperMod.id("shared/sensory_overload");
    private static final int INTERVAL = 20;
    // Players who had it at the last check, so only someone newly getting it counts
    private static final Set<UUID> AFFECTED = new HashSet<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % INTERVAL != 0) {
                return;
            }
            List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
            boolean someoneNew = false;
            Set<UUID> now = new HashSet<>();
            for (ServerPlayerEntity player : players) {
                if (hasPower(player, SENSORY_OVERLOAD)) {
                    now.add(player.getUuid());
                    if (!AFFECTED.contains(player.getUuid())) {
                        someoneNew = true;
                    }
                }
            }
            AFFECTED.clear();
            AFFECTED.addAll(now);
            // Knew it!: every Theorist online when someone gets it
            if (someoneNew) {
                for (ServerPlayerEntity player : players) {
                    if (hasPower(player, Paranoia.POWER)) {
                        OriginAdvancements.grant(player, "conspiracy_theorist/knew_it");
                    }
                }
            }
        });
    }

    private static boolean hasPower(Entity entity, Identifier power) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(power).map(component::hasPower).orElse(false);
    }
}
