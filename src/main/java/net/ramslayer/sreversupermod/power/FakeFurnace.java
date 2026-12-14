package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Paranoia: sometimes an unlit furnace near the player lights up as if smelting on its own; only they see it
// (the client adds the flames and crackling itself for lit furnaces)
public class FakeFurnace {
    private static final int CHECK_INTERVAL = 20;
    // about once per 5 minutes spent near an unlit furnace, at most once every 10 minutes
    private static final float CHANCE = 1f / (5 * 60);
    private static final long COOLDOWN_TICKS = 20 * 60 * 10;
    private static final int RANGE = 8;
    private static final int MIN_DURATION = 20 * 20;
    private static final int MAX_DURATION = 20 * 50;

    private static final Map<UUID, Long> LAST = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FakeFurnace::tick);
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
            if (player.isSpectator() || !Paranoia.hasPower(player)) {
                continue;
            }
            Long last = LAST.get(uuid);
            if (last != null && now - last < COOLDOWN_TICKS) {
                continue;
            }
            if (player.getRandom().nextFloat() >= CHANCE) {
                continue;
            }
            List<BlockPos> furnaces = findUnlitFurnaces(player);
            if (furnaces.isEmpty()) {
                continue;
            }
            LAST.put(uuid, now);
            light(player, furnaces.get(player.getRandom().nextInt(furnaces.size())));
        }
    }

    private static List<BlockPos> findUnlitFurnaces(ServerPlayerEntity player) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos center = player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-RANGE, -RANGE, -RANGE), center.add(RANGE, RANGE, RANGE))) {
            BlockState state = player.getWorld().getBlockState(pos);
            if (state.getBlock() instanceof AbstractFurnaceBlock && !state.get(AbstractFurnaceBlock.LIT)) {
                found.add(pos.toImmutable());
            }
        }
        return found;
    }

    private static void light(ServerPlayerEntity player, BlockPos pos) {
        ServerWorld world = player.getServerWorld();
        BlockState real = world.getBlockState(pos);
        player.networkHandler.sendPacket(new BlockUpdateS2CPacket(pos, real.with(AbstractFurnaceBlock.LIT, true)));
        int duration = MIN_DURATION + player.getRandom().nextInt(MAX_DURATION - MIN_DURATION);
        ParanoiaScheduler.schedule(player, duration, p -> {
            if (p.getServerWorld() == world) {
                p.networkHandler.sendPacket(new BlockUpdateS2CPacket(world, pos));
            }
        });
    }
}
