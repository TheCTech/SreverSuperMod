package net.ramslayer.sreversupermod.block.redstone;

import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Server-wide state of the wireless channels (0000-9999). A channel is on while any powered
// Wireless Transmitter is set to it, or for a moment after a Redstone Remote pulses it.
// Works across any distance and dimension.
public class WirelessChannels extends PersistentState {
    public static final int CHANNELS = 10000;
    public static final int DIGITS = 4;
    private static final String NAME = "sreversupermod_wireless_channels";

    // Powered transmitters and the channel each is on
    private final Map<GlobalPos, Integer> poweredTransmitters = new HashMap<>();
    // Remote pulses: channel -> overworld time the pulse ends
    private final Int2LongMap pulses = new Int2LongOpenHashMap();
    private final MinecraftServer server;

    private WirelessChannels(MinecraftServer server) {
        this.server = server;
    }

    public static WirelessChannels get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(
                new Type<>(() -> new WirelessChannels(server), (nbt, lookup) -> fromNbt(server, nbt), null), NAME);
    }

    public static String format(int channel) {
        return String.format("%04d", channel);
    }

    private long now() {
        return server.getOverworld().getTime();
    }

    public boolean isActive(int channel) {
        long end = pulses.getOrDefault(channel, Long.MIN_VALUE);
        if (end != Long.MIN_VALUE) {
            if (now() < end) {
                return true;
            }
            pulses.remove(channel);
        }
        return poweredTransmitters.containsValue(channel);
    }

    // Turns the channel on for the given number of ticks
    public void pulse(int channel, int ticks) {
        pulses.put(channel, now() + ticks);
    }

    // Who pressed a Redstone Remote on a channel last and from where, for the Redstone Sniffer advancement.
    // Not saved.
    public record PulseSource(UUID player, GlobalPos pos) {}
    private final Map<Integer, PulseSource> pulseSources = new HashMap<>();

    public void pulse(int channel, int ticks, PulseSource source) {
        pulse(channel, ticks);
        pulseSources.put(channel, source);
    }

    // The remote press behind a channel's current pulse, or null
    public PulseSource activePulseSource(int channel) {
        long end = pulses.getOrDefault(channel, Long.MIN_VALUE);
        return end != Long.MIN_VALUE && now() < end ? pulseSources.get(channel) : null;
    }

    // channel < 0 means the transmitter at pos is unpowered or gone
    public void setTransmitter(GlobalPos pos, int channel) {
        Integer old = channel < 0 ? poweredTransmitters.remove(pos) : poweredTransmitters.put(pos, channel);
        if (old == null ? channel >= 0 : old != channel) {
            markDirty();
        }
    }

    private static WirelessChannels fromNbt(MinecraftServer server, NbtCompound nbt) {
        WirelessChannels channels = new WirelessChannels(server);
        NbtList list = nbt.getList("transmitters", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);
            Identifier dimension = Identifier.tryParse(entry.getString("dimension"));
            if (dimension == null) {
                continue;
            }
            GlobalPos pos = GlobalPos.create(RegistryKey.of(RegistryKeys.WORLD, dimension),
                    BlockPos.fromLong(entry.getLong("pos")));
            channels.poweredTransmitters.put(pos, entry.getInt("channel"));
        }
        return channels;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NbtList list = new NbtList();
        poweredTransmitters.forEach((pos, channel) -> {
            NbtCompound entry = new NbtCompound();
            entry.putString("dimension", pos.dimension().getValue().toString());
            entry.putLong("pos", pos.pos().asLong());
            entry.putInt("channel", channel);
            list.add(entry);
        });
        nbt.put("transmitters", list);
        return nbt;
    }
}
