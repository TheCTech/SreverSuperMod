package net.ramslayer.sreversupermod.item.datacard;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityType;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

// What a Data Card is recording: the mob, and how many of them its holder has killed so far
public record DataCard(Identifier mob, int kills) {
    public static final Codec<DataCard> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("mob").forGetter(DataCard::mob),
            Codec.intRange(0, 1000).fieldOf("kills").forGetter(DataCard::kills)
    ).apply(instance, DataCard::new));

    public static final PacketCodec<ByteBuf, DataCard> PACKET_CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, DataCard::mob,
            PacketCodecs.VAR_INT, DataCard::kills,
            DataCard::new);

    public EntityType<?> type() {
        return Registries.ENTITY_TYPE.get(mob);
    }

    // Null if the mob can't be on a card (e.g. a banned one from a /give)
    @Nullable
    public HologramTier tier() {
        return Registries.ENTITY_TYPE.containsId(mob) ? HologramTier.of(type()) : null;
    }

    public int killsNeeded() {
        HologramTier tier = tier();
        return tier == null ? Integer.MAX_VALUE : tier.getKillsNeeded();
    }

    public boolean isComplete() {
        return kills >= killsNeeded();
    }
}
