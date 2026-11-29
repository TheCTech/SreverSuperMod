package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

// Power settings that a module has to unlock, without the module the power uses its default
public class TowerSettings {
    // Each kind of target list entry has its own module: @name, #tag and mob ids
    public static final Identifier NAME_TARGETING = SreverSuperMod.id("name_targeting");
    public static final Identifier TAG_TARGETING = SreverSuperMod.id("tag_targeting");
    public static final Identifier ENTITY_TARGETING = SreverSuperMod.id("entity_targeting");
    // ! (not) entries, on top of the others
    public static final Identifier NEGATION = SreverSuperMod.id("negation");

    // The tower owner gets the kills of the powers that have it switched on
    public static final Identifier KILL_CREDIT = SreverSuperMod.id("kill_credit");

    public static final Set<Identifier> TARGETING = Set.of(NAME_TARGETING, TAG_TARGETING, ENTITY_TARGETING);
    // Everything shown in the targeting section's module list
    public static final Set<Identifier> ALL_TARGETING = Set.of(NAME_TARGETING, TAG_TARGETING, ENTITY_TARGETING, NEGATION);

    // The target list can be edited once any of the targeting settings is unlocked
    public static boolean isTargetingUnlocked(Predicate<Identifier> unlocked) {
        return TARGETING.stream().anyMatch(unlocked);
    }

    // Order settings are listed in (module tooltips), unknown ones go last
    private static final List<Identifier> ORDER = List.of(ENTITY_TARGETING, TAG_TARGETING, NAME_TARGETING, NEGATION, KILL_CREDIT);

    public static int sortIndex(Identifier setting) {
        int index = ORDER.indexOf(setting);
        return index < 0 ? ORDER.size() : index;
    }

    public static String translationKey(Identifier setting) {
        return "tower_setting." + setting.getNamespace() + "." + setting.getPath();
    }
}
