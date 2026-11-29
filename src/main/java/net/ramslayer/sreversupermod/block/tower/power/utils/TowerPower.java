package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.entity.EntityType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface TowerPower {
    void apply(ServerWorld world, TowerBaseBlockEntity base);

    // Ticks between applies, can depend on the tower (range, height...)
    default int getInterval(TowerBaseBlockEntity base) {return 20;}

    // Shows the targeting settings in the power edit screen, the power reads them with base.getTargetFilter
    default boolean usesTargets() {return false;}

    // Shows the kill credit switch in the power edit screen, the power gives the credit with TowerKillCredit
    default boolean usesKillCredit() {return false;}

    // Used while no module unlocks targeting, and the list editing starts from once one does (empty targets nothing)
    default TowerTargetFilter getDefaultTargets() {return TowerTargetFilter.EMPTY;}

    // Defaults of one of the power's target lists, its own id or power/<list>
    default TowerTargetFilter getDefaultTargets(Identifier key) {return getDefaultTargets();}

    // Extra target lists by name, each with the color of its swatch in the edit screen, stored under power/<name>
    default Map<String, Integer> getColorLists() {return Map.of();}

    // Mob types the power never targets, whatever the list says, they can't be added to its list either
    default Set<EntityType<?>> getAlwaysExcluded() {return Set.of();}

    // Stats at the given tower range, shown when hovering the power in the tower menu (nothing shown if empty)
    default void addStats(int range, List<Text> lines) {}

    // 5.0 -> "5", 7.5 -> "7.5"
    static String formatNumber(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.floor(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }
}