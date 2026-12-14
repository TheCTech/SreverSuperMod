package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerManager;
import io.github.apace100.apoli.power.type.ResourcePowerType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;
import net.ramslayer.sreversupermod.sound.ModSounds;

import java.util.UUID;

// Wasted Time: lingering near baby mobs for too long wastes speedrun time, and a pillager patrol shows up to punish it.
// The pillagers carry SUMMONED_TAG, which makes them drop nothing (see WastedTimeNoDropsMixin).
public class WastedTime {
    public static final Identifier POWER = SreverSuperMod.id("speedrunner/wasted_time");
    // Both are resources, so "/resource set <player> sreversupermod:speedrunner/wasted_time_cooldown 0" skips the cooldown
    public static final Identifier TIMER = SreverSuperMod.id("speedrunner/wasted_time_timer");
    public static final Identifier COOLDOWN = SreverSuperMod.id("speedrunner/wasted_time_cooldown");
    public static final String SUMMONED_TAG = "sreversupermod.wasted_time_patrol";

    private static final int CHECK_INTERVAL = 5;
    private static final double RANGE = 16.0;
    private static final int TRIGGER_TICKS = 20 * 4;
    private static final int COOLDOWN_TICKS = 20 * 30;
    private static final int PATROL_SIZE = 7;
    private static final int HUNT_INTERVAL = 20;
    // Follow range also caps how far the pathfinder looks, so it has to cover the spawn distance
    private static final double HUNT_FOLLOW_RANGE = 256.0;
    private static final String TARGET_TAG_PREFIX = "sreversupermod.wasted_time_target.";
    private static final int MIN_SPAWN_DISTANCE = 36;
    private static final int MAX_SPAWN_DISTANCE = 60;
    // Used when nothing that far out is loaded and ticking (low simulation distance)
    private static final int NEAR_MIN_SPAWN_DISTANCE = 16;
    private static final int NEAR_MAX_SPAWN_DISTANCE = 32;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(WastedTime::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % HUNT_INTERVAL == 0) {
            hunt(server);
        }
        if (server.getTicks() % CHECK_INTERVAL != 0) {
            return;
        }

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PowerHolderComponent component = PowerHolderComponent.getNullable(player);
            Power timerPower = PowerManager.getOptional(TIMER).orElse(null);
            Power cooldownPower = PowerManager.getOptional(COOLDOWN).orElse(null);
            if (component == null || timerPower == null || cooldownPower == null
                    || !(component.getPowerType(timerPower) instanceof ResourcePowerType timer)
                    || !(component.getPowerType(cooldownPower) instanceof ResourcePowerType cooldown)) {
                continue;
            }

            if (cooldown.getValue() > 0) {
                set(player, cooldownPower, cooldown, cooldown.getValue() - CHECK_INTERVAL);
                set(player, timerPower, timer, 0);
                continue;
            }

            if (player.isSpectator() || player.isCreative() || !player.isAlive()
                    || player.getWorld().getDifficulty() == Difficulty.PEACEFUL || !isNearBaby(player)) {
                set(player, timerPower, timer, 0);
                continue;
            }

