package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.List;

// Architect: glass drops itself without silk touch
public class GlassHarvest {
    public static final Identifier POWER = SreverSuperMod.id("architect/glass_harvest");

    public static void onBlockDropped(PlayerEntity player, BlockState state, List<ItemStack> drops) {
        if (!(state.isIn(ConventionalBlockTags.GLASS_BLOCKS) || state.isIn(ConventionalBlockTags.GLASS_PANES))
                || state.getBlock().asItem() == null || !hasPower(player)) {
            return;
        }
        boolean alreadyDrops = drops.stream().anyMatch(drop -> drop.isOf(state.getBlock().asItem()));
        if (!alreadyDrops) {
            drops.add(new ItemStack(state.getBlock()));
        }
    }

    private static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}