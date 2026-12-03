package net.ramslayer.sreversupermod.item.infusion;

import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;

import java.util.ArrayList;
import java.util.List;

// Sneak + right-click at the air with an infused tool: every infusion enchant comes off and its infusion item
// (same tier) is given back
public class InfusionExtraction {

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (hand != Hand.MAIN_HAND || !player.isSneaking() || !Infusions.isInfused(stack)
                    || !Infusions.hasOrigin(player) || !aimingAtAir(player)) {
                return TypedActionResult.pass(stack);
            }
            if (!world.isClient) {
                extract(player, stack);
                world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.PLAYERS, 1.0f, 1.0f);
                player.sendMessage(Text.translatable("message.sreversupermod.iron_miner.infusions_removed"), true);
            }
            return TypedActionResult.success(stack, world.isClient);
        });
    }

    private static boolean aimingAtAir(PlayerEntity player) {
        return player.raycast(player.getBlockInteractionRange(), 1.0f, false).getType() == HitResult.Type.MISS;
    }

    private static void extract(PlayerEntity player, ItemStack stack) {
        List<ItemStack> returned = new ArrayList<>();
        var enchantments = EnchantmentHelper.getEnchantments(stack);
        for (RegistryEntry<Enchantment> entry : enchantments.getEnchantments()) {
            if (Infusions.isInfusionEnchantment(entry)) {
                returned.add(Infusions.infusionStack(entry, enchantments.getLevel(entry)));
            }
        }
        EnchantmentHelper.apply(stack, builder -> builder.remove(Infusions::isInfusionEnchantment));
        for (ItemStack infusion : returned) {
            player.getInventory().offerOrDrop(infusion);
        }
    }
}
