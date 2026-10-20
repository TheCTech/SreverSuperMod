package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerControllable;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerControlledGoals;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PigEntity.class)
public abstract class PigControlMixin extends AnimalEntity implements TowerControllable {
    @Unique
    private long sreversupermod$controlledUntil;
    @Unique
    private TowerTargetFilter sreversupermod$targetFilter = TowerTargetFilter.EMPTY;

    protected PigControlMixin(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    public void sreversupermod$setControlledUntil(long time) {
        sreversupermod$controlledUntil = time;
    }

    @Override
    public boolean sreversupermod$isControlled() {
        return getWorld().getTime() < sreversupermod$controlledUntil;
    }

    @Override
    public void sreversupermod$setTargetFilter(TowerTargetFilter filter) {
        sreversupermod$targetFilter = filter;
    }

    // Pigs controlled by a tower attack other mobs like wolves, otherwise they stay normal pigs
    @Inject(method = "initGoals", at = @At("TAIL"))
    private void addTowerControlledGoals(CallbackInfo ci) {
        goalSelector.add(0, new TowerControlledGoals.Pounce(this, 0.4f));
        goalSelector.add(1, new TowerControlledGoals.Attack(this, 1.4));
        // What it attacks comes from the tower's target filter, but never other pigs (or armor stands, see TowerTargetFilter)
        targetSelector.add(1, new TowerControlledGoals.FindTarget(this, target -> target.isAlive() && !(target instanceof PigEntity)
                && sreversupermod$targetFilter.test(target)));
    }

    // Pigs have no attack damage, attacking without it would crash
    @Inject(method = "createPigAttributes", at = @At("RETURN"))
    private static void addAttackDamage(CallbackInfoReturnable<DefaultAttributeContainer.Builder> cir) {
        cir.getReturnValue().add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0);
    }
}
