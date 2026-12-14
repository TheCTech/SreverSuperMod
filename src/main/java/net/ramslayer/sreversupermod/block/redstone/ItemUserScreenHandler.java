package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.PlayerEntity;
import net.ramslayer.sreversupermod.item.soulorb.SoulOrbItem;
import net.ramslayer.sreversupermod.power.RedstoneSnifferAdvancements;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.screen.ModScreenHandlers;

// Item User screen: the used item in the middle, the soul orb in the top right corner
public class ItemUserScreenHandler extends ScreenHandler {
    public static final int USE_SLOT_X = 80;
    public static final int USE_SLOT_Y = 40;
    public static final int ORB_SLOT_X = 146;
    public static final int ORB_SLOT_Y = 18;
    private static final int BLOCK_SLOTS = 2;

    private final Inventory inventory;

    // Client side
    public ItemUserScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(BLOCK_SLOTS));
    }

    public ItemUserScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        super(ModScreenHandlers.ITEM_USER, syncId);
        checkSize(inventory, BLOCK_SLOTS);
        this.inventory = inventory;
        inventory.onOpen(playerInventory.player);

        addSlot(new Slot(inventory, ItemUserBlockEntity.USE_SLOT, USE_SLOT_X, USE_SLOT_Y));
        addSlot(new Slot(inventory, ItemUserBlockEntity.ORB_SLOT, ORB_SLOT_X, ORB_SLOT_Y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isOf(ModItems.SOUL_ORB);
            }

            @Override
            public int getMaxItemCount() {
                return 1;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < BLOCK_SLOTS) {
            if (!insertItem(stack, BLOCK_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.isOf(ModItems.SOUL_ORB) && !slots.get(ItemUserBlockEntity.ORB_SLOT).hasStack()) {
            if (!insertItem(stack, ItemUserBlockEntity.ORB_SLOT, ItemUserBlockEntity.ORB_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!insertItem(stack, ItemUserBlockEntity.USE_SLOT, ItemUserBlockEntity.USE_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTakeItem(player, stack);
        return original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        // Redstone Sniffer advancement: leaving someone else's Soul Orb in the Item User
        GameProfile soul = SoulOrbItem.getBoundProfile(slots.get(ItemUserBlockEntity.ORB_SLOT).getStack());
        if (soul != null && soul.getId() != null && !soul.getId().equals(player.getUuid())) {
            RedstoneSnifferAdvancements.grant(player, "someone_elses_soul");
        }
        super.onClosed(player);
        inventory.onClose(player);
    }
}
