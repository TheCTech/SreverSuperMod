package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.network.packet.s2c.play.EntitiesDestroyS2CPacket;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

// Paranoia: near chests the player sometimes sees a fake ignited creeper that only exists in packets sent to them
public class Paranoia {
    public static final Identifier POWER = SreverSuperMod.id("conspiracy_theorist/paranoia");
    private static final int CHECK_INTERVAL = 20;
    private static final int CHEST_RANGE = 5;
    private static final float CHANCE = 1f / 90f;
    private static final long COOLDOWN_TICKS = 20 * 60 * 3;
    private static final int FUSE_TICKS = 30;

    private static final Map<UUID, Long> LAST_SCARE = new HashMap<>();
    private static final Map<UUID, FakeCreeper> ACTIVE = new HashMap<>();

    private record FakeCreeper(int entityId, Vec3d pos, ServerWorld world, long explodeAt) {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Paranoia::tick);
    }

    private static void tick(MinecraftServer server) {
        long now = server.getOverworld().getTime();

        Iterator<Map.Entry<UUID, FakeCreeper>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, FakeCreeper> entry = iterator.next();
            if (now < entry.getValue().explodeAt()) {
                continue;
            }
            iterator.remove();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player != null) {
                explode(player, entry.getValue());
            }
        }

        if (now % CHECK_INTERVAL != 0) {
            return;
        }

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID uuid = player.getUuid();
            if (ACTIVE.containsKey(uuid) || player.isSpectator() || !hasPower(player)) {
                continue;
            }
            Long last = LAST_SCARE.get(uuid);
            if (last != null && now - last < COOLDOWN_TICKS) {
                continue;
            }
            if (player.getRandom().nextFloat() >= CHANCE || !isNearChest(player)) {
                continue;
            }
            BlockPos spot = findSpot(player);
            if (spot != null) {
                LAST_SCARE.put(uuid, now);
                ACTIVE.put(uuid, spawn(player, spot, now));
            }
        }
    }

    private static boolean isNearChest(ServerPlayerEntity player) {
        BlockPos center = player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-CHEST_RANGE, -CHEST_RANGE, -CHEST_RANGE), center.add(CHEST_RANGE, CHEST_RANGE, CHEST_RANGE))) {
            BlockState state = player.getWorld().getBlockState(pos);
            if (state.isOf(Blocks.CHEST) || state.isOf(Blocks.TRAPPED_CHEST)) {
                return true;
            }
        }
        return false;
    }


    private static BlockPos findSpot(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d behind = Vec3d.fromPolar(0, player.getYaw()).multiply(-1);
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = (player.getRandom().nextDouble() - 0.5) * Math.PI * (attempt < 6 ? 0.5 : 2);
            double distance = 2 + player.getRandom().nextDouble();
            Vec3d dir = behind.rotateY((float) angle).multiply(distance);
            BlockPos base = BlockPos.ofFloored(player.getPos().add(dir));
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos pos = base.up(dy);
                if (world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                        && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                        && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP)) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static FakeCreeper spawn(ServerPlayerEntity player, BlockPos spot, long now) {
        ServerWorld world = player.getServerWorld();
        Vec3d pos = Vec3d.ofBottomCenter(spot);
        Vec3d toPlayer = player.getPos().subtract(pos);
        float yaw = (float) (MathHelper.atan2(toPlayer.z, toPlayer.x) * MathHelper.DEGREES_PER_RADIAN) - 90f;


        CreeperEntity creeper = new CreeperEntity(EntityType.CREEPER, world);
        creeper.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0);
        creeper.setHeadYaw(yaw);
        creeper.ignite();
        creeper.setFuseSpeed(1);

        player.networkHandler.sendPacket(new EntitySpawnS2CPacket(creeper.getId(), creeper.getUuid(), pos.x, pos.y, pos.z,
                0, yaw, EntityType.CREEPER, 0, Vec3d.ZERO, yaw));
        player.networkHandler.sendPacket(new EntityTrackerUpdateS2CPacket(creeper.getId(), creeper.getDataTracker().getChangedEntries()));
        player.networkHandler.sendPacket(new PlaySoundS2CPacket(Registries.SOUND_EVENT.getEntry(SoundEvents.ENTITY_CREEPER_PRIMED),
                SoundCategory.HOSTILE, pos.x, pos.y, pos.z, 1.0f, 0.5f, world.getRandom().nextLong()));

        return new FakeCreeper(creeper.getId(), pos, world, now + FUSE_TICKS);
    }

    private static void explode(ServerPlayerEntity player, FakeCreeper creeper) {
        player.networkHandler.sendPacket(new EntitiesDestroyS2CPacket(creeper.entityId()));
        if (player.getServerWorld() != creeper.world()) {
            return;
        }
        Vec3d pos = creeper.pos();
        player.networkHandler.sendPacket(new ParticleS2CPacket(ParticleTypes.EXPLOSION_EMITTER, false, pos.x, pos.y + 0.5, pos.z,
                0, 0, 0, 1, 1));
        player.networkHandler.sendPacket(new PlaySoundS2CPacket(SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE,
                pos.x, pos.y, pos.z, 4.0f, (1.0f + (player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.2f) * 0.7f,
                player.getRandom().nextLong()));
    }

    static boolean hasPower(ServerPlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}