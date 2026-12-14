package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerDamageSource;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerEffects;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerKillCredit;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

// Shared by all harming modules, the tiers differ in how many targets they hit and how hard
public class HarmingPower implements TowerPower {
    // Only what attacked the tower or its owner, until changed in the tower menu
    private static final TowerTargetFilter DEFAULT_TARGETS = new TowerTargetFilter(List.of(TowerTargetFilter.ATTACKER));

    // The signal is spread over the whole range: full strength up to the tier's range, weaker the bigger the tower.
    public static final int MAX_RANGE = 128;
    // Every tier hits every 2s at full strength
    public static final int MIN_INTERVAL = 40;

    private final Identifier id;
    private final int maxTargets;
    private final float maxDamage;
    private final double damageFalloff;
    private final double intervalFalloff;
    // Up to this range the power is at full strength, it starts to fall off past it
    private final int fullStrengthRange;

    // minDamage and maxInterval are the values at MAX_RANGE, the curves go to them from the full strength values
    public HarmingPower(Identifier id, int maxTargets, int fullStrengthRange, float maxDamage, float minDamage, int maxInterval) {
        this.id = id;
        this.maxTargets = maxTargets;
        this.maxDamage = maxDamage;
        this.fullStrengthRange = fullStrengthRange;
        // Exponents picked so the curves hit both ends
        double spread = Math.log((double) MAX_RANGE / fullStrengthRange);
        this.damageFalloff = Math.log(maxDamage / minDamage) / spread;
        this.intervalFalloff = Math.log((double) maxInterval / MIN_INTERVAL) / spread;
    }

    // How many times bigger the range is than the full strength one, 1 below it
    private double spread(int range) {
        return Math.clamp(range, fullStrengthRange, MAX_RANGE) / (double) fullStrengthRange;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public int getFullStrengthRange() {
        return fullStrengthRange;
    }

    // Take the range instead of the tower so the menu and tooltips can show them too
    public float getDamage(int range) {
        return (float) (maxDamage / Math.pow(spread(range), damageFalloff));
    }

    public int getInterval(int range) {
        return (int) Math.round(MIN_INTERVAL * Math.pow(spread(range), intervalFalloff));
    }

    @Override
    public boolean apply(ServerWorld world, TowerBaseBlockEntity base) {
        TowerTargetFilter filter = base.getTargetFilter(id);
        List<LivingEntity> targets = base.getEntitiesInRange(world, LivingEntity.class, e -> !e.isInCreativeMode() && !e.isSpectator()
                && filter.test(e, base));
        Vec3d start = TowerEffects.beamStart(base);
        float damage = getDamage(base.getRange());
        TowerDamageSource source = new TowerDamageSource(world, base);
        UUID killCredit = base.getKillCredit(id);
        Collections.shuffle(targets, new Random(world.getRandom().nextLong()));
        for (LivingEntity entity : targets.subList(0, Math.min(maxTargets, targets.size()))) {
            TowerEffects.drawBeam(world, start, TowerEffects.beamTarget(entity), ParticleTypes.ELECTRIC_SPARK);
            if (TinFoilHat.deflect(entity)) {
                continue;
            }
            TowerKillCredit.give(entity, killCredit);
            float before = entity.getHealth();
            entity.damage(source, damage);
            TowerAdvancements.onHarm(world, base, before - Math.max(0, entity.getHealth()));
            if (!entity.isAlive()) {
                TowerAdvancements.onTowerKill(world, base, entity);
            }
            world.playSound(null, entity.getBlockPos(), SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, SoundCategory.BLOCKS, 0.5f, 1.5f);
        }
        return !targets.isEmpty();
    }

    @Override
    public int getInterval(TowerBaseBlockEntity base) {
        return getInterval(base.getRange());
    }

    @Override
    public boolean statsDependOnRange() {
        return true;
    }

    @Override
    public void addStats(int range, List<Text> lines) {
        lines.add(Text.translatable("container.sreversupermod.tower_power.damage", TowerPower.formatNumber(getDamage(range))));
        lines.add(Text.translatable("container.sreversupermod.tower_power.hit_interval", TowerPower.formatNumber(getInterval(range) / 20.0)));
    }

    @Override
    public boolean usesTargets() {
        return true;
    }

    @Override
    public boolean usesKillCredit() {
        return true;
    }

    @Override
    public TowerTargetFilter getDefaultTargets() {
        return DEFAULT_TARGETS;
    }
}
