package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;

import java.util.List;

public class TowerAccess {
    public static final List<Identifier> POWERS = List.of(
            SreverSuperMod.id("conspiracy_theorist/5g_technician")
    );

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player.isSpectator() || canUse(player)) {
                return ActionResult.PASS;
            }
            ItemStack stack = player.getStackInHand(hand);
            boolean placingTower = stack.getItem() instanceof BlockItem item && item.getBlock() instanceof TowerBlock;
            boolean usingTower = world.getBlockState(hit.getBlockPos()).getBlock() instanceof TowerBlock
                    && !(player.shouldCancelInteraction() && !stack.isEmpty());
            if (!placingTower && !usingTower) {
                return ActionResult.PASS;
            }
            if (!world.isClient) {
                player.sendMessage(Text.translatable("message.sreversupermod.tower.no_access"), true);
            }
            return ActionResult.FAIL;
        });
    }

    // Can craft antennas only as an ingredient
    public static final Identifier ANTENNA_CRAFTER_POWER = SreverSuperMod.id("redstone_sniffer/redstone_inventions");

    public static boolean craftsAntennas(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(ANTENNA_CRAFTER_POWER).map(component::hasPower).orElse(false);
    }

    public static boolean canUse(PlayerEntity player) {
        return player.isCreative() || hasPower(player);
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        if (component == null) {
            return false;
        }
        for (Identifier power : POWERS) {
            if (PowerManager.getOptional(power).map(component::hasPower).orElse(false)) {
                return true;
            }
        }
        return false;
    }
}
