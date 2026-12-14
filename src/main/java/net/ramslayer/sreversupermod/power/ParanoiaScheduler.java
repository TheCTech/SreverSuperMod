package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

// Runs delayed per-player paranoia actions; dropped if the player logs off
public class ParanoiaScheduler {
    private record Task(UUID player, long runAt, Consumer<ServerPlayerEntity> action) {
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static long ticks;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ParanoiaScheduler::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> cancel(handler.player.getUuid()));
    }

    public static void schedule(ServerPlayerEntity player, int delayTicks, Consumer<ServerPlayerEntity> action) {
        TASKS.add(new Task(player.getUuid(), ticks + delayTicks, action));
    }

    public static boolean hasPending(UUID player) {
        return TASKS.stream().anyMatch(task -> task.player().equals(player));
    }

    public static void cancel(UUID player) {
        TASKS.removeIf(task -> task.player().equals(player));
    }

    private static void tick(MinecraftServer server) {
        ticks++;
        List<Task> due = new ArrayList<>();
        Iterator<Task> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            if (ticks >= task.runAt()) {
                iterator.remove();
                due.add(task);
            }
        }
        for (Task task : due) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(task.player());
            if (player != null) {
                task.action().accept(player);
            }
        }
    }
}
