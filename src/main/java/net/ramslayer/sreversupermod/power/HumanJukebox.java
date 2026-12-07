package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.s2c.play.StopSoundS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.sound.ModSounds;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Human jukebox: the player constantly plays a song that follows them around and everyone nearby hears it.
// The song has one position per jukebox player, so someone walking into range joins in at that point instead of from the start.
public class HumanJukebox {
    public static final Identifier POWER = SreverSuperMod.id("speedrunner/speedrun_setup");

    // How far away other players can hear it (blocks). Volume above 1 is what extends the client's hearing range (16 blocks per 1.0).
    public static final float VOLUME = 1.0f;
    private static final float RANGE = VOLUME * 16.0f;
    // Length of the .ogg in ticks; the song restarts for everyone after this long
    private static final long TRACK_TICKS = 6383; // 5:19.1

    // jukebox player -> tick their song (re)started
    private static final Map<UUID, Long> SONG_START = new HashMap<>();
    // jukebox player -> players currently hearing it
    private static final Map<UUID, Set<UUID>> LISTENERS = new HashMap<>();
    // jukebox player -> tick they opened the pause menu; the song is stopped for everyone until they close it
    private static final Map<UUID, Long> PAUSED_AT = new HashMap<>();
    // Pause menu state the clients sent, applied on the next tick
    private static final Map<UUID, Boolean> PAUSE_REQUESTS = new HashMap<>();

    public static void register() {
        JukeboxSongPayload.register();
        JukeboxPausePayload.register();
        JukeboxResyncPayload.register();
        ServerTickEvents.END_SERVER_TICK.register(HumanJukebox::tick);
    }

    private static void tick(MinecraftServer server) {
        long now = server.getTicks();

        // Stop the music for jukeboxes that are gone, dead or lost the power; the song starts over when they come back
        Iterator<Map.Entry<UUID, Set<UUID>>> iterator = LISTENERS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Set<UUID>> entry = iterator.next();
            ServerPlayerEntity jukebox = server.getPlayerManager().getPlayer(entry.getKey());
            if (jukebox == null || !jukebox.isAlive() || !hasPower(jukebox)) {
                for (UUID listenerId : entry.getValue()) {
                    stop(server.getPlayerManager().getPlayer(listenerId));
                }
                SONG_START.remove(entry.getKey());
                PAUSED_AT.remove(entry.getKey());
                PAUSE_REQUESTS.remove(entry.getKey());
                iterator.remove();
            }
        }

        for (ServerPlayerEntity jukebox : server.getPlayerManager().getPlayerList()) {
            if (!jukebox.isAlive() || !hasPower(jukebox)) {
                continue;
            }
            Set<UUID> listeners = LISTENERS.computeIfAbsent(jukebox.getUuid(), uuid -> new HashSet<>());
            long start = SONG_START.computeIfAbsent(jukebox.getUuid(), uuid -> now);

            Boolean pauseRequest = PAUSE_REQUESTS.remove(jukebox.getUuid());
            if (Boolean.TRUE.equals(pauseRequest) && !PAUSED_AT.containsKey(jukebox.getUuid())) {
                // Paused: cut it for everyone; nobody hears it until the menu closes
                PAUSED_AT.put(jukebox.getUuid(), now);
                for (UUID listenerId : listeners) {
                    stop(server.getPlayerManager().getPlayer(listenerId));
                }
                listeners.clear();
            } else if (Boolean.FALSE.equals(pauseRequest) && PAUSED_AT.containsKey(jukebox.getUuid())) {
                // Resumed: move the start forward by the pause so the song carries on where it stopped,
                // everyone in range is a new listener again and gets it from that position below
                start += now - PAUSED_AT.remove(jukebox.getUuid());
                SONG_START.put(jukebox.getUuid(), start);
            }
            if (PAUSED_AT.containsKey(jukebox.getUuid())) {
                continue;
            }

            // Song ended: start it over for everyone on the same tick
            boolean restarted = now - start >= TRACK_TICKS;
            if (restarted) {
                start = now;
                SONG_START.put(jukebox.getUuid(), start);
            }
            int offsetMillis = (int) ((now - start) * 50);

            for (ServerPlayerEntity listener : server.getPlayerManager().getPlayerList()) {
                boolean inRange = listener.getWorld() == jukebox.getWorld()
                        && listener.squaredDistanceTo(jukebox) <= RANGE * RANGE;
                boolean hearing = listeners.contains(listener.getUuid());

                if (!inRange) {
                    // Walked away or changed dimension: cut it, they join back in sync when they return
                    if (hearing) {
                        stop(listener);
                        listeners.remove(listener.getUuid());
                    }
                } else if (!hearing || restarted) {
                    ServerPlayNetworking.send(listener, new JukeboxSongPayload(jukebox.getId(), restarted ? 0 : offsetMillis));
                    listeners.add(listener.getUuid());
                }
            }

            // Forget listeners who logged out
            listeners.removeIf(uuid -> server.getPlayerManager().getPlayer(uuid) == null);
        }
    }

    // The client lost the song (its sound engine restarted): forget it was listening so the next tick sends the song again
    public static void resync(ServerPlayerEntity player) {
        for (Set<UUID> listeners : LISTENERS.values()) {
            listeners.remove(player.getUuid());
        }
    }

    public static void setPaused(ServerPlayerEntity player, boolean paused) {
        PAUSE_REQUESTS.put(player.getUuid(), paused);
    }

    private static void stop(ServerPlayerEntity listener) {
        if (listener != null) {
            listener.networkHandler.sendPacket(new StopSoundS2CPacket(ModSounds.RACING_TRANCE.registryKey().getValue(), SoundCategory.MASTER));
        }
    }

    private static boolean hasPower(ServerPlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
