package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.item.ModItems;

import java.util.Set;

// Only Redstone Sniffers can place, open or configure their redstone blocks and use their items
// (except Block Placers and Item Users, which anyone can use once crafted).
// Redstone still drives the placed blocks for everyone.
public class SnifferAccess {
    public static final Identifier POWER = TowerAccess.ANTENNA_CRAFTER_POWER;

    private static Set<Block> blocks;
    private static Set<Item> items;

    public static Set<Block> blocks() {
        if (blocks == null) {
            // Block Placers and Item Users are left out: anyone may place and use them, only crafting is Sniffer-only
            blocks = Set.of(ModBlocks.FEEDBACK_COMPARATOR,
                    ModBlocks.REDSTONE_TIMER, ModBlocks.PULSE_EXTENDER, ModBlocks.PULSE_COUNTER, ModBlocks.CHUNK_LOADER,
                    ModBlocks.WIRELESS_TRANSMITTER, ModBlocks.WIRELESS_RECEIVER);
        }
        return blocks;
    }

    public static Set<Item> items() {
        if (items == null) {
            items = Set.of(ModItems.REDSTONE_REMOTE);
        }
        return items;
    }

    // A Redstone Sniffer item or block item
    public static boolean isSnifferItem(ItemStack stack) {
        return items().contains(stack.getItem())
                || (stack.getItem() instanceof BlockItem item && blocks().contains(item.getBlock()));
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    public static boolean canUse(PlayerEntity player) {
        // Item Users act through fake players and may use these too
        return player.isCreative() || player.isSpectator() || player instanceof FakePlayer || hasPower(player);
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (canUse(player)) {
                return ActionResult.PASS;
            }
            ItemStack stack = player.getStackInHand(hand);
            boolean placing = isSnifferItem(stack);
            boolean using = blocks().contains(world.getBlockState(hit.getBlockPos()).getBlock())
                    && !(player.shouldCancelInteraction() && !stack.isEmpty());
            if (!placing && !using) {
                return ActionResult.PASS;
            }
            deny(player);
            return ActionResult.FAIL;
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (canUse(player) || !items().contains(stack.getItem())) {
                return TypedActionResult.pass(stack);
            }
            deny(player);
            return TypedActionResult.fail(stack);
        });
    }

    private static void deny(PlayerEntity player) {
        if (!player.getWorld().isClient) {
            player.sendMessage(Text.translatable("message.sreversupermod.redstone_sniffer.no_access"), true);
        }
    }
}
