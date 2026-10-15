package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.minecraft.util.Identifier;

import java.util.Set;


public record ModuleDefinition(Set<Identifier> unlocks, Set<Identifier> requires, Set<Identifier> incompatible) {
    public static final ModuleDefinition EMPTY = new ModuleDefinition(Set.of(), Set.of(), Set.of());
}