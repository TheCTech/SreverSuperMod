package net.ramslayer.sreversupermod.power.fifaplayer;

import net.ramslayer.sreversupermod.advancement.OriginAdvancements;
import net.minecraft.item.Items;
import net.minecraft.stat.Stats;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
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
    public static final Identifier POWER = SreverSuperMod.id("fifa_player/big_feet");
    public static final String SIZE_KEY = SreverSuperMod.MOD_ID + ":shoe_size";

    public static final int MIN_SIZE = 36;
    public static final int MAX_SIZE = 48;
    public static final int FITTING_SIZE = 48;

    // The Struggle Is Real: how many pairs of boots that don't fit this player has had over time.
    // Each pair is marked once it's counted, so the same pair never counts twice
    public static final int STRUGGLE_PAIRS = 10;
    public static final int INVISIBLE_HOUR_TICKS = 60 * 60 * 20;
    private static final String COUNTED_KEY = SreverSuperMod.MOD_ID + ":struggle_counted";
    public static final AttachmentType<Integer> WRONG_BOOTS_SEEN = AttachmentRegistry.createPersistent(
            SreverSuperMod.id("wrong_boots_seen"), Codec.INT);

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
                        ItemStack stack = slot.getStack();
                        boolean fresh = needsSize(stack);
                        sizeIfNeeded(stack, random);
                        // Any1? (they don't fit) and Golden Scar (they fit): freshly found boots in a container (chest loot)
                        if (fresh && slot.inventory != inventory && hasPower(player)) {
                            OriginAdvancements.grant(player, getSize(stack) == FITTING_SIZE ? "fifa_player/chest_fit" : "fifa_player/chest_no_fit");
                        }
                    }
                }
                sizeIfNeeded(player.currentScreenHandler.getCursorStack(), random);
                if (hasPower(player)) {
                    if (hasEveryNetheriteSize(inventory)) {
                        OriginAdvancements.grant(player, "fifa_player/every_size");
                    }
                    countWrongBoots(player, inventory);
                    // Now You Don't: Now You See Me makes fifa_player invisible while sneaking, so sneak time is invisible time
                    if (player.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.SNEAK_TIME)) >= INVISIBLE_HOUR_TICKS) {
                        OriginAdvancements.grant(player, "fifa_player/invisible_hour");
                    }
                }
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

    // Shoe Store: a pair of netherite boots in every size from 36 to 48
    private static boolean hasEveryNetheriteSize(PlayerInventory inventory) {
        boolean[] found = new boolean[MAX_SIZE - MIN_SIZE + 1];
        int missing = found.length;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            int size = stack.isOf(Items.NETHERITE_BOOTS) ? getSize(stack) : 0;
            if (size >= MIN_SIZE && size <= MAX_SIZE && !found[size - MIN_SIZE]) {
                found[size - MIN_SIZE] = true;
                missing--;
            }
        }
        return missing == 0;
    }

    private static void countWrongBoots(ServerPlayerEntity player, PlayerInventory inventory) {
        int seen = player.getAttachedOrElse(WRONG_BOOTS_SEEN, 0);
        int before = seen;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            int size = stack.isIn(ItemTags.FOOT_ARMOR) ? getSize(stack) : 0;
            if (size == 0 || size >= FITTING_SIZE) {
                continue;
            }
            NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (data != null && data.copyNbt().getBoolean(COUNTED_KEY)) {
                continue;
            }
            NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putBoolean(COUNTED_KEY, true));
            seen++;
        }
        if (seen != before) {
            player.setAttached(WRONG_BOOTS_SEEN, seen);
        }
        if (seen >= STRUGGLE_PAIRS) {
            OriginAdvancements.grant(player, "fifa_player/struggle");
        }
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
