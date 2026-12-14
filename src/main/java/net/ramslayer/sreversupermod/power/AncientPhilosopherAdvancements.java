package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.trim.ArmorTrim;
import net.minecraft.item.trim.ArmorTrimMaterials;
import net.minecraft.entity.Entity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

// Ancient Philosopher advancements granted from code (data/sreversupermod/advancement/origins/ancient_philosopher/)
public class AncientPhilosopherAdvancements {
    public static final Identifier LUMBERJACK = SreverSuperMod.id("ancient_philosopher/lumberjack");
    // I'm Yellin' Timber: logs cut with one swing (the broken log plus the column above it, which Lumberjack fells)
    public static final int MAX_TREE_LOGS = 31;
    // Five-Year Plan: totems of undying in the inventory at once
    public static final int FIVE_YEAR_PLAN_TOTEMS = 16;

    private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
    private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static void register() {
        // Red armor sets: красный свитер (full red leather) and Georgy Zhukov (full netherite with redstone trims),
        // and Five-Year Plan (16 totems)
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!hasPower(player, RedArmorRestriction.POWER)) {
                    continue;
                }
                if (wearsSet(player, LEATHER, false)) {
                    OriginAdvancements.grant(player, "ancient_philosopher/red_sweater");
                }
                if (wearsSet(player, NETHERITE, true)) {
                    OriginAdvancements.grant(player, "ancient_philosopher/zhukov");
                }
                if (player.getInventory().count(Items.TOTEM_OF_UNDYING) >= FIVE_YEAR_PLAN_TOTEMS) {
                    OriginAdvancements.grant(player, "ancient_philosopher/five_year_plan");
                }
            }
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity serverPlayer) || !state.isIn(BlockTags.LOGS)
                    || !player.getMainHandStack().isIn(ItemTags.AXES) || !hasPower(player, LUMBERJACK)) {
                return;
            }
            // The logs above are still there: Lumberjack breaks them one by one, a few ticks apart
            if (1 + logsAbove(world, pos) >= MAX_TREE_LOGS) {
                OriginAdvancements.grant(serverPlayer, "ancient_philosopher/timber");
            }
        });
    }

    // Every armor slot holds the matching piece, red (dyed red for leather, or a redstone trim if trimRequired)
    private static boolean wearsSet(ServerPlayerEntity player, Item[] pieces, boolean trimRequired) {
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            ItemStack stack = player.getEquippedStack(ARMOR_SLOTS[i]);
            if (!stack.isOf(pieces[i])) {
                return false;
            }
            if (trimRequired) {
                ArmorTrim trim = stack.get(DataComponentTypes.TRIM);
                if (trim == null || !trim.getMaterial().matchesKey(ArmorTrimMaterials.REDSTONE)) {
                    return false;
                }
            } else if (!RedArmorRestriction.isRed(stack)) {
                return false;
            }
        }
        return true;
    }

    private static int logsAbove(World world, BlockPos pos) {
        int count = 0;
        BlockPos.Mutable cursor = pos.mutableCopy().move(0, 1, 0);
        while (count < MAX_TREE_LOGS && world.getBlockState(cursor).isIn(BlockTags.LOGS)) {
            count++;
            cursor.move(0, 1, 0);
        }
        return count;
    }

    private static boolean hasPower(Entity entity, Identifier power) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(power).map(component::hasPower).orElse(false);
    }
}
