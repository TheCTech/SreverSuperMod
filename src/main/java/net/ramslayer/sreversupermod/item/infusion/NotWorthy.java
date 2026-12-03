package net.ramslayer.sreversupermod.item.infusion;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Infused tools can sit in anyone's inventory, but only the worthy can hold them.
// Selecting one moves the selection to another hotbar slot, the offhand gets emptied into the inventory.
public class NotWorthy {
    private static final int MESSAGE_COOLDOWN = 40;
    private static final Map<UUID, Long> LAST_MESSAGE = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = server.getTicks();
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.isSpectator()) {
                    continue;
                }
                PlayerInventory inventory = player.getInventory();
                boolean heldInfused = Infusions.isInfused(inventory.getMainHandStack());
                boolean offhandInfused = Infusions.isInfused(inventory.offHand.get(0));
                if ((!heldInfused && !offhandInfused) || Infusions.isWorthy(player)) {
                    continue;
                }
                if (heldInfused) {
                    moveSelection(player, inventory);
                }
                if (offhandInfused) {
                    ItemStack stack = inventory.offHand.get(0);
                    inventory.offHand.set(0, ItemStack.EMPTY);
                    inventory.offerOrDrop(stack);
                }
                Long last = LAST_MESSAGE.get(player.getUuid());
                if (last == null || now - last >= MESSAGE_COOLDOWN) {
                    LAST_MESSAGE.put(player.getUuid(), now);
                    player.sendMessage(Text.translatable("message.sreversupermod.iron_miner.not_worthy").formatted(Formatting.GOLD), true);
                }
            }
        });
    }

    private static void moveSelection(ServerPlayerEntity player, PlayerInventory inventory) {
        int selected = inventory.selectedSlot;
        int hotbar = PlayerInventory.getHotbarSize();
        // nearest hotbar slot without an infused tool
        for (int distance = 1; distance < hotbar; distance++) {
            for (int slot : new int[]{selected + distance, selected - distance}) {
                if (slot >= 0 && slot < hotbar && !Infusions.isInfused(inventory.getStack(slot))) {
                    inventory.selectedSlot = slot;
                    player.networkHandler.sendPacket(new UpdateSelectedSlotS2CPacket(slot));
                    return;
                }
            }
        }
        // whole hotbar is infused tools: swap the held one into the main inventory
        ItemStack held = inventory.getStack(selected);
        for (int slot = hotbar; slot < inventory.main.size(); slot++) {
            ItemStack other = inventory.getStack(slot);
            if (!Infusions.isInfused(other)) {
                inventory.setStack(slot, held);
                inventory.setStack(selected, other);
                return;
            }
        }
        inventory.setStack(selected, ItemStack.EMPTY);
        player.dropItem(held, false, true);
    }
}
