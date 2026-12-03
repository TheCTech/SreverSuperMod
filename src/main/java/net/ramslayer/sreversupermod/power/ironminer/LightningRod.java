package net.ramslayer.sreversupermod.power.ironminer;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Iron Minor drawback: all that iron attracts lightning. During a thunderstorm, out in the rain, he gets struck about
// once every 40 seconds on average.
public class LightningRod {
    public static final Identifier POWER = SreverSuperMod.id("iron_miner/lightning_rod");
    private static final int INTERVAL = 20;
    private static final int CHANCE = 40;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % INTERVAL != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                ServerWorld world = player.getServerWorld();
                if (player.isSpectator() || player.isCreative() || !world.isThundering()) {
                    continue;
                }
                BlockPos pos = player.getBlockPos();
                if (!world.hasRain(pos.up()) || world.random.nextInt(CHANCE) != 0 || !hasPower(player)) {
                    continue;
                }
                LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world);
                if (lightning != null) {
                    lightning.refreshPositionAfterTeleport(player.getX(), player.getY(), player.getZ());
                    world.spawnEntity(lightning);
                }
            }
        });
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
