package net.ramslayer.sreversupermod.block.tower.power.grounding;

import net.fabricmc.fabric.api.entity.event.v1.EntityElytraEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

// A grounded player has their elytra on cooldown: the elytra won't open (or closes mid-flight) and non-creative
// flight (like the Architect's) is switched off until the cooldown runs out. Vanilla never puts the elytra on cooldown,
// so the cooldown itself is the grounded marker, and it shows on the elytra in the inventory
public class Grounding {
    public static void register() {
        // Checked on both sides every tick while gliding and when trying to open the elytra, the cooldown is synced to the client
        EntityElytraEvents.ALLOW.register(entity -> !(entity instanceof PlayerEntity player) || !isGrounded(player));
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (isGrounded(player)) {
                    stopFlying(player);
                }
            }
        });
    }

    public static boolean isGrounded(PlayerEntity player) {
        return player.getItemCooldownManager().isCoolingDown(Items.ELYTRA);
    }

    public static boolean isFlying(PlayerEntity player) {
        return player.isFallFlying() || (player.getAbilities().flying && !player.isCreative() && !player.isSpectator());
    }

    public static void ground(ServerWorld world, ServerPlayerEntity player, int cooldown) {
        player.getItemCooldownManager().set(Items.ELYTRA, cooldown);
        stopFlying(player);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getBodyY(0.5), player.getZ(), 20, 0.4, 0.6, 0.4, 0.2);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 1f, 1f);
    }

    private static void stopFlying(ServerPlayerEntity player) {
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player.getAbilities().flying && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().flying = false;
            player.sendAbilitiesUpdate();
        }
    }
}
