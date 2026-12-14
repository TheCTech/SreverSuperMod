package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Paranoia: rarely the player hears someone sneaking up, a door or a chest right behind them, but nobody is there
public class FakeFootsteps {
    private static final int CHECK_INTERVAL = 20;
    // about once every 30 minutes on average, at most once every 15
    private static final float CHANCE = 1f / (30 * 60);
    private static final long COOLDOWN_TICKS = 20 * 60 * 15;
    private static final double NOBODY_AROUND = 24;

    private static final Map<UUID, Long> LAST = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FakeFootsteps::tick);
        // world time restarts per world, so stale cooldowns would block it after switching worlds
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST.clear());
    }

    private static void tick(MinecraftServer server) {
        long now = server.getOverworld().getTime();
        if (now % CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID uuid = player.getUuid();
            if (player.isSpectator() || player.isSleeping() || !Paranoia.hasPower(player)) {
                continue;
            }
            Long last = LAST.get(uuid);
            if (last != null && now - last < COOLDOWN_TICKS) {
                continue;
            }
            if (player.getRandom().nextFloat() >= CHANCE || someoneAround(player)) {
                continue;
            }
            LAST.put(uuid, now);
            switch (player.getRandom().nextInt(4)) {
                case 0 -> door(player);
                case 1 -> chest(player);
                default -> footsteps(player);
            }
        }
    }

    private static boolean someoneAround(ServerPlayerEntity player) {
        return player.getServerWorld().getPlayers().stream()
                .anyMatch(other -> other != player && !other.isSpectator() && other.squaredDistanceTo(player) < NOBODY_AROUND * NOBODY_AROUND);
    }

    private static Vec3d behind(ServerPlayerEntity player, double distance) {
        Random random = player.getRandom();
        Vec3d back = Vec3d.fromPolar(0, player.getYaw()).multiply(-1).rotateY((random.nextFloat() - 0.5f) * 1.2f);
        return player.getPos().add(back.multiply(distance));
    }

    // a few slow steps that get closer, then stop
    private static void footsteps(ServerPlayerEntity player) {
        Random random = player.getRandom();
        int steps = 4 + random.nextInt(3);
        double start = 7 + random.nextDouble() * 3;
        Vec3d back = Vec3d.fromPolar(0, player.getYaw()).multiply(-1).rotateY((random.nextFloat() - 0.5f) * 1.2f);
        Vec3d origin = player.getPos();
        for (int i = 0; i < steps; i++) {
            double distance = start - i * 1.1;
            ParanoiaScheduler.schedule(player, i * (9 + random.nextInt(4)), p -> {
                Vec3d pos = origin.add(back.multiply(distance));
                play(p, stepSound(p.getServerWorld(), pos), pos, 0.3f, 0.9f + p.getRandom().nextFloat() * 0.1f);
            });
        }
    }

    private static void door(ServerPlayerEntity player) {
        Vec3d pos = behind(player, 5 + player.getRandom().nextDouble() * 3);
        play(player, SoundEvents.BLOCK_WOODEN_DOOR_OPEN, pos, 1.0f, 0.9f);
        ParanoiaScheduler.schedule(player, 30 + player.getRandom().nextInt(30),
                p -> play(p, SoundEvents.BLOCK_WOODEN_DOOR_CLOSE, pos, 1.0f, 0.9f));
    }

    private static void chest(ServerPlayerEntity player) {
        Vec3d pos = behind(player, 4 + player.getRandom().nextDouble() * 3);
        play(player, SoundEvents.BLOCK_CHEST_OPEN, pos, 0.5f, 0.95f);
        ParanoiaScheduler.schedule(player, 40 + player.getRandom().nextInt(40),
                p -> play(p, SoundEvents.BLOCK_CHEST_CLOSE, pos, 0.5f, 0.95f));
    }

    private static SoundEvent stepSound(ServerWorld world, Vec3d pos) {
        BlockPos feet = BlockPos.ofFloored(pos);
        for (int dy = 1; dy >= -3; dy--) {
            BlockState below = world.getBlockState(feet.up(dy - 1));
            if (!below.isAir() && world.getBlockState(feet.up(dy)).getCollisionShape(world, feet.up(dy)).isEmpty()) {
                return below.getSoundGroup().getStepSound();
            }
        }
        return BlockSoundGroup.STONE.getStepSound();
    }

    private static void play(ServerPlayerEntity player, SoundEvent sound, Vec3d pos, float volume, float pitch) {
        player.networkHandler.sendPacket(new PlaySoundS2CPacket(Registries.SOUND_EVENT.getEntry(sound), SoundCategory.PLAYERS,
                pos.x, pos.y, pos.z, volume, pitch, player.getRandom().nextLong()));
    }
}
