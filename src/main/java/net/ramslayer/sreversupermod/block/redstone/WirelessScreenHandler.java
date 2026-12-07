package net.ramslayer.sreversupermod.block.redstone;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.screen.ModScreenHandlers;

// Channel screen of a Wireless Transmitter or Receiver. Buttons 0-3 raise digit 0-3 (left to right), 4-7 lower it.
public class WirelessScreenHandler extends ScreenHandler {
    private final PropertyDelegate properties;
    private final ScreenHandlerContext context;

    // Client side
    public WirelessScreenHandler(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, new ArrayPropertyDelegate(1), ScreenHandlerContext.EMPTY);
    }

    public WirelessScreenHandler(int syncId, PlayerInventory inventory, PropertyDelegate properties, ScreenHandlerContext context) {
        super(ModScreenHandlers.WIRELESS, syncId);
        this.properties = properties;
        this.context = context;
        addProperties(properties);
    }

    public int getChannel() {
        return properties.get(0);
    }

    public static int getDigit(int channel, int digit) {
        return channel / pow10(WirelessChannels.DIGITS - 1 - digit) % 10;
    }

    private static int pow10(int n) {
        int result = 1;
        for (int i = 0; i < n; i++) {
            result *= 10;
        }
        return result;
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id < 0 || id >= 2 * WirelessChannels.DIGITS) {
            return false;
        }
        int digit = id % WirelessChannels.DIGITS;
        int step = id < WirelessChannels.DIGITS ? 1 : -1;
        int channel = getChannel();
        int place = pow10(WirelessChannels.DIGITS - 1 - digit);
        int newDigit = Math.floorMod(getDigit(channel, digit) + step, 10);
        properties.set(0, channel + (newDigit - getDigit(channel, digit)) * place);
        context.run((world, pos) -> {
            if (world instanceof ServerWorld serverWorld && world.getBlockState(pos).getBlock() instanceof WirelessBlock block) {
                block.onChannelChanged(serverWorld, pos, world.getBlockState(pos));
            }
        });
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return context.get((world, pos) -> world.getBlockState(pos).getBlock() instanceof WirelessBlock
                && player.squaredDistanceTo(pos.toCenterPos()) <= 64.0, true);
    }
}
