package net.ramslayer.sreversupermod.item.potatohoe;

public class PotatoHoeLevels {
    public static final int MAX_LEVEL = 100;

    public static final int PLANT = 5;
    public static final int FARMERS_STEP = 10;
    public static final int MAGNET = 15;
    public static final int WIDE_TILL_AND_PLANT = 20;
    public static final int AREA_HARVEST = 25;
    public static final int SELF_REPAIR = 30;
    public static final int STARCH_SHIELD = 35; // also in potato_farmer.json
    public static final int GOLDEN_HARVEST = 40;
    public static final int SPUD_LAUNCHER = 45;
    public static final int AUTO_REPLANT = 50;

    // Not added to the tree
    public static final int GROWTH_AURA = Integer.MAX_VALUE;

    // Small upgrades gained every level
    public static final float DAMAGE_PER_LEVEL = 0.2f;
    public static final float BONUS_POTATO_CHANCE_PER_LEVEL = 0.02f;
    public static final float POISON_CHANCE_PER_LEVEL = 0.005f;

    // The starch shield numbers are set in potato_farmer.json
    public static final int STARCH_SHIELD_CHANCE_PERCENT = 30;
    public static final int STARCH_SHIELD_REDUCTION_PERCENT = 50;
    public static final float SPUD_DAMAGE = 4f;
    public static final float GOLDEN_POTATO_CHANCE = 0.05f;
    public static final int MAGNET_RANGE = 6;

    public static int threshold(int level) {
        return 4 * level * level;
    }

    public static int levelFor(int potatoCount) {
        int level = 0;
        while (level < MAX_LEVEL && potatoCount >= threshold(level + 1)) {
            level++;
        }
        return level;
    }

    public static int growthAuraRadius(int level) {
        return 2;
    }
}