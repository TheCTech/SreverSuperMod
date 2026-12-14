package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Remembers the nicks of everyone who has joined this world, so paranoia can fake their joins
public class KnownPlayers {
    private static final Set<String> NAMES = new LinkedHashSet<>();

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(KnownPlayers::load);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> NAMES.clear());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (NAMES.add(handler.player.getGameProfile().getName())) {
                save(server);
            }
        });
    }

    public static List<String> all() {
        return new ArrayList<>(NAMES);
    }

    public static List<String> offline(MinecraftServer server) {
        List<String> offline = new ArrayList<>();
        for (String name : NAMES) {
            if (server.getPlayerManager().getPlayer(name) == null) {
                offline.add(name);
            }
        }
        return offline;
    }

    private static Path file(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("sreversupermod_known_players.txt");
    }

    private static void load(MinecraftServer server) {
        NAMES.clear();
        Path file = file(server);
        if (!Files.exists(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (!line.isBlank()) {
                    NAMES.add(line.trim());
                }
            }
        } catch (IOException e) {
            SreverSuperMod.LOGGER.warn("Couldn't read known players", e);
        }
    }

    private static void save(MinecraftServer server) {
        try {
            Files.write(file(server), NAMES, StandardCharsets.UTF_8);
        } catch (IOException e) {
            SreverSuperMod.LOGGER.warn("Couldn't save known players", e);
        }
    }
}
