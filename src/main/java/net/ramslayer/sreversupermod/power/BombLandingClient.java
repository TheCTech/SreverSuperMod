package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.math.random.Random;

// The Bomb, Heavy Landing: the screen shake itself, applied to the camera by BombCameraShakeMixin
public class BombLandingClient {
    // Shake in degrees of camera rotation per 1 strength (a 12 block fall), up to 8x that at the max
    private static final float MAX_ANGLE = 6.0F;
    private static final float DECAY_PER_TICK = 0.8F;
    private static final Random RANDOM = Random.create();

    private static float shake = 0.0F;

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BombLanding.ShakePayload.ID,
                (payload, context) -> shake = Math.max(shake, payload.strength()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            shake *= DECAY_PER_TICK;
            if (shake < 0.01F) {
                shake = 0.0F;
            }
        });
    }

    public static float yawOffset() {
        return shake <= 0.0F ? 0.0F : (RANDOM.nextFloat() * 2.0F - 1.0F) * shake * MAX_ANGLE;
    }

    public static float pitchOffset() {
        return shake <= 0.0F ? 0.0F : (RANDOM.nextFloat() * 2.0F - 1.0F) * shake * MAX_ANGLE;
    }
}
