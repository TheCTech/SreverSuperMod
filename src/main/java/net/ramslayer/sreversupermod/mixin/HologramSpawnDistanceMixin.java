package net.ramslayer.sreversupermod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.SpawnHelper;
import net.ramslayer.sreversupermod.entity.hologram.HologramTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Natural spawning measures each spot against the closest player: mobs can't spawn within 24 blocks of one,
 * and most can't spawn further than 128. Holograms count as players for that distance.
 */
@Mixin(SpawnHelper.class)
public abstract class HologramSpawnDistanceMixin {
    @WrapOperation(method = "spawnEntitiesInChunk(Lnet/minecraft/entity/SpawnGroup;Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/world/chunk/Chunk;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/SpawnHelper$Checker;Lnet/minecraft/world/SpawnHelper$Runner;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ServerWorld;getClosestPlayer(DDDDZ)Lnet/minecraft/entity/player/PlayerEntity;"))
    private static PlayerEntity sreversupermod$hologramStandIn(ServerWorld world, double x, double y, double z, double maxDistance, boolean ignoreCreative, Operation<PlayerEntity> original) {
        PlayerEntity player = original.call(world, x, y, z, maxDistance, ignoreCreative);
        return player != null ? player : HologramTracker.standInPlayer(world);
    }

    @WrapOperation(method = "spawnEntitiesInChunk(Lnet/minecraft/entity/SpawnGroup;Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/world/chunk/Chunk;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/SpawnHelper$Checker;Lnet/minecraft/world/SpawnHelper$Runner;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;squaredDistanceTo(DDD)D"))
    private static double sreversupermod$hologramDistance(PlayerEntity player, double x, double y, double z, Operation<Double> original, @Local(argsOnly = true) ServerWorld world) {
        return HologramTracker.playerOrHologramDistance(world, player, original.call(player, x, y, z), x, y, z);
    }
}
