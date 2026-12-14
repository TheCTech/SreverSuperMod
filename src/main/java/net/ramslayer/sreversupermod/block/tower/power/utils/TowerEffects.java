package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.entity.hologram.HologramEntity;

import java.util.Comparator;
import java.util.List;

// Visual effects shared by tower powers
public class TowerEffects {
    private static final double BEAM_SPACING = 0.5;
    private static final int BEAM_MAX_POINTS = 64;

    public static Vec3d beamStart(TowerBaseBlockEntity base) {
        return base.getPos().toCenterPos().add(0, base.getHeight() + 0.5, 0);
    }

    public static Vec3d beamTarget(Entity entity) {
        return entity.getPos().add(0, entity.getHeight() / 2, 0);
    }

    public static void drawBeam(ServerWorld world, Vec3d from, Vec3d to, ParticleEffect particle) {
        Vec3d delta = to.subtract(from);
        int points = Math.min(BEAM_MAX_POINTS, Math.max(2, (int) Math.ceil(delta.length() / BEAM_SPACING)));
        for (int i = 0; i <= points; i++) {
            Vec3d point = from.add(delta.multiply((double) i / points));
            world.spawnParticles(particle, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
    }

    // Players (and holograms, which count as players) first, then the closest
    public static <T extends Entity> void sortForEffects(List<T> targets, Vec3d towerPos) {
        targets.sort(Comparator.<T>comparingInt(entity -> entity instanceof PlayerEntity || entity instanceof HologramEntity ? 0 : 1)
                .thenComparingDouble(entity -> entity.squaredDistanceTo(towerPos)));
    }
}
