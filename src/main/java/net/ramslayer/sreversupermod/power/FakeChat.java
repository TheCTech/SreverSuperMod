package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Paranoia: the player sometimes sees chat messages that nobody else got (fake joins, leaves, deaths, server restarts)
public class FakeChat {
    private static final int CHECK_INTERVAL = 20;
    // about once every 15 minutes on average (7 minute cooldown plus ~8 minutes of rolls)
    private static final float CHANCE = 1f / (8 * 60);
    private static final long COOLDOWN_TICKS = 20 * 60 * 7;

    private static final List<String> DEATHS = List.of(
            "death.attack.fall",
            "death.attack.lava",
            "death.attack.drown",
            "death.attack.explosion",
            "death.attack.inWall",
            "death.attack.magic",
            "death.attack.starve",
            "death.fell.accident.generic"
    );

    private static final Map<UUID, Long> LAST = new HashMap<>();
    private static final long RESTART_COOLDOWN_TICKS = 20 * 60 * 60 * 2;
    private static final Map<UUID, Long> LAST_RESTART = new HashMap<>();
    // fake "made X a server operator", on its own timer: about once every 30 minutes (20 minute cooldown plus ~10 minutes of rolls)
    private static final float OP_CHANCE = 1f / (10 * 60);
    private static final long OP_COOLDOWN_TICKS = 20 * 60 * 20;
    private static final Map<UUID, Long> LAST_OP = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FakeChat::tick);
        // world time restarts per world, so stale cooldowns would block it after switching worlds
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LAST.clear();
            LAST_RESTART.clear();
            LAST_OP.clear();
        });
    }

    private static void tick(MinecraftServer server) {
        long now = server.getOverworld().getTime();
        if (now % CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID uuid = player.getUuid();
            if (!Paranoia.hasPower(player)) {
                continue;
            }
            tryOp(server, player, now);
            Long last = LAST.get(uuid);
            if (last != null && now - last < COOLDOWN_TICKS) {
                continue;
            }
            if (player.getRandom().nextFloat() >= CHANCE) {
                continue;
            }
            LAST.put(uuid, now);
            trigger(server, player, now);
        }
    }

    private static void trigger(MinecraftServer server, ServerPlayerEntity player, long now) {
        Random random = player.getRandom();
        List<ServerPlayerEntity> others = server.getPlayerManager().getPlayerList().stream()
                .filter(other -> other != player)
                .toList();
        List<String> offline = KnownPlayers.offline(server);

        // leaving and dying need someone else online, joining needs a known offline nick, restarts at most once every 2 hours
        List<Runnable> options = new ArrayList<>();
        Long lastRestart = LAST_RESTART.get(player.getUuid());
        if (lastRestart == null || now - lastRestart >= RESTART_COOLDOWN_TICKS) {
            options.add(() -> {
                LAST_RESTART.put(player.getUuid(), now);
                restart(player);
            });
        }
        if (!others.isEmpty()) {
            options.add(() -> {
                ServerPlayerEntity victim = others.get(random.nextInt(others.size()));
                player.sendMessage(Text.translatable("multiplayer.player.left", victim.getDisplayName()).formatted(Formatting.YELLOW), false);
            });
            options.add(() -> {
                ServerPlayerEntity victim = others.get(random.nextInt(others.size()));
                player.sendMessage(Text.translatable(DEATHS.get(random.nextInt(DEATHS.size())), victim.getDisplayName()), false);
            });
        }
        if (!offline.isEmpty()) {
            options.add(() -> fakeJoin(player, offline.get(random.nextInt(offline.size()))));
        }
        if (!options.isEmpty()) {
            options.get(random.nextInt(options.size())).run();
        }
    }

    private static void tryOp(MinecraftServer server, ServerPlayerEntity player, long now) {
        Long last = LAST_OP.get(player.getUuid());
        if ((last != null && now - last < OP_COOLDOWN_TICKS) || player.getRandom().nextFloat() >= OP_CHANCE) {
            return;
        }
        LAST_OP.put(player.getUuid(), now);
        // always their own nick: they "got op" but can't actually use any of it
        String name = player.getGameProfile().getName();
        // what ops see when the console runs /op
        player.sendMessage(Text.translatable("chat.type.admin", "Server", Text.translatable("commands.op.success", name))
                .formatted(Formatting.GRAY, Formatting.ITALIC), false);
    }

    // someone offline "joins", and sometimes "leaves" again a few minutes later
    private static void fakeJoin(ServerPlayerEntity player, String name) {
        player.sendMessage(Text.translatable("multiplayer.player.joined", Text.literal(name)).formatted(Formatting.YELLOW), false);
        if (player.getRandom().nextBoolean()) {
            ParanoiaScheduler.schedule(player, 20 * (60 + player.getRandom().nextInt(180)), p -> {
                if (p.getServer().getPlayerManager().getPlayer(name) == null) {
                    p.sendMessage(Text.translatable("multiplayer.player.left", Text.literal(name)).formatted(Formatting.YELLOW), false);
                }
            });
        }
    }

    // counts down from 30 and then nothing happens
    private static void restart(ServerPlayerEntity player) {
        announce(player, "Restarting in 30s");
        for (int seconds : new int[]{20, 10, 5, 4, 3, 2, 1}) {
            ParanoiaScheduler.schedule(player, 20 * (30 - seconds), p -> announce(p, "Restarting in " + seconds + "s"));
        }
    }

    private static void announce(ServerPlayerEntity player, String message) {
        player.sendMessage(Text.translatable("chat.type.announcement", "Server", message), false);
    }
}
