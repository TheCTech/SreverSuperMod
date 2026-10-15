package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.minecraft.util.StringIdentifiable;

public enum TallPart implements StringIdentifiable {
    LOWER_FILLER("lower_filler"),
    BOTTOM("bottom"),
    TOP("top"),
    UPPER_FILLER("upper_filler");

    private final String name;

    TallPart(String name) {
        this.name = name;
    }

    public int offsetFromTop() {
        return ordinal() - TOP.ordinal();
    }

    @Override
    public String asString() {
        return name;
    }
}
