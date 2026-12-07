package net.ramslayer.sreversupermod.mixin;

import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.ramslayer.sreversupermod.entity.hologram.HologramTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Mobs only spawn in chunks within 128 blocks of a player: holograms count as players here
@Mixin(ServerChunkLoadingManager.class)
public abstract class HologramChunkTickMixin {
    @Shadow @Final ServerWorld world;

    @Shadow
    public abstract net.minecraft.server.world.ChunkTicketManager getTicketManager();

    @Inject(method = "shouldTick", at = @At("RETURN"), cancellable = true)
    private void sreversupermod$hologramTicksChunk(ChunkPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && this.getTicketManager().shouldTickEntities(pos.toLong()) && HologramTracker.isNearChunk(this.world, pos)) {
            cir.setReturnValue(true);
        }
    }
}
