package net.ramslayer.sreversupermod.block.tower.gui;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;

// Sent by the power edit screen when the player changes a power's targets
public record TowerTargetFilterPayload(Identifier power, TowerTargetFilter filter) implements CustomPayload {
    public static final Id<TowerTargetFilterPayload> ID = new Id<>(SreverSuperMod.id("tower_target_filter"));
    public static final PacketCodec<RegistryByteBuf, TowerTargetFilterPayload> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, TowerTargetFilterPayload::power,
            TowerTargetFilter.PACKET_CODEC, TowerTargetFilterPayload::filter,
            TowerTargetFilterPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            if (context.player().currentScreenHandler instanceof TowerBaseScreenHandler handler && handler.canUse(context.player())) {
                handler.applyTargetFilter(payload.power(), payload.filter());
            }
        });
    }
}
