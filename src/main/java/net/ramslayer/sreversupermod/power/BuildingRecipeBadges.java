package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.integration.PostPowerReloadCallback;
import io.github.apace100.apoli.power.PowerManager;
import io.github.apace100.origins.badge.BadgeManager;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.Set;

// Master Builder has dozens of recipes; only show one recipe badge per kind.
// Same for the 5G Technician's tower part recipes: only the segment, base and one module/antenna are shown.
public class BuildingRecipeBadges {
    private static final String PREFIX = "architect/building_recipes_";
    private static final Set<String> SHOWN = Set.of("scaffolding", "stone_bricks", "glass_pane", "oak_stairs", "oak_slab", "ladder", "lantern");
    private static final String TOWER_PREFIX = "conspiracy_theorist/5g_technician_";
    private static final Set<String> TOWER_SHOWN = Set.of("tower_segment_recipe", "tower_base_recipe", "blank_module_recipe", "antenna_small_recipe");

    public static void register() {
        PostPowerReloadCallback.EVENT.register(() -> {
            for (Identifier id : PowerManager.keySet()) {
                if (id.getNamespace().equals(SreverSuperMod.MOD_ID) && id.getPath().startsWith(PREFIX)
                        && !SHOWN.contains(id.getPath().substring(PREFIX.length()))
                        && BadgeManager.hasPowerBadges(id)) {
                    BadgeManager.getPowerBadges(id).clear();
                }
                if (id.getNamespace().equals(SreverSuperMod.MOD_ID) && id.getPath().startsWith(TOWER_PREFIX)
                        && !TOWER_SHOWN.contains(id.getPath().substring(TOWER_PREFIX.length()))
                        && BadgeManager.hasPowerBadges(id)) {
                    BadgeManager.getPowerBadges(id).clear();
                }
            }
        });
    }
}