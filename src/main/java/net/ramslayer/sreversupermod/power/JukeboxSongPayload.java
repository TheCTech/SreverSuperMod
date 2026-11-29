package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Starts the human jukebox song on a client, following the entity and skipping to the given position so everyone hears it in sync
public record JukeboxSongPayload(int entityId, int offsetMillis) implements CustomPayload {
    public static final Id<JukeboxSongPayload> ID = new Id<>(SreverSuperMod.id("jukebox_song"));
    public static final PacketCodec<RegistryByteBuf, JukeboxSongPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, JukeboxSongPayload::entityId,
            PacketCodecs.VAR_INT, JukeboxSongPayload::offsetMillis,
            JukeboxSongPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }
}
