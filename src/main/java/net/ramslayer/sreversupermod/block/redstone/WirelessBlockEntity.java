package net.ramslayer.sreversupermod.block.redstone;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.block.ModBlockEntities;

// Holds the channel (0000-9999) of a Wireless Transmitter or Receiver
public class WirelessBlockEntity extends BlockEntity {
    private int channel;

    // Lets the channel screen read and change the channel
    final PropertyDelegate properties = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return channel;
        }

        @Override
        public void set(int index, int value) {
            setChannel(value);
        }

        @Override
        public int size() {
            return 1;
        }
    };

    public WirelessBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIRELESS, pos, state);
    }

    public int getChannel() {
        return channel;
    }

    public void setChannel(int channel) {
        this.channel = Math.floorMod(channel, WirelessChannels.CHANNELS);
        markDirty();
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        nbt.putInt("channel", channel);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        channel = Math.floorMod(nbt.getInt("channel"), WirelessChannels.CHANNELS);
    }
}
