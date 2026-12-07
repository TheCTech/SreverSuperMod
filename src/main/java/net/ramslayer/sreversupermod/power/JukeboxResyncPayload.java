package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Sent by a client whose sound engine restarted (F3+T or a resource pack change), which silently kills every playing sound:
// the server then treats them as a new listener and sends the song again at the current position
public record JukeboxResyncPayload() implements CustomPayload {
    public static final JukeboxResyncPayload INSTANCE = new JukeboxResyncPayload();
    public static final Id<JukeboxResyncPayload> ID = new Id<>(SreverSuperMod.id("jukebox_resync"));
    public static final PacketCodec<RegistryByteBuf, JukeboxResyncPayload> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> HumanJukebox.resync(context.player()));
    }
}
