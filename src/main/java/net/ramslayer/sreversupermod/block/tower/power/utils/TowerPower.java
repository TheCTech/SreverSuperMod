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
    // Returns whether the power did anything (found a target...), only then its cooldown starts,
    // otherwise it stays ready and the tower tries again soon
    boolean apply(ServerWorld world, TowerBaseBlockEntity base);

    // Ticks between applies, can depend on the tower (range, height...)
    default int getInterval(TowerBaseBlockEntity base) {return 20;}

    // How much of the power's cooldown is left, 0 to 1, shown as the white bar under it in the tower menu, or -1 for no bar.
    // NaN (the default) uses the tower's own cooldown of the power, with a bar if it's long enough for that to mean something
    default float getCooldownLeft(TowerBaseBlockEntity base, long time) {
        return Float.NaN;
    }

    int MIN_BAR_INTERVAL = 40;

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

    // Whether the stats change with the tower's range, only then the tooltip says they're at the current range
    default boolean statsDependOnRange() {return false;}

    // 5.0 -> "5", 7.5 -> "7.5"
    static String formatNumber(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.floor(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }
}