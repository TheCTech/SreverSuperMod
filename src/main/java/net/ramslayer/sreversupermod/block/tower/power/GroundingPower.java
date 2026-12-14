package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.grounding.Grounding;
import net.ramslayer.sreversupermod.block.tower.power.grounding.GroundingBeamPayload;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerEffects;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;

import java.util.*;

// Shared by all grounding modules: a player that keeps flying (elytra or otherwise) in range gets a guardian-like beam
// charging onto them, if they're still flying when it's charged their elytra goes on cooldown (see Grounding).
// Landing or leaving the range resets the charge. After grounding someone the tower rests for its cooldown.
// The tiers differ in how many players they charge at once, how long the charge takes and the tower's cooldown
public class GroundingPower implements TowerPower {
    // The client keeps a beam this long after the last update, so it stops on its own if the updates do
    public static final int BEAM_UPDATE_INTERVAL = 5;
    // Only what attacked the tower or its owner, until changed in the tower menu
    private static final TowerTargetFilter DEFAULT_TARGETS = new TowerTargetFilter(List.of(TowerTargetFilter.ATTACKER));

    private final Identifier id;
    private final int maxTargets;
    public static final int ELYTRA_COOLDOWN = 2400; // 120s, same for every tier

    private final int chargeTicks;
    private final int cooldown; // ticks the tower rests after grounding someone

    // The power is shared by every tower with the module, so the charges are kept per tower (dropped when it unloads)
    private final Map<TowerBaseBlockEntity, Map<UUID, Charge>> charges = new WeakHashMap<>();
    private final Map<TowerBaseBlockEntity, Long> readyAt = new WeakHashMap<>();

    private static final class Charge {
        int ticks;
        long lastTick;
    }

    public GroundingPower(Identifier id, int maxTargets, int chargeTicks, int cooldown) {
        this.id = id;
        this.maxTargets = maxTargets;
        this.chargeTicks = chargeTicks;
        this.cooldown = cooldown;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public int getChargeTicks() {
        return chargeTicks;
    }

    public int getCooldown() {
        return cooldown;
    }

    @Override
    public boolean apply(ServerWorld world, TowerBaseBlockEntity base) {
        long now = world.getTime();
        Map<UUID, Charge> towerCharges = charges.computeIfAbsent(base, b -> new HashMap<>());
        // A gap means the power was off for a while (deselected, dormant tower...), those charges start over
        towerCharges.values().removeIf(charge -> charge.lastTick < now - 1);
        if (now < readyAt.getOrDefault(base, Long.MIN_VALUE)) {
            return true;
        }

        TowerTargetFilter filter = base.getTargetFilter(id);
        List<PlayerEntity> flying = base.getEntitiesInRange(world, PlayerEntity.class, player -> player.isAlive()
                && Grounding.isFlying(player) && !Grounding.isGrounded(player) && filter.test(player, base));
        // Keep charging the ones furthest along, then the closest
        Vec3d towerPos = base.getPos().toCenterPos();
        flying.sort(Comparator.<PlayerEntity>comparingInt(player -> {
                    Charge charge = towerCharges.get(player.getUuid());
                    return charge == null ? 0 : -charge.ticks;
                })
                .thenComparingDouble(player -> player.squaredDistanceTo(towerPos)));
        List<PlayerEntity> targets = flying.subList(0, Math.min(maxTargets, flying.size()));

        Vec3d start = TowerEffects.beamStart(base);
        Set<UUID> charging = new HashSet<>();
        boolean fired = false;
        for (PlayerEntity player : targets) {
            Charge charge = towerCharges.computeIfAbsent(player.getUuid(), uuid -> new Charge());
            charge.ticks++;
            charge.lastTick = now;
            if (charge.ticks == 1) {
                world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_GUARDIAN_ATTACK, SoundCategory.HOSTILE, 1f, 1f);
            }
            if (charge.ticks < chargeTicks) {
                charging.add(player.getUuid());
                if (charge.ticks == 1 || charge.ticks % BEAM_UPDATE_INTERVAL == 0) {
                    GroundingBeamPayload.send(player, start, charge.ticks, chargeTicks);
                }
                continue;
            }
            GroundingBeamPayload.send(player, start, 0, chargeTicks);
            fired = true;
            if (player instanceof ServerPlayerEntity serverPlayer && !TinFoilHat.deflect(player)) {
                Grounding.ground(world, serverPlayer, ELYTRA_COOLDOWN);
                TowerAdvancements.onGrounded(world, base);
            }
        }
        if (fired) {
            // The tower rests, every other beam stops and starts over once it's ready
            readyAt.put(base, now + cooldown);
            charging.clear();
        }
        // Landed, left the range or got pushed out by a player further along: the beam stops and the charge is lost
        towerCharges.entrySet().removeIf(entry -> {
            if (charging.contains(entry.getKey())) {
                return false;
            }
            PlayerEntity player = world.getPlayerByUuid(entry.getKey());
            if (player != null && entry.getValue().ticks < chargeTicks) {
                GroundingBeamPayload.send(player, start, 0, chargeTicks);
            }
            return true;
        });
        // Charges itself every tick, its cooldown is the rest after a grounding
        return true;
    }

    @Override
    public int getInterval(TowerBaseBlockEntity base) {
        return 1;
    }

    // The tower's rest after a grounding, the charge itself shows as the beam
    @Override
    public float getCooldownLeft(TowerBaseBlockEntity base, long time) {
        Long ready = readyAt.get(base);
        return ready == null || time >= ready ? 0 : (float) (ready - time) / cooldown;
    }

    @Override
    public void addStats(int range, List<Text> lines) {
        lines.add(Text.translatable("container.sreversupermod.tower_power.grounding_charge", TowerPower.formatNumber(chargeTicks / 20.0)));
        lines.add(Text.translatable("container.sreversupermod.tower_power.grounding_elytra", TowerPower.formatNumber(ELYTRA_COOLDOWN / 20.0)));
        lines.add(Text.translatable("container.sreversupermod.tower_power.grounding_cooldown", TowerPower.formatNumber(cooldown / 20.0)));
    }

    @Override
    public boolean usesTargets() {
        return true;
    }

    @Override
    public TowerTargetFilter getDefaultTargets() {
        return DEFAULT_TARGETS;
    }
}
