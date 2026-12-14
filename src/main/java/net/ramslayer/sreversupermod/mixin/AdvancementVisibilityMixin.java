package net.ramslayer.sreversupermod.mixin;

import net.minecraft.advancement.AdvancementDisplays;
import net.minecraft.advancement.PlacedAdvancement;
import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.power.AdvancementCategories;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Speedrunners get every vanilla advancement sent to them, even hidden and not-yet-revealed ones,
// so the advancement screen can show them as outlines.
// The origin tree keeps the vanilla 2-levels-ahead rule, but its hidden advancements are sent too (drawn as outlines)
@Mixin(PlayerAdvancementTracker.class)
public class AdvancementVisibilityMixin {
    @Shadow private ServerPlayerEntity owner;

    @ModifyArg(method = "calculateDisplay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/advancement/AdvancementDisplays;calculateDisplay(Lnet/minecraft/advancement/PlacedAdvancement;Ljava/util/function/Predicate;Lnet/minecraft/advancement/AdvancementDisplays$ResultConsumer;)V"),
            index = 2)
    private AdvancementDisplays.ResultConsumer speedrunnerRevealAll(AdvancementDisplays.ResultConsumer consumer) {
        boolean speedrunner = owner != null && AdvancementCategories.isSpeedrunner(owner);
        return (advancement, displayed) -> {
            if (isOriginTree(advancement)) {
                // Origin tree: replaces the vanilla rule completely
                consumer.accept(advancement, SHOW_WHOLE_ORIGIN_TREE ? originUnlocked(advancement) : originTreeVisible(advancement));
                return;
            }
            consumer.accept(advancement, displayed
                    || advancement.getAdvancement().display().isPresent()
                    && (speedrunner && AdvancementCategories.Category.of(advancement.getAdvancementEntry().id()) != null
                    // Hidden advancements are sent to everyone, so the screen can show an outline saying one is there
                    || advancement.getAdvancement().display().get().isHidden()));
        };
    }

    // TODO: Remove. Temporary: the whole branch of every origin the player has unlocked is shown, earned or not.
    // Set to false to use originTreeVisible (vanilla 2-levels-ahead rule, hidden ones as outlines)
    @Unique
    private static final boolean SHOW_WHOLE_ORIGIN_TREE = true;

    @Unique
    private static boolean isOriginTree(PlacedAdvancement advancement) {
        return advancement.getAdvancementEntry().id().getNamespace().equals(SreverSuperMod.MOD_ID);
    }

    // Origin tree: the vanilla rule (shown when it, its parent or its grandparent is done, or anything below it is),
    // but hidden advancements count too, so they are sent and drawn as outlines instead of disappearing
    @Unique
    private boolean originTreeVisible(PlacedAdvancement advancement) {
        PlacedAdvancement parent = advancement.getParent();
        if (isDone(advancement) || parent != null && (isDone(parent)
                || parent.getParent() != null && isDone(parent.getParent()))) return true;
        return anyChildDone(advancement);
    }

    // Root, every origin node, and the whole branch of each origin the player has (origins/<origin> is done)
    @Unique
    private boolean originUnlocked(PlacedAdvancement advancement) {
        PlacedAdvancement origin = advancement;
        while (origin.getParent() != null && origin.getParent().getParent() != null) {
            origin = origin.getParent();
        }
        return origin.getParent() == null || origin == advancement || isDone(origin);
    }

    @Unique
    private boolean anyChildDone(PlacedAdvancement advancement) {
        for (PlacedAdvancement child : advancement.getChildren()) {
            if (isDone(child) || anyChildDone(child)) return true;
        }
        return false;
    }

    @Unique
    private boolean isDone(PlacedAdvancement advancement) {
        return ((PlayerAdvancementTracker) (Object) this).getProgress(advancement.getAdvancementEntry()).isDone();
    }
}
