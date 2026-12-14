package net.ramslayer.sreversupermod.item;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.item.datacard.DataCard;

public class ModDataComponents {
    // The wireless channel (0000-9999) a Redstone Remote is tuned to
    public static final ComponentType<Integer> REMOTE_CHANNEL = Registry.register(Registries.DATA_COMPONENT_TYPE,
            SreverSuperMod.id("remote_channel"),
            ComponentType.<Integer>builder().codec(Codec.intRange(0, 9999)).packetCodec(PacketCodecs.VAR_INT).build());

    // The mob a Data Card is recording and the kills so far
    public static final ComponentType<DataCard> DATA_CARD = Registry.register(Registries.DATA_COMPONENT_TYPE,
            SreverSuperMod.id("data_card"),
            ComponentType.<DataCard>builder().codec(DataCard.CODEC).packetCodec(DataCard.PACKET_CODEC).build());

    public static void registerModDataComponents() {
        SreverSuperMod.LOGGER.info("Registering data components");
    }
}
