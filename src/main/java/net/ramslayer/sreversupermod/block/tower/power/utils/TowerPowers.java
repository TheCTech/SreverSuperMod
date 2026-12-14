package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.power.*;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class TowerPowers {
    private static final Map<Identifier, TowerPower> POWERS = new HashMap<>();

    public static final Identifier GLOWING = register("glowing", id -> new GlowingPower(id, 16, GlowingPower.Tier.SIMPLE));
    public static final Identifier ADVANCED_GLOWING = register("advanced_glowing", id -> new GlowingPower(id, 16, GlowingPower.Tier.TARGETED));
    public static final Identifier SOPHISTICATED_GLOWING = register("sophisticated_glowing", id -> new GlowingPower(id, 16, GlowingPower.Tier.COLORED));
    // Harming tiers: max targets, full strength range, damage at full strength, damage and ticks between hits at max range
    public static final Identifier SIMPLE_HARMING = register("simple_harming", id -> new HarmingPower(id, 4, 16, 5, 1, 150));
    public static final Identifier ADVANCED_HARMING = register("advanced_harming", id -> new HarmingPower(id, 8, 32, 6, 3, 97));
    public static final Identifier SOPHISTICATED_HARMING = register("sophisticated_harming", id -> new HarmingPower(id, 16, 48, 7, 5, 75));
    // Lightning tiers: max targets, ticks between strikes
    public static final Identifier SIMPLE_LIGHTNING = register("simple_lightning", id -> new LightningPower(id, 1, 1800)); // 90s
    public static final Identifier ADVANCED_LIGHTNING = register("advanced_lightning", id -> new LightningPower(id, 4, 1800)); // 90s
    public static final Identifier SOPHISTICATED_LIGHTNING = register("sophisticated_lightning", id -> new LightningPower(id, 8, 1800)); // 90s
    // Grounding tiers: max players charged at once, ticks of flying before grounding, tower cooldown ticks after a grounding
    public static final Identifier SIMPLE_GROUNDING = register("simple_grounding", id -> new GroundingPower(id, 1, 240, 6000)); // 12s charge, 5min cooldown
    public static final Identifier ADVANCED_GROUNDING = register("advanced_grounding", id -> new GroundingPower(id, 3, 120, 3000)); // 6s charge, 2.5min cooldown
    public static final Identifier SOPHISTICATED_GROUNDING = register("sophisticated_grounding", id -> new GroundingPower(id, 6, 60, 1200)); // 3s charge, 60s cooldown
    // Healing tiers: max targets, full strength range, healing at full strength, healing and ticks between heals at max range
    public static final Identifier HEALING = register("healing", id -> new HealingPower(id, 4, 16, 2, 0.5f, 150));
    public static final Identifier ADVANCED_HEALING = register("advanced_healing", id -> new HealingPower(id, 8, 32, 3, 1, 97));
    public static final Identifier SOPHISTICATED_HEALING = register("sophisticated_healing", id -> new HealingPower(id, 16, 48, 4, 2, 75));
    // Projector tiers scale the Data Cards' waves (see ProjectorPower.Tier and HologramTier)
    public static final Identifier SIMPLE_PROJECTOR = register("simple_projector", id -> new ProjectorPower(id, ProjectorPower.Tier.SIMPLE));
    public static final Identifier ADVANCED_PROJECTOR = register("advanced_projector", id -> new ProjectorPower(id, ProjectorPower.Tier.ADVANCED));
    public static final Identifier SOPHISTICATED_PROJECTOR = register("sophisticated_projector", id -> new ProjectorPower(id, ProjectorPower.Tier.SOPHISTICATED));
    public static final Identifier PIG_CONTROL = register("pig_control", new PigControlPower());
    public static final Identifier REPAIR = register("repair", new RepairPower(1, 1200)); // 60s
    public static final Identifier ADVANCED_REPAIR = register("advanced_repair", new RepairPower(2, 600)); // 30s
    public static final Identifier SOPHISTICATED_REPAIR = register("sophisticated_repair", new RepairPower(3, 300)); // 15s

    private static Identifier register(String name, TowerPower power) {
        return register(name, id -> power);
    }

    // For powers that need to know their own id
    private static Identifier register(String name, Function<Identifier, TowerPower> factory) {
        Identifier id = SreverSuperMod.id(name);
        POWERS.put(id, factory.apply(id));
        return id;
    }

    // Target lists are stored under the power's id, or under power/<list> for powers with several lists
    public static Identifier listKey(Identifier power, String list) {
        return power.withSuffixedPath("/" + list);
    }

    public static Identifier owner(Identifier key) {
        int slash = key.getPath().indexOf('/');
        return slash < 0 ? key : Identifier.of(key.getNamespace(), key.getPath().substring(0, slash));
    }

    public static boolean isListKey(Identifier key) {
        Identifier power = owner(key);
        TowerPower towerPower = get(power);
        return towerPower != null && (key.equals(power)
                || towerPower.getColorLists().keySet().stream().anyMatch(list -> listKey(power, list).equals(key)));
    }

    // Default list of a target list key, empty for unknown powers
    public static TowerTargetFilter defaultTargets(Identifier key) {
        TowerPower towerPower = get(owner(key));
        return towerPower != null ? towerPower.getDefaultTargets(key) : TowerTargetFilter.EMPTY;
    }

    @Nullable
    public static TowerPower get(Identifier id) {
        return POWERS.get(id);
    }
}