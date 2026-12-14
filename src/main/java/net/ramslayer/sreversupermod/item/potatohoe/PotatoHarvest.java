package net.ramslayer.sreversupermod.item.potatohoe;

import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerManager;
import io.github.apace100.apoli.power.type.PowerType;
import io.github.apace100.apoli.util.PowerUtil;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;
import net.ramslayer.sreversupermod.item.ModItems;

import java.util.List;

public class PotatoHarvest {
    public static void register() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> areaHarvest(world, player, pos, state));
    }

    public static boolean isMaturePotato(BlockState state) {
        return state.isOf(Blocks.POTATOES) && state.get(CropBlock.AGE) == CropBlock.MAX_AGE;
    }

    // Called with the real drop list of a crop a player broke (the block is already gone at this point)
    public static void onCropHarvested(ServerWorld world, BlockPos pos, PlayerEntity player, BlockState state, ItemStack tool, List<ItemStack> drops) {
        if (!isMaturePotato(state) || !(tool.getItem() instanceof PotatoHoeItem) || !PotatoHoeItem.hasClass(player)) {
            return;
        }

        int level = PotatoHoeItem.getLevel(player);

        if (world.random.nextFloat() < level * PotatoHoeLevels.BONUS_POTATO_CHANCE_PER_LEVEL) {
            drops.add(new ItemStack(Items.POTATO));
        }
        if (level >= PotatoHoeLevels.GOLDEN_HARVEST && world.random.nextFloat() < PotatoHoeLevels.GOLDEN_POTATO_CHANCE) {
            drops.add(new ItemStack(ModItems.GOLDEN_POTATO));
        }

        int potatoes = drops.stream()
                .filter(drop -> drop.isOf(Items.POTATO))
                .mapToInt(ItemStack::getCount)
                .sum();
        addPotatoes(player, potatoes);

        // The tool passed in is a copy, so repair the hoe the player is actually holding
        ItemStack heldHoe = player.getMainHandStack();
        if (level >= PotatoHoeLevels.SELF_REPAIR && heldHoe.getItem() instanceof PotatoHoeItem) {
            heldHoe.setDamage(Math.max(0, heldHoe.getDamage() - potatoes));
        }

        if (level >= PotatoHoeLevels.AUTO_REPLANT && world.getBlockState(pos).isAir()
                && world.getBlockState(pos.down()).isOf(Blocks.FARMLAND)) {
            for (ItemStack drop : drops) {
                if (drop.isOf(Items.POTATO)) {
                    drop.decrement(1);
                    world.setBlockState(pos, Blocks.POTATOES.getDefaultState());
                    break;
                }
            }
        }
    }


    private static void areaHarvest(World world, PlayerEntity player, BlockPos pos, BlockState state) {
        if (!(world instanceof ServerWorld serverWorld) || player.isCreative() || !isMaturePotato(state)) {
            return;
        }

        ItemStack hoe = player.getMainHandStack();
        if (!(hoe.getItem() instanceof PotatoHoeItem) || !PotatoHoeItem.hasClass(player)
                || PotatoHoeItem.getLevel(player) < PotatoHoeLevels.AREA_HARVEST) {
            return;
        }

        for (BlockPos other : BlockPos.iterate(pos.add(-1, 0, -1), pos.add(1, 0, 1))) {
            BlockState otherState = world.getBlockState(other);
            if (other.equals(pos) || !isMaturePotato(otherState)) {
                continue;
            }

            BlockPos target = other.toImmutable();
            world.removeBlock(target, false);
            world.syncWorldEvent(WorldEvents.BLOCK_BROKEN, target, Block.getRawIdFromState(otherState));
            Block.getDroppedStacks(otherState, serverWorld, target, null, player, hoe)
                    .forEach(drop -> Block.dropStack(world, target, drop));
        }
    }

    private static void addPotatoes(PlayerEntity player, int potatoes) {
        Power power = PowerManager.getNullable(PotatoHoeItem.POTATO_COUNTER);
        PowerType counter = power == null ? null : PowerUtil.getNullablePowerType(power, player);
        if (potatoes > 0 && counter != null && PowerUtil.changeResourceValue(counter, potatoes)) {
            PowerHolderComponent.syncPower(player, power);
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            grantLevelAdvancements(serverPlayer);
        }
    }

    // Comrade (LVL10), Udarnik (LVL50) and Aleksei Stakhanov (LVL100)
    private static void grantLevelAdvancements(ServerPlayerEntity player) {
        int level = PotatoHoeItem.getLevel(player);
        if (level >= 10) {
            OriginAdvancements.grant(player, "ancient_philosopher/potato_10");
        }
        if (level >= 50) {
            OriginAdvancements.grant(player, "ancient_philosopher/potato_50");
        }
        if (level >= PotatoHoeLevels.MAX_LEVEL) {
            OriginAdvancements.grant(player, "ancient_philosopher/potato_100");
        }
    }
}