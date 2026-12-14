package net.ramslayer.sreversupermod.block.tower.power.grounding;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Tells the clients that see a flying entity that a grounding beam is charging onto it from the tower top,
// ticks is how far the charge is (0 stops the beam) out of total, the client keeps the beam going on its own until it expires
public record GroundingBeamPayload(int entityId, double x, double y, double z, int ticks, int total) implements CustomPayload {
    public static final Id<GroundingBeamPayload> ID = new Id<>(SreverSuperMod.id("grounding_beam"));
    public static final PacketCodec<RegistryByteBuf, GroundingBeamPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, GroundingBeamPayload::entityId,
            PacketCodecs.DOUBLE, GroundingBeamPayload::x,
            PacketCodecs.DOUBLE, GroundingBeamPayload::y,
            PacketCodecs.DOUBLE, GroundingBeamPayload::z,
            PacketCodecs.VAR_INT, GroundingBeamPayload::ticks,
            PacketCodecs.VAR_INT, GroundingBeamPayload::total,
            GroundingBeamPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    public static void send(Entity entity, Vec3d from, int ticks, int total) {
        GroundingBeamPayload payload = new GroundingBeamPayload(entity.getId(), from.x, from.y, from.z, ticks, total);
        for (ServerPlayerEntity player : PlayerLookup.tracking(entity)) {
            ServerPlayNetworking.send(player, payload);
        }
        // Players are not tracking themselves, but should see the beam coming for them
        if (entity instanceof ServerPlayerEntity self) {
            ServerPlayNetworking.send(self, payload);
        }
    }
}
