package net.ramslayer.sreversupermod.mixin;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;
import net.ramslayer.sreversupermod.power.LoudNoises;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerWorld.class)
public class LoudGameEventMixin {

    @Inject(method = "emitGameEvent", at = @At("HEAD"))
    private void onLoudGameEvent(RegistryEntry<GameEvent> event, Vec3d emitterPos, GameEvent.Emitter emitter, CallbackInfo ci) {
        LoudNoises.onGameEvent((ServerWorld) (Object) this, event, emitterPos);
    }
}