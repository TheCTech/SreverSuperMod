package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.SpawnGroup;
import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.SpawnDensityCapper;
import net.ramslayer.sreversupermod.entity.hologram.HologramTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Each player has their own mob cap for the chunks around them, and a chunk with no player near it gets no spawns.
 * A chunk only a hologram is near spawns mobs as long as the world's mob cap isn't full.
 */
@Mixin(SpawnDensityCapper.class)
public abstract class HologramMobCapMixin {
    @Shadow @Final private ServerChunkLoadingManager chunkLoadingManager;

    @Inject(method = "canSpawn", at = @At("RETURN"), cancellable = true)
    private void sreversupermod$hologramMobCap(SpawnGroup spawnGroup, ChunkPos chunkPos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && this.chunkLoadingManager.getPlayersWatchingChunk(chunkPos).isEmpty()
                && HologramTracker.isNearChunk(((ServerChunkLoadingManagerAccessor) this.chunkLoadingManager).sreversupermod$getWorld(), chunkPos)) {
            cir.setReturnValue(true);
        }
    }
}
