package net.ramslayer.sreversupermod.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.power.BombLanding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The Bomb, Heavy Landing: detects landings on the server, while the fall distance is still known
@Mixin(LivingEntity.class)
public class BombLandingMixin {
    @Inject(method = "fall", at = @At("HEAD"))
    private void bombLand(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (onGround && entity.fallDistance > 0.0F && entity instanceof ServerPlayerEntity player
                && entity.getWorld() instanceof ServerWorld world && BombLanding.hasPower(player)) {
            BombLanding.onLand(player, world, entity.fallDistance);
        }
    }
}
