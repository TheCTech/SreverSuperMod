package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.minecraft.util.Identifier;

import java.util.Set;


// unlocksSettings are TowerSettings ids that become editable while the module is active
public record ModuleDefinition(Set<Identifier> unlocks, Set<Identifier> requires, Set<Identifier> incompatible, Set<Identifier> unlocksSettings) {
    public static final ModuleDefinition EMPTY = new ModuleDefinition(Set.of(), Set.of(), Set.of());

    public ModuleDefinition(Set<Identifier> unlocks, Set<Identifier> requires, Set<Identifier> incompatible) {
        this(unlocks, requires, incompatible, Set.of());
    }
}
