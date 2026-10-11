package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.integration.PostPowerReloadCallback;
import io.github.apace100.apoli.power.PowerManager;
import io.github.apace100.origins.badge.BadgeManager;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.Set;

// Master Builder has dozens of recipes; only show one recipe badge per kind
public class BuildingRecipeBadges {
    private static final String PREFIX = "architect/building_recipes_";
    private static final Set<String> SHOWN = Set.of("scaffolding", "stone_bricks", "glass_pane", "oak_stairs", "oak_slab", "ladder", "lantern");

    public static void register() {
        PostPowerReloadCallback.EVENT.register(() -> {
            for (Identifier id : PowerManager.keySet()) {
                if (id.getNamespace().equals(SreverSuperMod.MOD_ID) && id.getPath().startsWith(PREFIX)
                        && !SHOWN.contains(id.getPath().substring(PREFIX.length()))
                        && BadgeManager.hasPowerBadges(id)) {
                    BadgeManager.getPowerBadges(id).clear();
                }
            }
        });
    }
}