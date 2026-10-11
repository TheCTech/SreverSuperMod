package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.trim.ArmorTrim;
import net.minecraft.item.trim.ArmorTrimMaterials;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

public class RedArmorRestriction {
    public static final Identifier POWER = SreverSuperMod.id("ancient_philosopher/red_enjoyer_red_armor");

    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 10 != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (hasPower(player)) {
                    removeNonRedArmor(player);
                }
            }
        });
    }

    private static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    private static void removeNonRedArmor(PlayerEntity player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.getItem() instanceof ArmorItem && !isRed(stack)) {
                player.equipStack(slot, ItemStack.EMPTY);
                player.getInventory().offerOrDrop(stack);
            }
        }
    }

    public static boolean isRed(ItemStack stack) {
        ArmorTrim trim = stack.get(DataComponentTypes.TRIM);
        if (trim != null && trim.getMaterial().matchesKey(ArmorTrimMaterials.REDSTONE)) {
            return true;
        }

        DyedColorComponent dye = stack.get(DataComponentTypes.DYED_COLOR);
        if (dye == null) {
            return false;
        }
        int red = (dye.rgb() >> 16) & 0xFF;
        int green = (dye.rgb() >> 8) & 0xFF;
        int blue = dye.rgb() & 0xFF;
        return red >= 128 && red >= green * 1.5 && red >= blue * 1.5;
    }
}