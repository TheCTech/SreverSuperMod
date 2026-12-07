package net.ramslayer.sreversupermod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.entity.hologram.HologramTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Mobs despawn by their distance to the closest player (instantly past 128 blocks, slowly past 32): holograms count as players
@Mixin(MobEntity.class)
public abstract class HologramDespawnMixin {
    @WrapOperation(method = "checkDespawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getClosestPlayer(Lnet/minecraft/entity/Entity;D)Lnet/minecraft/entity/player/PlayerEntity;"))
    private PlayerEntity sreversupermod$hologramStandIn(World world, Entity entity, double maxDistance, Operation<PlayerEntity> original) {
        PlayerEntity player = original.call(world, entity, maxDistance);
        return player == null && world instanceof ServerWorld serverWorld ? HologramTracker.standInPlayer(serverWorld) : player;
    }

    @WrapOperation(method = "checkDespawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;squaredDistanceTo(Lnet/minecraft/entity/Entity;)D"))
    private double sreversupermod$hologramDistance(Entity player, Entity mob, Operation<Double> original) {
        double distance = original.call(player, mob);
        if (mob.getWorld() instanceof ServerWorld world && player instanceof PlayerEntity playerEntity) {
            return HologramTracker.playerOrHologramDistance(world, playerEntity, distance, mob.getX(), mob.getY(), mob.getZ());
        }
        return distance;
    }
}
