package net.ramslayer.sreversupermod.item.datacard;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.ramslayer.sreversupermod.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

/**
 * How strong a Data Card's mob is. The card spawns waveSize holograms every cooldown, each lives for its
 * stability (minus 2s so a following wave fits), at most waveSize * waves are alive per card.
 * These are the numbers in an Advanced Projector, the other projector tiers scale the wave size and cooldown.
 */
public enum HologramTier {
    // The non-boss cooldowns are doubled from their first values, the stability stayed
    COMMON(4, 80 * 20, 120 * 20, 3, 10, 12, Formatting.WHITE),
    UNCOMMON(2, 180 * 20, 180 * 20, 2, 20, 24, Formatting.YELLOW),
    RARE(1, 480 * 20, 240 * 20, 1, 30, 48, Formatting.AQUA),
    BOSS(1, 15 * 60 * 20, 15 * 60 * 20, 1, 3, 100, Formatting.LIGHT_PURPLE);

    // Taken off each hologram's life so it's gone before the next wave
    public static final int WAVE_GAP = 2 * 20;

    private static final Set<EntityType<?>> UNCOMMON_MOBS = Set.of(EntityType.CREEPER, EntityType.WITCH, EntityType.PILLAGER,
            EntityType.ENDERMAN, EntityType.BLAZE, EntityType.MAGMA_CUBE, EntityType.PHANTOM, EntityType.BOGGED, EntityType.GUARDIAN);
    private static final Set<EntityType<?>> RARE_MOBS = Set.of(EntityType.VINDICATOR, EntityType.WITHER_SKELETON, EntityType.RAVAGER,
            EntityType.EVOKER, EntityType.GHAST, EntityType.PIGLIN_BRUTE, EntityType.HOGLIN, EntityType.BREEZE);
    private static final Set<EntityType<?>> BOSS_MOBS = Set.of(EntityType.WARDEN, EntityType.WITHER);
    private static final Set<EntityType<?>> BANNED = Set.of(EntityType.ENDER_DRAGON, EntityType.ELDER_GUARDIAN,
            EntityType.PLAYER, EntityType.ARMOR_STAND);

    private final int waveSize;
    private final int cooldown; // ticks
    private final int stability; // ticks each hologram lasts
    private final int waves;
    private final int killsNeeded;
    private final int effectTicks; // how long the appear/disappear effect takes
    private final Formatting color;

    HologramTier(int waveSize, int cooldown, int stability, int waves, int killsNeeded, int effectTicks, Formatting color) {
        this.waveSize = waveSize;
        this.cooldown = cooldown;
        this.stability = stability;
        this.waves = waves;
        this.killsNeeded = killsNeeded;
        this.effectTicks = effectTicks;
        this.color = color;
    }

    // The tier of a mob, null if it can't go on a card
    @Nullable
    public static HologramTier of(EntityType<?> type) {
        if (BANNED.contains(type) || type == ModEntities.HOLOGRAM || !type.isSummonable() || !DefaultAttributeRegistry.hasDefinitionFor(type)) {
            return null;
        }
        if (BOSS_MOBS.contains(type)) {
            return BOSS;
        }
        if (RARE_MOBS.contains(type)) {
            return RARE;
        }
        return UNCOMMON_MOBS.contains(type) ? UNCOMMON : COMMON;
    }

    public int getWaveSize() {
        return waveSize;
    }

    public int getCooldown() {
        return cooldown;
    }

    public int getStability() {
        return stability;
    }

    public int getWaves() {
        return waves;
    }

    public int getKillsNeeded() {
        return killsNeeded;
    }

    public int getEffectTicks() {
        return effectTicks;
    }

    // The effect length for any entity, Common's for mobs that can't go on a card
    public static int effectTicks(EntityType<?> type) {
        HologramTier tier = of(type);
        return (tier != null ? tier : COMMON).getEffectTicks();
    }

    public Text getName() {
        return Text.translatable("hologram_tier.sreversupermod." + name().toLowerCase(Locale.ROOT)).formatted(color);
    }
}
