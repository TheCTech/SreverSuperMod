package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.PounceAtTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.Hand;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;

import java.util.function.Predicate;

// Wolf-like attack goals that only run while a tower controls the mob
public class TowerControlledGoals {
    private static boolean isControlled(MobEntity mob) {
        return mob instanceof TowerControllable controllable && controllable.sreversupermod$isControlled();
    }

    // The wolf leap at its target
    public static class Pounce extends PounceAtTargetGoal {
        private final MobEntity mob;

        public Pounce(MobEntity mob, float velocity) {
            super(mob, velocity);
            this.mob = mob;
        }

        @Override
        public boolean canStart() {
            return isControlled(mob) && super.canStart();
        }

        @Override
        public boolean shouldContinue() {
            return isControlled(mob) && super.shouldContinue();
        }
    }

    // Run at the target and bite it
    public static class Attack extends MeleeAttackGoal {
        private final MobEntity mob;

        public Attack(PathAwareEntity mob, double speed) {
            super(mob, speed, true);
            this.mob = mob;
        }

        @Override
        public boolean canStart() {
            return isControlled(mob) && super.canStart();
        }

        @Override
        public boolean shouldContinue() {
            return isControlled(mob) && super.shouldContinue();
        }

        // A bite on someone in a Tin Foil Hat only dents the hat
        @Override
        protected void attack(LivingEntity target) {
            if (canAttack(target)) {
                if (TinFoilHat.deflect(target)) {
                    resetCooldown();
                    mob.swingHand(Hand.MAIN_HAND);
                    return;
                }
                // The bite itself stays the mob's, only the kill goes to the tower's owner
                if (mob instanceof TowerControllable controllable) {
                    TowerKillCredit.give(target, controllable.sreversupermod$getKillCredit());
                }
            }
            super.attack(target);
        }
    }

    // Pick something to attack
    public static class FindTarget extends ActiveTargetGoal<LivingEntity> {
        public FindTarget(MobEntity mob, Predicate<LivingEntity> targetPredicate) {
            super(mob, LivingEntity.class, 10, true, false, targetPredicate);
        }

        @Override
        public boolean canStart() {
            return isControlled(mob) && super.canStart();
        }

        @Override
        public boolean shouldContinue() {
            return isControlled(mob) && super.shouldContinue();
        }
    }
}
