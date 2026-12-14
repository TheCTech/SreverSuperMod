package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.glow.GlowColorPayload;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Every 5s lights up entities in range for 15s, the advanced tier picks who with targeting, the sophisticated one also picks the colors
public class GlowingPower implements TowerPower {
    // Pulses every 5s, each pulse glows for 15s, so a target stays lit up to 15s after leaving the range
    public static final int INTERVAL = 100;
    public static final int DURATION = 300;
    private static final TowerTargetFilter ALL_TARGETS = new TowerTargetFilter(List.of(TowerTargetFilter.ALL));
    // Color lists in priority order, an entity glows in the first one it matches. White lights up everything by default
    private static final List<DyeColor> COLORS = List.of(DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME,
            DyeColor.LIGHT_BLUE, DyeColor.BLUE, DyeColor.PURPLE, DyeColor.WHITE);

    public enum Tier {SIMPLE, TARGETED, COLORED}

    private final Identifier id;
    private final int maxTargets;
    private final Tier tier;

    public GlowingPower(Identifier id, int maxTargets, Tier tier) {
        this.id = id;
        this.maxTargets = maxTargets;
        this.tier = tier;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public Tier getTier() {
        return tier;
    }

    @Override
    public boolean apply(ServerWorld world, TowerBaseBlockEntity base) {
        List<LivingEntity> targets = new ArrayList<>(base.getEntitiesInRange(world, LivingEntity.class, e -> e.isAlive() && !e.isSpectator()));
        Map<LivingEntity, DyeColor> colors = new HashMap<>();
        if (tier == Tier.TARGETED) {
            TowerTargetFilter filter = base.getTargetFilter(id);
            targets.removeIf(entity -> !filter.test(entity, base));
        } else if (tier == Tier.COLORED) {
            List<TowerTargetFilter> filters = COLORS.stream().map(color -> base.getTargetFilter(colorKey(color))).toList();
            for (LivingEntity entity : targets) {
                for (int i = 0; i < COLORS.size(); i++) {
                    if (filters.get(i).test(entity, base)) {
                        colors.put(entity, COLORS.get(i));
                        break;
                    }
                }
            }
            targets.removeIf(entity -> !colors.containsKey(entity));
        }
        Collections.shuffle(targets, new Random(world.getRandom().nextLong()));
        // Ones that already glow stay picked, so at most maxTargets glow at once, new ones fill up the rest
        targets.sort((a, b) -> Boolean.compare(b.hasStatusEffect(StatusEffects.GLOWING), a.hasStatusEffect(StatusEffects.GLOWING)));
        for (LivingEntity entity : targets.subList(0, Math.min(maxTargets, targets.size()))) {
            if (TinFoilHat.deflect(entity)) {
                continue;
            }
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, DURATION, 0, true, false));
            DyeColor color = colors.get(entity);
            if (color != null) {
                GlowColorPayload.send(entity, color.getSignColor(), DURATION);
                if (color == DyeColor.LIME && entity instanceof PlayerEntity) {
                    TowerAdvancements.onGlowGreen(world, base);
                }
                if (color == DyeColor.RED && entity instanceof GhastEntity) {
                    TowerAdvancements.onGhastRed(world, base);
                }
            }
        }
        return !targets.isEmpty();
    }

    private Identifier colorKey(DyeColor color) {
        return TowerPowers.listKey(id, color.getName());
    }

    @Override
    public int getInterval(TowerBaseBlockEntity base) {
        return INTERVAL;
    }

    @Override
    public boolean usesTargets() {
        return tier != Tier.SIMPLE;
    }

    @Override
    public TowerTargetFilter getDefaultTargets() {
        return tier == Tier.TARGETED ? ALL_TARGETS : TowerTargetFilter.EMPTY;
    }

    @Override
    public TowerTargetFilter getDefaultTargets(Identifier key) {
        if (tier == Tier.COLORED) {
            return key.equals(colorKey(DyeColor.WHITE)) ? ALL_TARGETS : TowerTargetFilter.EMPTY;
        }
        return getDefaultTargets();
    }

    @Override
    public Map<String, Integer> getColorLists() {
        Map<String, Integer> lists = new LinkedHashMap<>();
        if (tier == Tier.COLORED) {
            COLORS.forEach(color -> lists.put(color.getName(), color.getSignColor()));
        }
        return lists;
    }
}
