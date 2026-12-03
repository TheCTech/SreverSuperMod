package net.ramslayer.sreversupermod.power.ironminer;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.effect.ModEffects;

// Iron Minor drawback: he fell and hurt his back. With more than 3/4 of his 36 inventory slots (hotbar included,
// armor and offhand not) taken he gets Overburdened, which doubles all damage he takes (LivingEntityOverburdenedMixin).
public class BadBack {
    public static final Identifier POWER = SreverSuperMod.id("iron_miner/bad_back");
    private static final int INTERVAL = 10;
    private static final int DURATION = 30;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % INTERVAL != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.isSpectator() || player.isCreative() || !hasPower(player)) {
                    continue;
                }
                if (isOverloaded(player.getInventory())) {
                    player.addStatusEffect(new StatusEffectInstance(ModEffects.OVERBURDENED, DURATION, 0, false, false, true));
                }
            }
        });
    }

    public static boolean isOverloaded(PlayerInventory inventory) {
        int used = 0;
        for (int slot = 0; slot < inventory.main.size(); slot++) {
            if (!inventory.main.get(slot).isEmpty()) {
                used++;
            }
        }
        return used * 4 > inventory.main.size() * 3;
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
