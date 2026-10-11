package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Sensory overload: loud noises nearby briefly slow and blind the player
public class LoudNoises {
    public static final Identifier POWER = SreverSuperMod.id("shared/sensory_overload");
    private static final double RANGE = 16;
    private static final long COOLDOWN_TICKS = 100;

    private static final Set<RegistryEntry<GameEvent>> LOUD_EVENTS = Set.of(GameEvent.EXPLODE, GameEvent.LIGHTNING_STRIKE,
            GameEvent.NOTE_BLOCK_PLAY, GameEvent.INSTRUMENT_PLAY, GameEvent.SHRIEK);

    private static final Map<UUID, Long> LAST_TRIGGER = new HashMap<>();

    public static void onGameEvent(ServerWorld world, RegistryEntry<GameEvent> event, Vec3d pos) {
        if (LOUD_EVENTS.contains(event)) {
            onLoudNoise(world, pos);
        }
    }

    public static void onLoudNoise(ServerWorld world, Vec3d pos) {
        for (ServerPlayerEntity player : world.getPlayers(player -> player.squaredDistanceTo(pos) <= RANGE * RANGE)) {
            long now = world.getTime();
            Long last = LAST_TRIGGER.get(player.getUuid());
            if ((last != null && now - last < COOLDOWN_TICKS) || !hasPower(player)) {
                continue;
            }
            LAST_TRIGGER.put(player.getUuid(), now);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 40, 0));
        }
    }

    private static boolean hasPower(ServerPlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}