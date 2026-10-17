package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.power.PigControlPower;
import net.ramslayer.sreversupermod.block.tower.power.SimpleHarmingPower;
import net.ramslayer.sreversupermod.block.tower.power.TestPower;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class TowerPowers {
    private static final Map<Identifier, TowerPower> POWERS = new HashMap<>();

    public static final Identifier TEST = register("test", new TestPower());
    public static final Identifier SIMPLE_HARMING = register("simple_harming", new SimpleHarmingPower());
    public static final Identifier PIG_CONTROL = register("pig_control", new PigControlPower());

    private static Identifier register(String name, TowerPower power) {
        Identifier id = SreverSuperMod.id(name);
        POWERS.put(id, power);
        return id;
    }

    @Nullable
    public static TowerPower get(Identifier id) {
        return POWERS.get(id);
    }
}