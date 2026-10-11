package net.ramslayer.sreversupermod.item.potatohoe;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.ramslayer.sreversupermod.item.ModToolMaterials;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntToDoubleFunction;

public enum PotatoHoeStat {
    ATTACK_DAMAGE("attack_damage", 0, Unit.NUMBER,
            level -> 1 + ModToolMaterials.POTATO.getAttackDamage() + level * PotatoHoeLevels.DAMAGE_PER_LEVEL),
    BONUS_POTATO_CHANCE("bonus_potato", 0, Unit.PERCENT, level -> level * PotatoHoeLevels.BONUS_POTATO_CHANCE_PER_LEVEL * 100),
    POISON_CHANCE("poison", 0, Unit.PERCENT, level -> level * PotatoHoeLevels.POISON_CHANCE_PER_LEVEL * 100),
    STARCH_SHIELD_CHANCE("starch_shield_chance", PotatoHoeLevels.STARCH_SHIELD, Unit.PERCENT, level -> PotatoHoeLevels.STARCH_SHIELD_CHANCE_PERCENT),
    STARCH_SHIELD_BLOCK("starch_shield_block", PotatoHoeLevels.STARCH_SHIELD, Unit.PERCENT, level -> PotatoHoeLevels.STARCH_SHIELD_REDUCTION_PERCENT),
    SPUD_DAMAGE("spud_damage", PotatoHoeLevels.SPUD_LAUNCHER, Unit.NUMBER, level -> PotatoHoeLevels.SPUD_DAMAGE),
    GOLDEN_POTATO_CHANCE("golden_potato", PotatoHoeLevels.GOLDEN_HARVEST, Unit.PERCENT, level -> PotatoHoeLevels.GOLDEN_POTATO_CHANCE * 100),
    MAGNET_RANGE("magnet_range", PotatoHoeLevels.MAGNET, Unit.BLOCKS, level -> PotatoHoeLevels.MAGNET_RANGE);

    private enum Unit { NUMBER, PERCENT, SECONDS, BLOCKS }

    private final String key;
    private final int unlockLevel;
    private final Unit unit;
    private final IntToDoubleFunction value;

    PotatoHoeStat(String key, int unlockLevel, Unit unit, IntToDoubleFunction value) {
        this.key = key;
        this.unlockLevel = unlockLevel;
        this.unit = unit;
        this.value = value;
    }

    private double valueAt(int level) {
        return level >= unlockLevel ? value.applyAsDouble(level) : 0;
    }

    private Text format(double amount) {
        String number = PotatoHoeAbility.format((float) amount);
        return switch (unit) {
            case PERCENT -> Text.literal(number + "%");
            case SECONDS -> Text.literal(number + "s");
            case BLOCKS -> Text.translatable("unit.sreversupermod.blocks", number);
            case NUMBER -> Text.literal(number);
        };
    }

    private double changeAt(int level) {
        return level > 0 ? valueAt(level) - valueAt(level - 1) : 0;
    }

    private Text signed(double amount) {
        return Text.literal(amount > 0 ? "+" : "").append(format(amount));
    }

    public MutableText line(int level, boolean showChange) {
        Formatting color = showChange && Math.abs(valueAt(level)) < 1e-6 ? Formatting.DARK_GRAY : Formatting.GRAY;
        MutableText text = Text.translatable("stat.sreversupermod.potato_hoe." + key, format(valueAt(level))).formatted(color);
        double change = changeAt(level);
        if (showChange && Math.abs(change) > 1e-6) {
            text.append(Text.literal(" ").append(signed(change)).formatted(Formatting.GREEN));
        }
        return text;
    }

    public static List<MutableText> changeLines(int level) {
        List<MutableText> lines = new ArrayList<>();
        for (PotatoHoeStat stat : values()) {
            double change = stat.changeAt(level);
            if (Math.abs(change) > 1e-6) {
                lines.add(Text.translatable("stat.sreversupermod.potato_hoe." + stat.key, stat.signed(change)).formatted(Formatting.GRAY));
            }
        }
        return lines;
    }

    public static List<MutableText> lines(int level, boolean showChange) {
        List<MutableText> lines = new ArrayList<>();
        for (PotatoHoeStat stat : values()) {
            lines.add(stat.line(level, showChange));
        }
        return lines;
    }
}