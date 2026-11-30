package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

/**
 * Mario's items that normally stack to 64 stack to 67 instead, but only while they sit in his own inventory.
 * Smaller stacks (16, 1, ...) are left alone.
 */
public class SixtySeven {
    public static final Identifier POWER = SreverSuperMod.id("mario/sixty_seven");
    public static final int NORMAL_STACK = 64;
    public static final int MARIO_STACK = 67;

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    /** Returns the stack limit for {@code stack} in {@code player}'s inventory, given the slot/inventory's own cap. */
    public static int maxCount(PlayerEntity player, ItemStack stack, int slotCap, int original) {
        if (stack.getMaxCount() == NORMAL_STACK && hasPower(player)) {
            return Math.max(original, Math.min(slotCap, MARIO_STACK));
        }
        return original;
    }
}
