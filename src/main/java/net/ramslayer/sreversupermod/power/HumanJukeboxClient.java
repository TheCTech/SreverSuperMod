package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.SubtitlesHud;
import net.minecraft.client.sound.AudioStream;
import net.minecraft.client.sound.EntityTrackingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundLoader;
import net.minecraft.client.sound.WeightedSoundSet;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.mixin.InGameHudAccessor;
import net.ramslayer.sreversupermod.sound.ModSounds;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

// Client side of the human jukebox: plays the song from the position the server says (so everyone is in sync)
// and keeps its subtitle on screen for as long as it is playing
public class HumanJukeboxClient {
    private static final Identifier SOUND_ID = SreverSuperMod.id("racing_trance");
    private static final int REFRESH_TICKS = 20;

    private record Playing(SoundInstance sound, WeightedSoundSet soundSet, float range) {
    }

    private static final List<Playing> PLAYING = new ArrayList<>();
    private static boolean listening;
    private static int ticks;

    // jukebox entity id -> the song playing from it
    private static final Map<Integer, SoundInstance> SONGS = new HashMap<>();
    // Last pause menu state sent to the server
    private static boolean sentPaused;
    // Set when resources reload: that restarts the sound engine and silently stops the song
    private static boolean needsResync;
    private static int checkTicks;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(HumanJukeboxClient::tick);
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public Identifier getFabricId() {
                return SreverSuperMod.id("jukebox_resync");
            }

            @Override
            public void reload(ResourceManager manager) {
                // Only mid-game: the reload at game start has no song to lose, and resyncing then
                // would make the server send a second copy on top of the one it sends on join
                if (MinecraftClient.getInstance().world != null) {
                    needsResync = true;
                }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(JukeboxSongPayload.ID, (payload, context) -> {
            MinecraftClient client = context.client();
            Entity entity = client.world == null ? null : client.world.getEntityById(payload.entityId());
            if (entity == null) {
                return;
            }
            SoundInstance previous = SONGS.remove(payload.entityId());
            if (previous != null) {
                client.getSoundManager().stop(previous);
            }
            SoundInstance song = new SongSoundInstance(entity, payload.offsetMillis());
            SONGS.put(payload.entityId(), song);
            client.getSoundManager().play(song);
        });
        // Entity ids are per world
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            SONGS.clear();
            needsResync = false;
            // Clears a pause the server may still remember from before
            sentPaused = false;
            ClientPlayNetworking.send(new JukeboxPausePayload(false));
        });
    }

    private static void tick(MinecraftClient client) {
        updatePause(client);
        // Once the reload screen is gone, ask the server to send the song again from where it is now
        // Anything can silently kill the song on this client: F3+T, a resource pack change, or the master volume
        // going to 0% (vanilla stops every sound then and never restarts them). Once a second, drop songs that
        // are no longer playing and ask the server for them again; it resends only if we are still in range.
        if (++checkTicks % REFRESH_TICKS == 0 && SONGS.values().removeIf(song -> !client.getSoundManager().isPlaying(song))) {
            needsResync = true;
        }
        // Wait for the reload screen to close and for the volume to be up, or the resent song can't play either
        if (needsResync && client.getOverlay() == null && client.getNetworkHandler() != null
                && client.options.getSoundVolume(SoundCategory.MASTER) > 0) {
            needsResync = false;
            // Stop whatever is left before the server resends, so there's never two copies
            SONGS.values().forEach(client.getSoundManager()::stop);
            SONGS.clear();
            ClientPlayNetworking.send(JukeboxResyncPayload.INSTANCE);
        }
        // The sound manager isn't ready during mod init, so the listener is added on the first tick
        if (!listening) {
            client.getSoundManager().registerListener((sound, soundSet, range) -> {
                if (sound.getId().equals(SOUND_ID)) {
                    PLAYING.add(new Playing(sound, soundSet, range));
                }
            });
            listening = true;
        }
        if (PLAYING.isEmpty() || ++ticks % REFRESH_TICKS != 0) {
            return;
        }
        PLAYING.removeIf(playing -> !client.getSoundManager().isPlaying(playing.sound()));
        SubtitlesHud hud = ((InGameHudAccessor) client.inGameHud).getSubtitlesHud();
        for (Playing playing : PLAYING) {
            hud.onSoundPlayed(playing.sound(), playing.soundSet(), playing.range());
        }
    }

    // A human jukebox player opening or closing the pause menu pauses or resumes the song for everyone
    private static void updatePause(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            return;
        }
        PowerHolderComponent component = PowerHolderComponent.getNullable(client.player);
        boolean hasPower = component != null && PowerManager.getOptional(HumanJukebox.POWER).map(component::hasPower).orElse(false);
        boolean paused = hasPower && PauseMenuClient.isPaused(client);
        if (paused != sentPaused) {
            sentPaused = paused;
            ClientPlayNetworking.send(new JukeboxPausePayload(paused));
        }
    }

    // The song following the jukebox player, started partway in
    private static class SongSoundInstance extends EntityTrackingSoundInstance {
        private final int offsetMillis;

        SongSoundInstance(Entity entity, int offsetMillis) {
            super(ModSounds.RACING_TRANCE.value(), SoundCategory.MASTER, HumanJukebox.VOLUME, 1f, entity, entity.getRandom().nextLong());
            this.offsetMillis = offsetMillis;
        }

        @Override
        public CompletableFuture<AudioStream> getAudioStream(SoundLoader loader, Identifier id, boolean repeatInstantly) {
            CompletableFuture<AudioStream> stream = super.getAudioStream(loader, id, repeatInstantly);
            return offsetMillis <= 0 ? stream : stream.thenApply(this::skip);
        }

        // The stream can't seek, so read and throw away the audio before the position.
        // Decoding takes a moment too, so that time is skipped as well to land where everyone else is.
        private AudioStream skip(AudioStream stream) {
            long started = System.nanoTime();
            try {
                skipMillis(stream, offsetMillis);
                skipMillis(stream, (System.nanoTime() - started) / 1_000_000L);
            } catch (IOException e) {
                SreverSuperMod.LOGGER.warn("Couldn't skip ahead in the human jukebox song", e);
            }
            return stream;
        }

        private static void skipMillis(AudioStream stream, long millis) throws IOException {
            AudioFormat format = stream.getFormat();
            int frameSize = format.getChannels() * (format.getSampleSizeInBits() / 8);
            long bytes = (long) (millis / 1000.0 * format.getSampleRate()) * frameSize;
            while (bytes > 0) {
                int chunk = (int) Math.min(bytes, 65536);
                int read = stream.read(chunk).remaining();
                if (read <= 0) {
                    return;
                }
                bytes -= read;
            }
        }
    }
}
