package net.ramslayer.sreversupermod.entity.hologrammob;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.item.datacard.HologramTier;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/**
 * The hologram "boot up" effect, in blue particles: a tiny cross, the cross stretching into a line
 * as tall as the mob, then a thick column of lines the mob's size, and then the mob is there.
 * Holograms appear with it, and disappear with it backwards (dying, fading, teleporting away).
 * Stronger mobs take longer (HologramTier.effectTicks): 0.6s for common ones up to 5s for bosses.
 */
public class HologramEffects {
    private static final double STEP = 0.12;
    private static final double CROSS_SIZE = 0.15;
    private static final DustParticleEffect BLUE = new DustParticleEffect(new Vector3f(0.25F, 0.65F, 1.0F), 0.7F);

    private static final class Effect {
        final ServerWorld world;
        final Vec3d bottom;
        final double width;
        final double height;
        final boolean appearing;
        final int duration;
        @Nullable
        final Runnable onDone;
        // The entity that shows up at the end, for appearing effects
        @Nullable
        final Entity entity;
        int age;

        Effect(ServerWorld world, Vec3d bottom, double width, double height, boolean appearing, int duration,
               @Nullable Runnable onDone, @Nullable Entity entity) {
            this.world = world;
            this.bottom = bottom;
            this.width = width;
            this.height = height;
            this.appearing = appearing;
            this.duration = Math.max(3, duration);
            this.onDone = onDone;
            this.entity = entity;
        }
    }

    private static final List<Effect> ACTIVE = new ArrayList<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> tick());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
        // Holograms don't fall over and poof, they switch off
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (HologramMobs.isHologram(entity) && entity.getWorld() instanceof ServerWorld world) {
                disappear(world, entity);
                entity.discard();
            }
        });
    }

    // Plays the effect for the entity at the spot, then runs onDone (e.g. spawns the mob)
    public static void appear(ServerWorld world, Vec3d bottom, Entity entity, @Nullable Runnable onDone) {
        world.playSound(null, bottom.x, bottom.y, bottom.z, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 0.5F, 1.8F);
        ACTIVE.add(new Effect(world, bottom, entity.getWidth(), entity.getHeight(), true,
                HologramTier.effectTicks(entity.getType()), onDone, entity));
    }

    // Plays the effect backwards where the entity is (remove the entity yourself)
    public static void disappear(ServerWorld world, Entity entity) {
        world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 0.5F, 1.8F);
        ACTIVE.add(new Effect(world, entity.getPos(), entity.getWidth(), entity.getHeight(), false,
                HologramTier.effectTicks(entity.getType()), null, null));
    }

    // Whether a hologram matching the test is on its way in (not in the world until its effect is done)
    public static boolean anyAppearing(Predicate<Entity> test) {
        for (Effect effect : ACTIVE) {
            if (effect.appearing && effect.entity != null && test.test(effect.entity)) {
                return true;
            }
        }
        return false;
    }

    private static void tick() {
        if (ACTIVE.isEmpty()) {
            return;
        }
        List<Runnable> done = new ArrayList<>();
        Iterator<Effect> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            Effect effect = iterator.next();
            draw(effect, effect.appearing ? effect.age : effect.duration - 1 - effect.age);
            if (++effect.age >= effect.duration) {
                iterator.remove();
                if (effect.onDone != null) {
                    done.add(effect.onDone);
                }
            }
        }
        // After the loop, a callback may start a new effect
        done.forEach(Runnable::run);
    }

    // step 0 is the tiny cross, duration - 1 the full column, a third of the time for each stage
    private static void draw(Effect effect, int step) {
        int phase = effect.duration / 3;
        double centerY = effect.bottom.y + effect.height / 2;
        double halfHeight = effect.height / 2;
        double halfWidth = Math.max(effect.width / 2, 0.2);
        if (step < phase) {
            // A tiny cross
            line(effect, 0, 0, centerY - CROSS_SIZE, centerY + CROSS_SIZE);
            bar(effect, centerY, CROSS_SIZE);
        } else if (step < 2 * phase) {
            // The cross stretches up and down into a line as tall as the mob
            double progress = (step - phase + 1) / (double) phase;
            double half = CROSS_SIZE + progress * (halfHeight - CROSS_SIZE);
            line(effect, 0, 0, centerY - half, centerY + half);
            bar(effect, centerY, CROSS_SIZE + progress * (halfWidth - CROSS_SIZE));
        } else {
            // More and more lines until it's a column the mob's size
            // Up to 8 lines by the end, however long the stage is
            double progress = (step - 2 * phase + 1) / (double) (effect.duration - 2 * phase);
            int lines = 2 + (int) Math.round(progress * 6);
            line(effect, 0, 0, effect.bottom.y, effect.bottom.y + effect.height);
            for (int i = 0; i < lines; i++) {
                double dx = (effect.world.getRandom().nextDouble() * 2 - 1) * halfWidth;
                double dz = (effect.world.getRandom().nextDouble() * 2 - 1) * halfWidth;
                line(effect, dx, dz, effect.bottom.y, effect.bottom.y + effect.height);
            }
            bar(effect, centerY, halfWidth + 0.1);
        }
    }

    // A vertical line of particles
    private static void line(Effect effect, double dx, double dz, double fromY, double toY) {
        for (double y = fromY; y <= toY + 1e-6; y += STEP) {
            effect.world.spawnParticles(BLUE, effect.bottom.x + dx, y, effect.bottom.z + dz, 1, 0, 0, 0, 0);
        }
    }

    // The horizontal bar of the cross
    private static void bar(Effect effect, double y, double half) {
        for (double dx = -half; dx <= half + 1e-6; dx += STEP) {
            effect.world.spawnParticles(BLUE, effect.bottom.x + dx, y, effect.bottom.z, 1, 0, 0, 0, 0);
        }
    }
}
