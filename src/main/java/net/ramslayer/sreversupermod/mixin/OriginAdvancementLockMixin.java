package net.ramslayer.sreversupermod.mixin;

import io.github.apace100.origins.origin.Origin;
import io.github.apace100.origins.registry.ModComponents;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Origin tree: a branch advancement (origins/<origin>/...) can only be earned by a player who currently has
// that origin. Every grant goes through grantCriterion (code, power commands, vanilla criteria),
// so this one check covers them all. /advancement grant still works for anyone (AdvancementCommandBypassMixin).
// The root and the origin nodes themselves are not locked.
// Advancements earned before switching origin are kept.
@Mixin(PlayerAdvancementTracker.class)
public class OriginAdvancementLockMixin {
    @Shadow private ServerPlayerEntity owner;

    @Inject(method = "grantCriterion", at = @At("HEAD"), cancellable = true)
    private void lockToOrigin(AdvancementEntry advancement, String criterionName, CallbackInfoReturnable<Boolean> cir) {
        if (OriginAdvancements.commandBypass) return;
        Identifier origin = requiredOrigin(advancement.id());
        if (origin != null && !hasOrigin(origin)) {
            cir.setReturnValue(false);
        }
    }

    // sreversupermod:origins/<origin>/<name> -> sreversupermod:<origin>; null for anything else
    @Unique
    private static Identifier requiredOrigin(Identifier id) {
        if (!id.getNamespace().equals(SreverSuperMod.MOD_ID)) return null;
        String[] parts = id.getPath().split("/");
        if (parts.length < 3 || !parts[0].equals("origins")) return null;
        return SreverSuperMod.id(parts[1]);
    }

    @Unique
    private boolean hasOrigin(Identifier originId) {
        if (owner == null) return false;
        return ModComponents.ORIGIN.maybeGet(owner)
                .map(component -> component.getOrigins().values().stream()
                        .map(Origin::getId)
                        .anyMatch(originId::equals))
                .orElse(false);
    }
}
