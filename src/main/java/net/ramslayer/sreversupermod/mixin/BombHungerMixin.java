package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.ramslayer.sreversupermod.power.BombPowers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// The Bomb, Big Stomach: raises the food cap from 20 to 40 while the owner has the power
@Mixin(HungerManager.class)
public class BombHungerMixin implements BombPowers.MaxFoodHolder {
    @Unique
    private PlayerEntity sreversupermod$owner;

    @Override
    public int sreversupermod$getMaxFood() {
        return sreversupermod$owner != null && BombPowers.hasBigStomach(sreversupermod$owner)
                ? BombPowers.BIG_STOMACH_MAX_FOOD : BombPowers.VANILLA_MAX_FOOD;
    }

    @Override
    public void sreversupermod$setOwner(PlayerEntity owner) {
        sreversupermod$owner = owner;
    }

    @ModifyConstant(method = "addInternal", constant = @Constant(intValue = 20))
    private int bombFoodCap(int original) {
        return sreversupermod$getMaxFood();
    }

    @ModifyConstant(method = "isNotFull", constant = @Constant(intValue = 20))
    private int bombNotFull(int original) {
        return sreversupermod$getMaxFood();
    }
}