            int time = timer.getValue() + CHECK_INTERVAL;
            if (time < TRIGGER_TICKS) {
                set(player, timerPower, timer, time);
                continue;
            }
            set(player, timerPower, timer, 0);
            if (spawnPatrol(player)) {
                set(player, cooldownPower, cooldown, COOLDOWN_TICKS);
                OriginAdvancements.grant(player, "speedrunner/criminal_record");
            }
        }
    }

    // The patrol always knows where its Speedrunner is: every second it re-locks the target and walks to them, walls or not
    private static void hunt(MinecraftServer server) {
        for (ServerWorld world : server.getWorlds()) {
            for (PillagerEntity pillager : world.getEntitiesByType(EntityType.PILLAGER, p -> p.isAlive() && p.getCommandTags().contains(SUMMONED_TAG))) {
                ServerPlayerEntity target = huntedPlayer(server, pillager);
                if (target == null || target.getWorld() != world || !target.isAlive() || target.isSpectator() || target.isCreative()) {
                    continue;
                }
                pillager.setTarget(target);
                pillager.setPatrolTarget(target.getBlockPos());
                // Close up and in sight the crossbow goal does the moving; otherwise path straight to them
                if (!pillager.canSee(target) || pillager.squaredDistanceTo(target) > 12 * 12) {
                    pillager.getNavigation().startMovingTo(target, 1.0);
                }
            }
        }
    }

    private static ServerPlayerEntity huntedPlayer(MinecraftServer server, PillagerEntity pillager) {
        for (String tag : pillager.getCommandTags()) {
            if (tag.startsWith(TARGET_TAG_PREFIX)) {
                try {
                    return server.getPlayerManager().getPlayer(UUID.fromString(tag.substring(TARGET_TAG_PREFIX.length())));
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static void set(ServerPlayerEntity player, Power power, ResourcePowerType resource, int value) {
        int clamped = Math.max(0, value);
        if (resource.getValue() != clamped) {
            resource.setValue(clamped);
            PowerHolderComponent.syncPower(player, power);
        }
    }

    private static boolean isNearBaby(ServerPlayerEntity player) {
        return !player.getWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(RANGE),
                entity -> entity.isBaby() && entity.isAlive() && !(entity instanceof PlayerEntity)
                        && entity.squaredDistanceTo(player) <= RANGE * RANGE).isEmpty();
    }

    private static boolean spawnPatrol(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Random random = player.getRandom();
        BlockPos origin = findSpot(world, player, random);
        if (origin == null) {
            return false;
        }

        int spawned = 0;
        for (int i = 0; i < PATROL_SIZE; i++) {
            BlockPos pos = i == 0 ? origin : nearbyGround(world, origin.add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2));
            if (pos == null) {
                pos = origin;
            }
            PillagerEntity pillager = EntityType.PILLAGER.create(world);
            if (pillager == null) {
                continue;
            }
            if (i == 0) {
                pillager.setPatrolLeader(true);
            }
            pillager.addCommandTag(SUMMONED_TAG);
            pillager.addCommandTag(TARGET_TAG_PREFIX + player.getUuidAsString());
            EntityAttributeInstance followRange = pillager.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
            if (followRange != null) {
                followRange.setBaseValue(HUNT_FOLLOW_RANGE);
            }
            pillager.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360f, 0f);
            pillager.initialize(world, world.getLocalDifficulty(pos), SpawnReason.PATROL, null);
            pillager.setPatrolTarget(player.getBlockPos());
            pillager.setTarget(player);
            // They spawn over 128 blocks away, where hostile mobs would otherwise despawn instantly
            pillager.setPersistent();
            world.spawnEntityAndPassengers(pillager);
            spawned++;
        }

        if (spawned == 0) {
            return false;
        }
        // Played from the Speedrunner and follows them; volume 8 = heard up to 128 blocks away (16 per 1.0)
        world.playSoundFromEntity(null, player, ModSounds.POLICE_SIREN.value(), SoundCategory.HOSTILE, 8f, 1f);
        player.sendMessage(Text.translatable("message.sreversupermod.speedrunner.wasted_time").formatted(Formatting.RED), true);
        return true;
    }

    // A random spot far away around the player's height, so it also works underground
    private static BlockPos findSpot(ServerWorld world, ServerPlayerEntity player, Random random) {
        BlockPos pos = findSpotAt(world, player, random, MIN_SPAWN_DISTANCE, MAX_SPAWN_DISTANCE);
        if (pos == null) {
            pos = findSpotAt(world, player, random, NEAR_MIN_SPAWN_DISTANCE, NEAR_MAX_SPAWN_DISTANCE);
        }
        if (pos != null) {
            return pos;
        }
        // Nothing far enough away fits (tight caves), so come from close by instead
        for (int attempt = 0; attempt < 12; attempt++) {
            pos = nearbyGround(world, player.getBlockPos().add(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
            if (pos != null && !pos.isWithinDistance(player.getBlockPos(), 2)) {
                return pos;
            }
        }
        return null;
    }

    private static BlockPos findSpotAt(ServerWorld world, ServerPlayerEntity player, Random random, int min, int max) {
        for (int attempt = 0; attempt < 48; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = min + random.nextInt(max - min + 1);
            BlockPos base = player.getBlockPos().add((int) Math.round(Math.cos(angle) * distance), 0, (int) Math.round(Math.sin(angle) * distance));
            // Only where entities actually tick, or they'd stand frozen out there
            if (!world.isChunkLoaded(base) || !world.shouldTickEntity(base)) {
                continue;
            }
            BlockPos pos = nearbyGround(world, base);
            if (pos != null) {
                return pos;
            }
        }
        return null;
    }

    private static BlockPos nearbyGround(ServerWorld world, BlockPos base) {
        for (int dy = 0; dy <= 12; dy++) {
            for (int sign : new int[]{1, -1}) {
                BlockPos pos = base.up(dy * sign);
                if (isStandable(world, pos)) {
                    return pos;
                }
                if (dy == 0) {
                    break;
                }
            }
        }
        return null;
    }

    private static boolean isStandable(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                && world.getFluidState(pos).isEmpty()
                && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }
}
