package net.ramslayer.sreversupermod.entity.hologrammob;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import com.mojang.serialization.Codec;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.ramslayer.sreversupermod.SreverSuperMod;
import org.jetbrains.annotations.Nullable;

/**
 * Holographic mobs: any entity with the "hologram" command tag, e.g.
 * /summon zombie ~ ~ ~ {Tags:["hologram"]} or /tag @e[type=zombie] add hologram.
 * - Clients draw them a little see-through and a little blue (HologramMobRenderMixin).
 * - They drop nothing: no loot, no XP, no items while alive (HologramMobDropsMixin, HologramMobEntityMixin).
 * - They can't break or change blocks: everything they do while ticking sees mobGriefing as off
 *   (HologramMobTickMixin, HologramMobGriefingMixin), and so do projectiles they shot.
 * - Tower-made ones (the Projector Module) also fade after a while (FADES_AT, HologramMobTickMixin).
 * Command tags aren't sent to clients, so the server mirrors the tag into a synced attachment.
 * Not the Player Hologram entity (entity/hologram), that's its own thing.
 */
public class HologramMobs {
    public static final String TAG = "hologram";

    // Client-visible copy of the tag, not saved (the tag itself is saved with the entity)
    public static final AttachmentType<Boolean> SYNCED = AttachmentRegistry.create(
            SreverSuperMod.id("hologram_mob"),
            builder -> builder.syncWith(PacketCodecs.BOOL, AttachmentSyncPredicate.all()));

    // When a tower-made hologram fades (game time), saved with it
    public static final AttachmentType<Long> FADES_AT = AttachmentRegistry.createPersistent(
            SreverSuperMod.id("hologram_mob_fades_at"), Codec.LONG);

    // The Cartridge Module a tower-made hologram came from, so each card counts its own
    public static final AttachmentType<BlockPos> SOURCE = AttachmentRegistry.createPersistent(
            SreverSuperMod.id("hologram_mob_source"), BlockPos.CODEC);

    // The entity being ticked on the server right now, for the mobGriefing check
    private static final ThreadLocal<Entity> TICKING = new ThreadLocal<>();

    public static void register() {
        // Also loads the class so the attachment types are registered on both sides
        HologramEffects.register();
    }

    // Server side: whether the entity has the tag
    public static boolean isHologram(@Nullable Entity entity) {
        return entity != null && entity.getCommandTags().contains(TAG);
    }

    // Client side: whether the entity should look like a hologram
    public static boolean looksLikeHologram(Entity entity) {
        return entity.hasAttached(SYNCED);
    }

    // Server side: copies the tag into the synced attachment after it may have changed
    public static void syncTag(Entity entity) {
        if (entity.getWorld() == null || entity.getWorld().isClient) {
            return;
        }
        boolean tagged = isHologram(entity);
        if (tagged != entity.hasAttached(SYNCED)) {
            if (tagged) {
                entity.setAttached(SYNCED, true);
            } else {
                entity.removeAttached(SYNCED);
            }
        }
    }

    // Makes the entity a hologram that fades at the given game time
    public static void makeFading(Entity entity, long fadesAt, BlockPos source) {
        entity.setAttached(FADES_AT, fadesAt);
        entity.setAttached(SOURCE, source);
        entity.addCommandTag(TAG);
    }

    public static boolean isFading(Entity entity) {
        return entity.hasAttached(FADES_AT) && isHologram(entity);
    }

    public static boolean isFrom(Entity entity, BlockPos source) {
        return isFading(entity) && source.equals(entity.getAttached(SOURCE));
    }

    // Server side, before the entity ticks: removes it if its time is up, true if it did
    public static boolean fadeIfDue(ServerWorld world, Entity entity) {
        Long fadesAt = entity.getAttached(FADES_AT);
        if (fadesAt == null || world.getTime() < fadesAt || entity.isRemoved()) {
            return false;
        }
        HologramEffects.disappear(world, entity);
        entity.discard();
        return true;
    }

    // A hologram, or a projectile a hologram shot (ghast fireballs, wither skulls, blaze fire)
    public static boolean isHologramOrItsShot(@Nullable Entity entity) {
        if (isHologram(entity)) {
            return true;
        }
        return entity instanceof ProjectileEntity projectile && isHologram(projectile.getOwner());
    }

    public static void setTicking(@Nullable Entity entity) {
        TICKING.set(entity);
    }

    public static boolean tickingEntityCantGrief() {
        return isHologramOrItsShot(TICKING.get());
    }
}
