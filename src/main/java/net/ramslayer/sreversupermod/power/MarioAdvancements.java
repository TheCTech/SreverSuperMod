package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

import java.util.List;

// Mario advancements granted from code (data/sreversupermod/advancement/origins/mario/): basketball shots and
// Delta and Limes. The rest are plain advancement JSON.
public class MarioAdvancements {
    public static final Identifier POWER = SreverSuperMod.id("mario/basketball_speed");
    // Half court on a real basketball court, in blocks
    public static final double HALF_COURT = 14.33;
    // Tag the dogs get when they spawn (mario_dogs_powers.json), and the tag holding Mario's play time when they were first seen
    private static final String DOG_TAG = "mario_wolf";
    private static final String BORN_TAG = "sreversupermod_born:";
    private static final long HOUR = 60 * 60 * 20;
    private static final int INTERVAL = 20;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % INTERVAL != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (hasPower(player)) {
                    // Mario's own play time, so the dogs' clock only runs while he's online
                    checkDogs(player, player.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.PLAY_TIME)));
                }
            }
        });
    }

    // A basketball fell through a tripwire net
    public static void basketScored(ServerPlayerEntity thrower, Vec3d from, Vec3d net) {
        if (!hasPower(thrower)) {
            return;
        }
        OriginAdvancements.grant(thrower, "mario/basket_score");
        if (Math.hypot(net.x - from.x, net.z - from.z) >= HALF_COURT) {
            OriginAdvancements.grant(thrower, "mario/half_court");
        }
    }

    private static void checkDogs(ServerPlayerEntity player, long now) {
        List<? extends WolfEntity> dogs = player.getServerWorld().getEntitiesByType(EntityType.WOLF,
                wolf -> wolf.isAlive() && wolf.getCommandTags().contains(DOG_TAG) && player.getUuid().equals(wolf.getOwnerUuid()));
        if (dogs.isEmpty()) {
            return;
        }
        OriginAdvancements.grant(player, "mario/dogs");
        if (dogs.size() < 2) {
            return;
        }
        if (dogs.stream().allMatch(WolfEntity::hasArmor)) {
            OriginAdvancements.grant(player, "mario/dogs_armor");
        }
        // How long the younger dog has lived without dying (a respawned dog is a new wolf with a new tag)
        long youngest = Long.MAX_VALUE;
        for (WolfEntity dog : dogs) {
            youngest = Math.min(youngest, now - born(dog, now));
        }
        if (youngest >= HOUR) {
            OriginAdvancements.grant(player, "mario/dogs_1h");
        }
        if (youngest >= 8 * HOUR) {
            OriginAdvancements.grant(player, "mario/dogs_8h");
        }
    }

    private static long born(WolfEntity dog, long now) {
        for (String tag : dog.getCommandTags()) {
            if (tag.startsWith(BORN_TAG)) {
                try {
                    return Long.parseLong(tag.substring(BORN_TAG.length()));
                } catch (NumberFormatException e) {
                    break;
                }
            }
        }
        dog.addCommandTag(BORN_TAG + now);
        return now;
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
