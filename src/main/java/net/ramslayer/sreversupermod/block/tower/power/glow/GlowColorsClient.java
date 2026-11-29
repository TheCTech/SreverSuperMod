package net.ramslayer.sreversupermod.block.tower.power.glow;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class GlowColorsClient {
    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(GlowColorPayload.ID, (payload, context) -> {
            if (context.client().world != null) {
                GlowColors.set(payload.entityId(), payload.color(), context.client().world.getTime() + payload.duration());
            }
        });
        // Entity ids are per world
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> GlowColors.clear());
    }
}
