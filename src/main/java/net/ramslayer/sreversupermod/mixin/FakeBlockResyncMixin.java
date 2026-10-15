package net.ramslayer.sreversupermod.mixin;

import net.minecraft.network.PacketCallbacks;
import net.minecraft.network.packet.Packet;
import net.minecraft.server.network.ServerCommonNetworkHandler;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.ramslayer.sreversupermod.power.FakeDiamonds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonNetworkHandler.class)
public class FakeBlockResyncMixin {

    @Inject(method = "send", at = @At("TAIL"))
    private void afterSend(Packet<?> packet, PacketCallbacks callbacks, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayNetworkHandler handler && handler.player != null) {
            FakeDiamonds.onPacketSent(handler.player, packet);
        }
    }
}
