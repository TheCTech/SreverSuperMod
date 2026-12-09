package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;

// The Bomb, Devour: a small drumstick next to the crosshair when looking at a mob weak enough to eat,
// and red particles on every edible mob nearby (only the bomb sees both)
public class BombDevourClient {
    private static final Identifier CROSSHAIR_ICON = Identifier.ofVanilla("hud/food_full");
    public static final double PARTICLE_RANGE = 32.0;
    public static final int PARTICLE_INTERVAL = 5;
    private static final DustParticleEffect PARTICLE = new DustParticleEffect(new Vector3f(0.8F, 0.15F, 0.15F), 1.0F);
    private static final Random RANDOM = Random.create();

    public static void register() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden || client.targetedEntity == null) {
                return;
            }
            Entity looked = BombDevour.resolveTarget(client.targetedEntity);
            if (!BombDevour.hasPower(client.player) || !BombDevour.isEdibleKind(client.player, looked)) {
                return;
            }
            LivingEntity target = (LivingEntity) looked;
            boolean edible = BombDevour.canDevour(client.player, target);
            int x = context.getScaledWindowWidth() / 2 + 6;
            int y = context.getScaledWindowHeight() / 2 + 2;
            if (edible) {
                context.drawGuiTexture(CROSSHAIR_ICON, x, y, 9, 9);
            }
            // Mob health / the most health she can eat, in hearts
            String text = hearts(target.getHealth()) + " / " + hearts(BombDevour.maxHealthToEat(client.player, target)) + " \u2764";
            context.drawTextWithShadow(client.textRenderer, text, x + (edible ? 11 : 0), y + 1, edible ? 0xFF5555 : 0xAAAAAA);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null || client.isPaused()
                    || client.world.getTime() % PARTICLE_INTERVAL != 0 || !BombDevour.hasPower(client.player)) {
                return;
            }
            Box area = client.player.getBoundingBox().expand(PARTICLE_RANGE);
            for (LivingEntity target : client.world.getEntitiesByClass(LivingEntity.class, area,
                    target -> BombDevour.canDevour(client.player, target)
                            && client.player.squaredDistanceTo(target) <= PARTICLE_RANGE * PARTICLE_RANGE)) {
                for (int i = 0; i < 2; i++) {
                    client.world.addParticle(PARTICLE, target.getParticleX(0.6), target.getRandomBodyY(), target.getParticleZ(0.6),
                            0.0, 0.02 + RANDOM.nextDouble() * 0.02, 0.0);
                }
            }
        });
    }

    private static String hearts(float health) {
        if (health == Float.POSITIVE_INFINITY) {
            return "\u221E"; // Max Appetite on a boss: anything goes
        }
        float value = health / 2.0F;
        return value == Math.floor(value) ? String.valueOf((int) value) : String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
