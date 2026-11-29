package net.ramslayer.sreversupermod.mixin;

import net.minecraft.advancement.AdvancementDisplays;
import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.power.AdvancementCategories;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Speedrunners get every vanilla advancement sent to them, even hidden and not-yet-revealed ones,
// so the advancement screen can show them as outlines
@Mixin(PlayerAdvancementTracker.class)
public class SpeedrunnerAdvancementVisibilityMixin {
    @Shadow private ServerPlayerEntity owner;

    @ModifyArg(method = "calculateDisplay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/advancement/AdvancementDisplays;calculateDisplay(Lnet/minecraft/advancement/PlacedAdvancement;Ljava/util/function/Predicate;Lnet/minecraft/advancement/AdvancementDisplays$ResultConsumer;)V"),
            index = 2)
    private AdvancementDisplays.ResultConsumer speedrunnerRevealAll(AdvancementDisplays.ResultConsumer consumer) {
        if (owner == null || !AdvancementCategories.isSpeedrunner(owner)) return consumer;
        return (advancement, displayed) -> consumer.accept(advancement, displayed
                || advancement.getAdvancement().display().isPresent()
                && AdvancementCategories.Category.of(advancement.getAdvancementEntry().id()) != null);
    }
}
