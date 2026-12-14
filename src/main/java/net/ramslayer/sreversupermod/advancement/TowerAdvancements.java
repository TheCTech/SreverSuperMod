package net.ramslayer.sreversupermod.advancement;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.power.HealingPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.block.tower.TowerSegmentBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.AntennaBlock;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

// Conspiracy Theorist tower advancements (data/sreversupermod/advancement/origins/conspiracy_theorist/)
public class TowerAdvancements {
    private static int maxRange = -1;

    // Called at startup so the saved Altruist total is registered before any player loads
    public static void register() {
    }

    // Be My Human Eiffel Tower...: placed a tower base
    public static void onPlaced(ServerPlayerEntity player) {
        OriginAdvancements.grant(player, "conspiracy_theorist/tower");
    }

    // ...Give Me Give Me 5G Power: the owner's tower is as tall and reaches as far as a tower can, Top Antenna included
    public static void onScan(ServerWorld world, @Nullable UUID owner, int height, int range, boolean hasTopAntenna) {
        if (owner == null || height < TowerSegmentBlock.MAX_SEGMENTS || range < maxRange() || !hasTopAntenna) {
            return;
        }
        ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(owner);
        if (player != null) {
            OriginAdvancements.grant(player, "conspiracy_theorist/max_tower");
        }
    }

    // ICBM: the owner's tower killed something at least this far from its base (horizontally)
    public static final double ICBM_DISTANCE = 120;

    public static void onTowerKill(ServerWorld world, TowerBaseBlockEntity base, LivingEntity killed) {
        BlockPos pos = base.getPos();
        double dx = killed.getX() - (pos.getX() + 0.5);
        double dz = killed.getZ() - (pos.getZ() + 0.5);
        if (dx * dx + dz * dz >= ICBM_DISTANCE * ICBM_DISTANCE) {
            grantOwner(world, base, "conspiracy_theorist/icbm");
        }
    }

    // What a Zibzab on Your Szirt: the owner's tower made a player glow green
    public static void onGlowGreen(ServerWorld world, TowerBaseBlockEntity base) {
        grantOwner(world, base, "conspiracy_theorist/glow_green");
    }

    // Red Sun in the Sky: the owner's tower made a ghast glow red
    public static void onGhastRed(ServerWorld world, TowerBaseBlockEntity base) {
        grantOwner(world, base, "conspiracy_theorist/red_sun");
    }

    // Icarus: the owner's grounding module made a flying player fall
    public static void onGrounded(ServerWorld world, TowerBaseBlockEntity base) {
        grantOwner(world, base, "conspiracy_theorist/grounding_module");
    }

    // Great Quantities of Lightnings at the Same Time: one lightning volley struck this many entities,
    // the most a Sophisticated Lightning Module can hit at once
    public static final int LIGHTNING_VOLLEY = 8;

    public static void onLightningVolley(ServerWorld world, TowerBaseBlockEntity base, int struck) {
        if (struck >= LIGHTNING_VOLLEY) {
            grantOwner(world, base, "conspiracy_theorist/lightning_volley");
        }
    }

    // Altruist: health the owner's towers healed on other players, over all time
    public static final float ALTRUIST_HEALTH = 1000;
    public static final AttachmentType<Float> HEALED_OTHERS = AttachmentRegistry.createPersistent(
            SreverSuperMod.id("tower_healed_others"), Codec.FLOAT);

    public static void onHeal(ServerWorld world, TowerBaseBlockEntity base, LivingEntity target, float healed) {
        UUID owner = base.getOwner();
        if (healed <= 0 || owner == null || !(target instanceof PlayerEntity) || target.getUuid().equals(owner)) {
            return;
        }
        ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(owner);
        if (player == null) {
            return;
        }
        float total = player.getAttachedOrElse(HEALED_OTHERS, 0f) + healed;
        player.setAttached(HEALED_OTHERS, total);
        if (total >= ALTRUIST_HEALTH) {
            OriginAdvancements.grant(player, "conspiracy_theorist/altruist");
        }
    }

    // Big Trobul, Huge Mes: damage the owner's towers dealt, over all time
    public static final float BIG_TROBUL_DAMAGE = 10000;
    public static final AttachmentType<Float> DAMAGE_DEALT = AttachmentRegistry.createPersistent(
            SreverSuperMod.id("tower_damage_dealt"), Codec.FLOAT);

    public static void onHarm(ServerWorld world, TowerBaseBlockEntity base, float dealt) {
        UUID owner = base.getOwner();
        ServerPlayerEntity player = owner == null || dealt <= 0 ? null : world.getServer().getPlayerManager().getPlayer(owner);
        if (player == null) {
            return;
        }
        float total = player.getAttachedOrElse(DAMAGE_DEALT, 0f) + dealt;
        player.setAttached(DAMAGE_DEALT, total);
        if (total >= BIG_TROBUL_DAMAGE) {
            OriginAdvancements.grant(player, "conspiracy_theorist/big_trobul");
        }
    }

    // Egoist: a healing power set to target only the owner (by name)
    public static void onFilterSet(@Nullable World world, TowerBaseBlockEntity base, Identifier power, TowerTargetFilter filter) {
        if (!(world instanceof ServerWorld serverWorld) || !(TowerPowers.get(power) instanceof HealingPower)) {
            return;
        }
        UUID owner = base.getOwner();
        ServerPlayerEntity player = owner == null ? null : serverWorld.getServer().getPlayerManager().getPlayer(owner);
        if (player == null) {
            return;
        }
        String self = "@" + player.getGameProfile().getName();
        boolean onlySelf = false;
        for (String entry : filter.entries()) {
            if (entry.startsWith("!")) {
                continue;
            }
            if (!entry.equalsIgnoreCase(self)) {
                return;
            }
            onlySelf = true;
        }
        if (onlySelf) {
            OriginAdvancements.grant(player, "conspiracy_theorist/egoist");
        }
    }

    private static void grantOwner(ServerWorld world, TowerBaseBlockEntity base, String path) {
        UUID owner = base.getOwner();
        ServerPlayerEntity player = owner == null ? null : world.getServer().getPlayerManager().getPlayer(owner);
        if (player != null) {
            OriginAdvancements.grant(player, path);
        }
    }

    // The most range a tower can get: every kind of antenna, as many as a tower allows
    private static int maxRange() {
        if (maxRange < 0) {
            int total = 0;
            for (Block block : Registries.BLOCK) {
                if (block instanceof AntennaBlock antenna) {
                    total += antenna.getRangeBonus() * antenna.getMaxPerTower();
                }
            }
            maxRange = total;
        }
        return maxRange;
    }
}
