package net.ramslayer.sreversupermod.block.tower.power.glow;

import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Client side glow colors the towers sent, by entity id, used by GlowColorMixin while they last
public class GlowColors {
    private record Glow(int color, long until) {
    }

    private static final Map<Integer, Glow> GLOWS = new ConcurrentHashMap<>();

    public static void set(int entityId, int color, long until) {
        GLOWS.put(entityId, new Glow(color, until));
    }

    @Nullable
    public static Integer get(Entity entity) {
        Glow glow = GLOWS.get(entity.getId());
        if (glow == null) {
            return null;
        }
        if (entity.getWorld().getTime() >= glow.until()) {
            GLOWS.remove(entity.getId());
            return null;
        }
        return glow.color();
    }

    public static void clear() {
        GLOWS.clear();
    }
}
