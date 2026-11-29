package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.Entity;
import net.ramslayer.sreversupermod.block.tower.power.glow.GlowColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The outline color comes from here, a glowing tower color wins over the team color
@Mixin(Entity.class)
public abstract class GlowColorMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void sreversupermod$towerGlowColor(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (self.getWorld().isClient) {
            Integer color = GlowColors.get(self);
            if (color != null) {
                cir.setReturnValue(color);
            }
        }
    }
}
