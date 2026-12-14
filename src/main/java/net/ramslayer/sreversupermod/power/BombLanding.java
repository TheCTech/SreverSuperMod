package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldEvents;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

// The Bomb, Heavy Landing: landings thud and shake the screens of nearby players, harder the further she fell, and big ones smash like a mace
public class BombLanding {
    public static final Identifier POWER = SreverSuperMod.id("bomb/heavy_landing");
    // Falls shorter than this (blocks) do nothing, so normal jumps don't shake
    public static final float MIN_FALL = 2.0F;
    // Fall distance (blocks) that gives the strongest landing
    public static final float MAX_SHAKE_FALL = 48.0F;
    // Strength of the strongest landing, a 12 block fall gives 1
    public static final float MAX_STRENGTH = 8.0F;
    // Curve of strength over fall distance, 1.5 makes a 12 block fall land at 1 (an eighth of the max)
    public static final float STRENGTH_CURVE = 1.5F;
    public static final float MIN_STRENGTH = 0.1F;
    // Furthest anyone can hear the thud or feel the shake, in blocks
    public static final float MAX_RANGE = 50.0F;
    // Ground smash, a small mace-like attack on landings from at least this high (blocks)
    public static final float SMASH_MIN_FALL = 5.0F;
    public static final double SMASH_RADIUS = 3.5;
    // Damage is MIN at the minimum fall, + PER_BLOCK for each block further, up to MAX (at 21 blocks)
    public static final float SMASH_MIN_DAMAGE = 2.0F;
    public static final float SMASH_DAMAGE_PER_BLOCK = 0.25F;
    public static final float SMASH_MAX_DAMAGE = 6.0F;
    // Advancements: Strike! (hit this many mobs with one smash), Aftershock (shake a player this far away, in blocks)
    public static final int STRIKE_TARGETS = 10;
    public static final double AFTERSHOCK_DISTANCE = 40.0;

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ShakePayload.ID, ShakePayload.CODEC);
    }

    public static boolean hasPower(Entity entity) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    public static void onLand(ServerPlayerEntity bomb, ServerWorld world, float fallDistance) {
        if (fallDistance < MIN_FALL) {
            return;
        }
        float progress = MathHelper.clamp(fallDistance / MAX_SHAKE_FALL, 0.0F, 1.0F);
        float strength = Math.max(MIN_STRENGTH, MAX_STRENGTH * (float) Math.pow(progress, STRENGTH_CURVE));
        // Sounds are heard up to 16 blocks per 1 volume (at least 16) and fade linearly,
        // the shake uses the same range and fades the same way
        float volume = Math.min(0.3F + strength * 0.5F, MAX_RANGE / 16.0F);
        double range = 16.0 * Math.max(volume, 1.0F);

        world.playSound(null, bomb.getX(), bomb.getY(), bomb.getZ(),
                strength >= 1.0F ? SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY : SoundEvents.ITEM_MACE_SMASH_GROUND,
                SoundCategory.PLAYERS, volume, Math.max(0.5F, 1.1F - strength * 0.15F));

        for (ServerPlayerEntity player : world.getPlayers()) {
            double distance = player.distanceTo(bomb);
            if (distance > range) {
                continue;
            }
            float falloff = (float) (1.0 - distance / range);
            ServerPlayNetworking.send(player, new ShakePayload(strength * falloff));
            if (player != bomb && distance >= AFTERSHOCK_DISTANCE) {
                OriginAdvancements.grant(bomb, "bomb/aftershock");
            }
        }

        if (fallDistance >= SMASH_MIN_FALL) {
            smash(bomb, world, fallDistance);
        }
        if (fallDistance >= MAX_SHAKE_FALL) {
            OriginAdvancements.grant(bomb, "bomb/richter_10");
        }
    }

    private static void smash(ServerPlayerEntity bomb, ServerWorld world, float fallDistance) {
        world.syncWorldEvent(WorldEvents.SMASH_ATTACK, bomb.getSteppingPos(), 750);
        float damage = Math.min(SMASH_MIN_DAMAGE + (fallDistance - SMASH_MIN_FALL) * SMASH_DAMAGE_PER_BLOCK, SMASH_MAX_DAMAGE);
        DamageSource source = bomb.getDamageSources().playerAttack(bomb);

        Box area = bomb.getBoundingBox().expand(SMASH_RADIUS);
        int hits = 0;
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, target -> canSmash(bomb, target))) {
            Vec3d offset = target.getPos().subtract(bomb.getPos());
            double distance = offset.length();
            if (distance > SMASH_RADIUS) {
                continue;
            }
            if (target.damage(source, damage) && !(target instanceof PlayerEntity)) {
                hits++;
            }
            if (target.getType() == EntityType.CHICKEN && target.isDead()) {
                OriginAdvancements.grant(bomb, "bomb/chickent");
            }

            // Same knockback as a mace smash: stronger the closer they are, straight up plus away from her
            double knockback = (SMASH_RADIUS - distance) * 0.7
                    * (1.0 - target.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE));
            if (knockback > 0.0) {
                Vec3d push = offset.horizontalLength() > 1.0E-4 ? new Vec3d(offset.x, 0.0, offset.z).normalize().multiply(knockback) : Vec3d.ZERO;
                target.addVelocity(push.x, 0.5, push.z);
                if (target instanceof ServerPlayerEntity player) {
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
        }
        if (hits >= STRIKE_TARGETS) {
            OriginAdvancements.grant(bomb, "bomb/strike");
        }
    }

    private static boolean canSmash(ServerPlayerEntity bomb, LivingEntity target) {
        return target != bomb
                && !target.isSpectator()
                && !bomb.isTeammate(target)
                && !(target instanceof TameableEntity tameable && tameable.isTamed() && bomb.getUuid().equals(tameable.getOwnerUuid()))
                && !(target instanceof ArmorStandEntity stand && stand.isMarker());
    }

    public record ShakePayload(float strength) implements CustomPayload {
        public static final Id<ShakePayload> ID = new Id<>(SreverSuperMod.id("bomb_landing_shake"));
        public static final PacketCodec<RegistryByteBuf, ShakePayload> CODEC = PacketCodec.tuple(
                PacketCodecs.FLOAT, ShakePayload::strength,
                ShakePayload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}
