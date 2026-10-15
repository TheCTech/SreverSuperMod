package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Paranoia: deep underground the player sometimes sees a diamond vein that only exists in packets sent to them
public class FakeDiamonds {
    private static final int CHECK_INTERVAL = 100;
    private static final float CHANCE = 1f / 10f;
    private static final long COOLDOWN_TICKS = 20 * 60;
    private static final long LIFETIME_TICKS = 20 * 90;
    private static final int MAX_Y = 16;
    private static final double MIN_DISTANCE = 6;
    private static final double MAX_DISTANCE = 12;
    private static final int MIN_SIZE = 4;
    private static final int MAX_SIZE = 7;

    private static final Map<UUID, Long> LAST_VEIN = new HashMap<>();
    private static final Map<UUID, FakeVein> ACTIVE = new ConcurrentHashMap<>();

    private record FakeVein(ServerWorld world, Map<BlockPos, BlockState> realStates, long expiresAt) {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FakeDiamonds::tick);

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            FakeVein vein = ACTIVE.get(player.getUuid());
            if (vein != null && vein.realStates().containsKey(pos) && player instanceof ServerPlayerEntity serverPlayer) {
                reveal(serverPlayer);
            }
            return true;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUuid()));
    }

    private static void tick(MinecraftServer server) {
        long now = server.getOverworld().getTime();

        for (Map.Entry<UUID, FakeVein> entry : ACTIVE.entrySet()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            FakeVein vein = entry.getValue();
            if (player == null || player.getServerWorld() != vein.world()) {
                ACTIVE.remove(entry.getKey());
            } else if (now >= vein.expiresAt()) {
                reveal(player);
            }
        }

        if (now % CHECK_INTERVAL != 0) {
            return;
        }

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID uuid = player.getUuid();
            if (ACTIVE.containsKey(uuid) || player.isSpectator() || player.getY() >= MAX_Y || !Paranoia.hasPower(player)) {
                continue;
            }
            Long last = LAST_VEIN.get(uuid);
            if (last != null && now - last < COOLDOWN_TICKS) {
                continue;
            }
            if (player.getRandom().nextFloat() >= CHANCE) {
                continue;
            }
            BlockPos seed = findSeed(player);
            if (seed == null) {
                continue;
            }
            ServerWorld world = player.getServerWorld();
            FakeVein vein = new FakeVein(world, growVein(world, seed, player.getRandom()), now + LIFETIME_TICKS);
            LAST_VEIN.put(uuid, now);
            ACTIVE.put(uuid, vein);
            vein.realStates().forEach((pos, real) -> player.networkHandler.sendPacket(new BlockUpdateS2CPacket(pos, toOre(real))));
        }
    }


    private static BlockPos findSeed(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d eye = player.getEyePos();
        Random random = player.getRandom();
        for (int attempt = 0; attempt < 10; attempt++) {
            float yawOffset = (35 + random.nextFloat() * 45) * (random.nextBoolean() ? 1 : -1);
            float pitch = MathHelper.clamp(player.getPitch() + (random.nextFloat() - 0.5f) * 60, -60, 60);
            Vec3d dir = Vec3d.fromPolar(pitch, player.getYaw() + yawOffset);
            BlockHitResult hit = world.raycast(new RaycastContext(eye, eye.add(dir.multiply(MAX_DISTANCE)),
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, player));
            if (hit.getType() != HitResult.Type.BLOCK || hit.getPos().distanceTo(eye) < MIN_DISTANCE) {
                continue;
            }
            if (toOre(world.getBlockState(hit.getBlockPos())) != null) {
                return hit.getBlockPos();
            }
        }
        return null;
    }

    private static Map<BlockPos, BlockState> growVein(ServerWorld world, BlockPos seed, Random random) {
        int size = MathHelper.nextInt(random, MIN_SIZE, MAX_SIZE);
        Map<BlockPos, BlockState> vein = new LinkedHashMap<>();
        List<BlockPos> frontier = new ArrayList<>();
        vein.put(seed, world.getBlockState(seed));
        frontier.add(seed);
        while (vein.size() < size && !frontier.isEmpty()) {
            BlockPos from = frontier.get(random.nextInt(frontier.size()));
            List<BlockPos> options = new ArrayList<>();
            for (Direction direction : Direction.values()) {
                BlockPos next = from.offset(direction);
                if (!vein.containsKey(next) && toOre(world.getBlockState(next)) != null) {
                    options.add(next);
                }
            }
            if (options.isEmpty()) {
                frontier.remove(from);
                continue;
            }
            BlockPos next = options.get(random.nextInt(options.size()));
            vein.put(next, world.getBlockState(next));
            frontier.add(next);
        }
        return vein;
    }

    private static BlockState toOre(BlockState state) {
        if (state.isOf(Blocks.STONE)) {
            return Blocks.DIAMOND_ORE.getDefaultState();
        }
        if (state.isOf(Blocks.DEEPSLATE)) {
            return Blocks.DEEPSLATE_DIAMOND_ORE.getDefaultState();
        }
        return null;
    }


    private static void reveal(ServerPlayerEntity player) {
        FakeVein vein = ACTIVE.remove(player.getUuid());
        if (vein == null || player.getServerWorld() != vein.world()) {
            return;
        }
        for (BlockPos pos : vein.realStates().keySet()) {
            player.networkHandler.sendPacket(new BlockUpdateS2CPacket(vein.world(), pos));
        }
    }


    public static void onPacketSent(ServerPlayerEntity player, Packet<?> packet) {
        FakeVein vein = ACTIVE.get(player.getUuid());
        if (vein == null || player.getServerWorld() != vein.world()) {
            return;
        }
        if (packet instanceof BlockUpdateS2CPacket update) {
            resync(player, vein, update.getPos(), update.getState());
        } else if (packet instanceof ChunkDeltaUpdateS2CPacket delta) {
            delta.visitUpdates((pos, state) -> resync(player, vein, pos, state));
        } else if (packet instanceof ChunkDataS2CPacket chunk) {
            for (BlockPos pos : vein.realStates().keySet()) {
                if (ChunkSectionPos.getSectionCoord(pos.getX()) == chunk.getChunkX()
                        && ChunkSectionPos.getSectionCoord(pos.getZ()) == chunk.getChunkZ()) {
                    resync(player, vein, pos, vein.world().getBlockState(pos));
                }
            }
        }
    }

    private static void resync(ServerPlayerEntity player, FakeVein vein, BlockPos pos, BlockState state) {
        BlockState real = vein.realStates().get(pos);
        if (real == null || ACTIVE.get(player.getUuid()) != vein || state == toOre(real)) {
            return;
        }
        if (state == real) {
            player.networkHandler.sendPacket(new BlockUpdateS2CPacket(pos.toImmutable(), toOre(real)));
        } else {

            reveal(player);
        }
    }
}