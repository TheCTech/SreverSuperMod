package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.effect.ModEffects;

// The Bomb, Devour: right-click a weak mob (or a weak player) with an empty hand to eat it whole
public class BombDevour {
    public static final Identifier POWER = SreverSuperMod.id("bomb/devour");
    // Mobs below this much health (3 = 1.5 hearts) can be eaten
    public static final float MAX_HEALTH_TO_EAT = 3.0F;
    // Each Appetite level adds this much (1 = half a heart), eating a mob gives one more level for 15 seconds
    public static final float HEALTH_PER_APPETITE_LEVEL = 1.0F;
    public static final int APPETITE_DURATION = 15 * 20;
    // Appetite stops stacking here (255 is the highest amplifier vanilla allows, shown as level 256).
    // At this level every boss can be eaten, whatever its health
    public static final int MAX_APPETITE_AMPLIFIER = 255;
    // Players use the same limit (Appetite included), but it never goes above this (6 = 3 hearts)
    public static final float MAX_PLAYER_HEALTH_TO_EAT = 6.0F;
    // Food gained is the mob's max health / this, between MIN and MAX food points
    public static final float HEALTH_PER_FOOD = 4.0F;
    public static final int MIN_FOOD = 2;
    public static final int MAX_FOOD = 10;
    public static final float SATURATION_MODIFIER = 0.6F;

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, clicked, hitResult) -> {
            Entity entity = resolveTarget(clicked);
            if (hand != Hand.MAIN_HAND || !player.getMainHandStack().isEmpty() || player.isSpectator()
                    || !hasPower(player) || !canDevour(player, entity)) {
                return ActionResult.PASS;
            }
            if (world instanceof ServerWorld serverWorld) {
                devour(player, (LivingEntity) entity, serverWorld);
            }
            return ActionResult.SUCCESS;
        });
    }

    // Clicking the Ender Dragon hits one of its body parts, so eat the dragon itself
    public static Entity resolveTarget(Entity entity) {
        return entity instanceof EnderDragonPart part ? part.owner : entity;
    }

    public static boolean hasPower(Entity entity) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    // Used on both sides, the client uses it for the crosshair icon and the particles
    public static boolean canDevour(PlayerEntity eater, Entity entity) {
        if (!isEdibleKind(eater, entity)) {
            return false;
        }
        LivingEntity target = (LivingEntity) entity;
        return target.getHealth() < maxHealthToEat(eater, target);
    }

    // Everything except the health check: mobs she could eat once they're weak enough
    public static boolean isEdibleKind(PlayerEntity eater, Entity entity) {
        return entity instanceof LivingEntity target
                && target != eater
                && !(target instanceof PlayerEntity player && (player.isCreative() || player.isSpectator()))
                && !(target instanceof ArmorStandEntity)
                && target.isAlive()
                && !(target instanceof TameableEntity tameable && tameable.isTamed() && eater.getUuid().equals(tameable.getOwnerUuid()));
    }

    public static float maxHealthToEat(PlayerEntity eater, LivingEntity target) {
        StatusEffectInstance appetite = eater.getStatusEffect(ModEffects.APPETITE);
        if (appetite != null && appetite.getAmplifier() >= MAX_APPETITE_AMPLIFIER && target.getType().isIn(ConventionalEntityTypeTags.BOSSES)) {
            return Float.POSITIVE_INFINITY;
        }
        float limit = MAX_HEALTH_TO_EAT + (appetite == null ? 0 : (appetite.getAmplifier() + 1) * HEALTH_PER_APPETITE_LEVEL);
        return target instanceof PlayerEntity ? Math.min(limit, MAX_PLAYER_HEALTH_TO_EAT) : limit;
    }

    private static void devour(PlayerEntity player, LivingEntity target, ServerWorld world) {
        // Silent so it doesn't make its hurt or death sound, only the burp plays
        boolean wasSilent = target.isSilent();
        target.setSilent(true);
        target.damage(player.getDamageSources().playerAttack(player), Float.MAX_VALUE);
        if (target.isAlive()) {
            target.setSilent(wasSilent);
            return;
        }
        int food = MathHelper.clamp(Math.round(target.getMaxHealth() / HEALTH_PER_FOOD), MIN_FOOD, MAX_FOOD);
        player.getHungerManager().add(food, SATURATION_MODIFIER);

        // Stacks: one level higher than before, and the timer starts over
        StatusEffectInstance appetite = player.getStatusEffect(ModEffects.APPETITE);
        int level = appetite == null ? 0 : Math.min(appetite.getAmplifier() + 1, MAX_APPETITE_AMPLIFIER);
        player.removeStatusEffect(ModEffects.APPETITE);
        player.addStatusEffect(new StatusEffectInstance(ModEffects.APPETITE, APPETITE_DURATION, level));
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.PLAYERS, 0.7F, 0.9F);
        if (player instanceof ServerPlayerEntity serverPlayer) {
            BombAdvancements.onDevour(serverPlayer, target, level);
        }
    }
}
