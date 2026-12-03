package net.ramslayer.sreversupermod.power.mtemp;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.CraftingResultSlot;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Big Feet: every pair of boots gets a random shoe size from 36 to 48, and this origin only fits size 48.
// Boots get their size when crafted (by anyone) or, once a second, wherever unsized boots show up on the server.
public class BigFeet {
    public static final Identifier POWER = SreverSuperMod.id("m_temp/big_feet");
    public static final String SIZE_KEY = SreverSuperMod.MOD_ID + ":shoe_size";

    public static final int MIN_SIZE = 36;
    public static final int MAX_SIZE = 48;
    public static final int FITTING_SIZE = 48;

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    public static void register() {
        // once a second, every unsized pair of boots on the server gets a size: player inventories,
        // opened containers, dropped items, item frames and anything a mob or armor stand is wearing/holding
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                Random random = player.getRandom();
                PlayerInventory inventory = player.getInventory();
                for (int i = 0; i < inventory.size(); i++) {
                    sizeIfNeeded(inventory.getStack(i), random);
                }
                for (Slot slot : player.currentScreenHandler.slots) {
                    // leave crafting previews alone so the crafting roll still decides their size
                    if (!(slot instanceof CraftingResultSlot)) {
                        sizeIfNeeded(slot.getStack(), random);
                    }
                }
                sizeIfNeeded(player.currentScreenHandler.getCursorStack(), random);
            }
            for (ServerWorld world : server.getWorlds()) {
                Random random = world.getRandom();
                for (Entity entity : world.iterateEntities()) {
                    if (entity instanceof ServerPlayerEntity) {
                        continue;
                    }
                    if (entity instanceof LivingEntity living) {
                        for (EquipmentSlot slot : EquipmentSlot.values()) {
                            sizeIfNeeded(living.getEquippedStack(slot), random);
                        }
                    } else if (entity instanceof ItemEntity item) {
                        ItemStack stack = item.getStack();
                        if (needsSize(stack)) {
                            ItemStack sized = stack.copy();
                            setSize(sized, roll(random));
                            item.setStack(sized);
                        }
                    } else if (entity instanceof ItemFrameEntity frame) {
                        ItemStack stack = frame.getHeldItemStack();
                        if (needsSize(stack)) {
                            ItemStack sized = stack.copy();
                            setSize(sized, roll(random));
                            frame.setHeldItemStack(sized, false);
                        }
                    }
                }
            }
        });
    }

    private static void sizeIfNeeded(ItemStack stack, Random random) {
        if (needsSize(stack)) {
            setSize(stack, roll(random));
        }
    }

    // Called from the crafting mixin, server side only
    public static void onCrafted(ItemStack stack, PlayerEntity player) {
        if (!needsSize(stack)) {
            return;
        }
        setSize(stack, roll(player.getRandom()));
    }

    private static boolean needsSize(ItemStack stack) {
        return !stack.isEmpty() && stack.isIn(ItemTags.FOOT_ARMOR) && getSize(stack) == 0;
    }

    private static int roll(Random random) {
        return MIN_SIZE + random.nextInt(MAX_SIZE - MIN_SIZE + 1);
    }

    private static void setSize(ItemStack stack, int size) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putInt(SIZE_KEY, size));
    }

    // 0 if the boots have no size
    public static int getSize(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        return data == null ? 0 : data.copyNbt().getInt(SIZE_KEY);
    }
}
