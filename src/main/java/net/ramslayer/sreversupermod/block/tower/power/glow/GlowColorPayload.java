package net.ramslayer.sreversupermod.block.tower.power.glow;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Tells the clients that see an entity which color its tower glow has, vanilla only colors glowing by scoreboard team
public record GlowColorPayload(int entityId, int color, int duration) implements CustomPayload {
    public static final Id<GlowColorPayload> ID = new Id<>(SreverSuperMod.id("glow_color"));
    public static final PacketCodec<RegistryByteBuf, GlowColorPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, GlowColorPayload::entityId,
            PacketCodecs.INTEGER, GlowColorPayload::color,
            PacketCodecs.VAR_INT, GlowColorPayload::duration,
            GlowColorPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    public static void send(Entity entity, int color, int duration) {
        GlowColorPayload payload = new GlowColorPayload(entity.getId(), color, duration);
        for (ServerPlayerEntity player : PlayerLookup.tracking(entity)) {
            ServerPlayNetworking.send(player, payload);
        }
        // Players are not tracking themselves, but can see their own glow in third person
        if (entity instanceof ServerPlayerEntity self) {
            ServerPlayNetworking.send(self, payload);
        }
    }
}
