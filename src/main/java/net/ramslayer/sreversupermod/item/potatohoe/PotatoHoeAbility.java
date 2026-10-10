package net.ramslayer.sreversupermod.item.potatohoe;

import net.minecraft.text.Text;

import java.util.Locale;


public enum PotatoHoeAbility {
    PLANT(PotatoHoeLevels.PLANT, "plant"),
    FARMERS_STEP(PotatoHoeLevels.FARMERS_STEP, "farmers_step"),
    POTATO_MAGNET(PotatoHoeLevels.MAGNET, "potato_magnet"),
    WIDE_TILL_AND_PLANT(PotatoHoeLevels.WIDE_TILL_AND_PLANT, "wide_till"),
    AREA_HARVEST(PotatoHoeLevels.AREA_HARVEST, "area_harvest"),
    SELF_REPAIR(PotatoHoeLevels.SELF_REPAIR, "self_repair"),
    STARCH_SHIELD(PotatoHoeLevels.STARCH_SHIELD, "starch_shield"),
    GOLDEN_HARVEST(PotatoHoeLevels.GOLDEN_HARVEST, "golden_harvest"),
    SPUD_LAUNCHER(PotatoHoeLevels.SPUD_LAUNCHER, "spud_launcher"),
    AUTO_REPLANT(PotatoHoeLevels.AUTO_REPLANT, "auto_replant");

    public final int level;
    private final String key;

    PotatoHoeAbility(int level, String key) {
        this.level = level;
        this.key = key;
    }

    public boolean isUnlocked(int playerLevel) {
        return playerLevel >= level;
    }

    public Text getName() {
        return Text.translatable("ability.sreversupermod.potato_hoe." + key);
    }

    public Text getDescription() {
        return Text.translatable("ability.sreversupermod.potato_hoe." + key + ".desc");
    }


    public Text getStat(int playerLevel) {
        String statKey = "ability.sreversupermod.potato_hoe." + key + ".stat";
        return switch (this) {
            case STARCH_SHIELD -> Text.translatable(statKey, PotatoHoeLevels.STARCH_SHIELD_CHANCE_PERCENT, PotatoHoeLevels.STARCH_SHIELD_REDUCTION_PERCENT);
            case SPUD_LAUNCHER -> Text.translatable(statKey, format(PotatoHoeLevels.SPUD_DAMAGE));
            case GOLDEN_HARVEST -> Text.translatable(statKey, format(PotatoHoeLevels.GOLDEN_POTATO_CHANCE * 100));
            case POTATO_MAGNET -> Text.translatable(statKey, PotatoHoeLevels.MAGNET_RANGE);
            default -> Text.translatable(statKey);
        };
    }

    public static String format(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
    }
}