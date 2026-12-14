package net.ramslayer.sreversupermod.advancement;

import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Origin advancement tree (data/sreversupermod/advancement/origins/): advancements that code grants
// use a single "minecraft:impossible" criterion, and are granted here
public class OriginAdvancements {
    // True while /advancement is running: the command may grant branch advancements to any origin
    // (see OriginAdvancementLockMixin and AdvancementCommandBypassMixin)
    public static boolean commandBypass = false;

    // path under origins/, e.g. "iron_miner/anvil_kill"
    public static void grant(ServerPlayerEntity player, String path) {
        AdvancementEntry advancement = player.server.getAdvancementLoader().get(SreverSuperMod.id("origins/" + path));
        if (advancement == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancementTracker().getProgress(advancement);
        if (progress.isDone()) {
            return;
        }
        for (String criterion : progress.getUnobtainedCriteria()) {
            player.getAdvancementTracker().grantCriterion(advancement, criterion);
        }
    }

    // Grants one criterion of an advancement with several (e.g. one per entity type)
    public static void grantCriterion(ServerPlayerEntity player, String path, String criterion) {
        AdvancementEntry advancement = player.server.getAdvancementLoader().get(SreverSuperMod.id("origins/" + path));
        if (advancement == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancementTracker().getProgress(advancement);
        if (progress.getCriterionProgress(criterion) != null) {
            player.getAdvancementTracker().grantCriterion(advancement, criterion);
        }
    }
}
