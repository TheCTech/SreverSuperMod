package net.ramslayer.sreversupermod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.world.ChunkTicketManager;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.entity.hologram.HologramEntity;
import net.ramslayer.sreversupermod.entity.hologram.HologramTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The world's mob cap grows with the number of chunks around players (289 for one player on their own).
 * A hologram away from every player adds its own 289, so mobs around it don't eat into the players' cap,
 * and it still gets spawns when its owner is in another dimension.
 */
@Mixin(ServerChunkManager.class)
public abstract class HologramSpawnChunkCountMixin {
    @Shadow @Final ServerWorld world;
    @Shadow @Final private ChunkTicketManager ticketManager;

    @ModifyExpressionValue(method = "tickChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ChunkTicketManager;getTickedChunkCount()I"))
    private int sreversupermod$countHologramChunks(int count) {
        for (HologramEntity hologram : HologramTracker.getHolograms(this.world)) {
            if (hologram.isAlive() && !this.ticketManager.shouldTick(hologram.getChunkPos().toLong())) {
                count += 289;
            }
        }
        return count;
    }
}
