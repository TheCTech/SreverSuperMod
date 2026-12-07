package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Which entity class a target goal hunts, so the hologram can copy the goals that hunt players
@Mixin(ActiveTargetGoal.class)
public interface ActiveTargetGoalAccessor {
    @Accessor("targetClass")
    Class<?> sreversupermod$getTargetClass();
}
