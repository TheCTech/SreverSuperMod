package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

import java.util.Set;

// Sent by a Speedrunner's client for origin advancements only the client can notice (its timer, its sound settings)
public record OriginAdvancementPayload(String advancement) implements CustomPayload {
    public static final Id<OriginAdvancementPayload> ID = new Id<>(SreverSuperMod.id("origin_advancement"));
    public static final PacketCodec<RegistryByteBuf, OriginAdvancementPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, OriginAdvancementPayload::advancement,
            OriginAdvancementPayload::new);

    public static final String NOT_WORLD_RECORD = "speedrunner/not_world_record";
    public static final String MUSIC_OFF = "speedrunner/music_off";
    public static final String FULL_SCREEN = "speedrunner/full_screen";
    // The only advancements a client may ask for
    private static final Set<String> ALLOWED = Set.of(NOT_WORLD_RECORD, MUSIC_OFF, FULL_SCREEN);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            if (ALLOWED.contains(payload.advancement()) && AdvancementCategories.isSpeedrunner(context.player())) {
                OriginAdvancements.grant(context.player(), payload.advancement());
            }
        });
    }
}
