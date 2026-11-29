package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Sent by a human jukebox player's client when they open or close the pause menu, so the song pauses for everyone
public record JukeboxPausePayload(boolean paused) implements CustomPayload {
    public static final Id<JukeboxPausePayload> ID = new Id<>(SreverSuperMod.id("jukebox_pause"));
    public static final PacketCodec<RegistryByteBuf, JukeboxPausePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, JukeboxPausePayload::paused,
            JukeboxPausePayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> HumanJukebox.setPaused(context.player(), payload.paused()));
    }
}
