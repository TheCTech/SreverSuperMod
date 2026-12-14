package net.ramslayer.sreversupermod.block.tower.power;

import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerEffects;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;

import java.util.Collections;
import java.util.List;
import java.util.Random;

// Shared by all healing modules, works like harming but heals hurt targets instead
public class HealingPower implements TowerPower {
    // Only players (holograms count too), until changed in the tower menu
    private static final TowerTargetFilter DEFAULT_TARGETS = new TowerTargetFilter(List.of(TowerTargetFilter.PLAYER_ID));

    // Same signal spread as harming: full strength up to the tier's range, weaker the bigger the tower
    public static final int MAX_RANGE = HarmingPower.MAX_RANGE;
    public static final int MIN_INTERVAL = HarmingPower.MIN_INTERVAL;

    private final Identifier id;
    private final int maxTargets;
    private final float maxHeal;
    private final double healFalloff;
    private final double intervalFalloff;
    private final int fullStrengthRange;

    // minHeal and maxInterval are the values at MAX_RANGE, the curves go to them from the full strength values
    public HealingPower(Identifier id, int maxTargets, int fullStrengthRange, float maxHeal, float minHeal, int maxInterval) {
        this.id = id;
        this.maxTargets = maxTargets;
        this.maxHeal = maxHeal;
        this.fullStrengthRange = fullStrengthRange;
        double spread = Math.log((double) MAX_RANGE / fullStrengthRange);
        this.healFalloff = Math.log(maxHeal / minHeal) / spread;
        this.intervalFalloff = Math.log((double) maxInterval / MIN_INTERVAL) / spread;
    }

    private double spread(int range) {
        return Math.clamp(range, fullStrengthRange, MAX_RANGE) / (double) fullStrengthRange;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public int getFullStrengthRange() {
        return fullStrengthRange;
    }

    public float getHeal(int range) {
        return (float) (maxHeal / Math.pow(spread(range), healFalloff));
    }

    public int getInterval(int range) {
        return (int) Math.round(MIN_INTERVAL * Math.pow(spread(range), intervalFalloff));
    }

    @Override
    public boolean apply(ServerWorld world, TowerBaseBlockEntity base) {
        TowerTargetFilter filter = base.getTargetFilter(id);
        // Only hurt targets, so the heals aren't wasted on full health ones
        List<LivingEntity> targets = base.getEntitiesInRange(world, LivingEntity.class, e -> !e.isSpectator()
                && e.getHealth() < e.getMaxHealth() && filter.test(e, base));
        Vec3d start = TowerEffects.beamStart(base);
        float heal = getHeal(base.getRange());
        Collections.shuffle(targets, new Random(world.getRandom().nextLong()));
        for (LivingEntity entity : targets.subList(0, Math.min(maxTargets, targets.size()))) {
            TowerEffects.drawBeam(world, start, TowerEffects.beamTarget(entity), ParticleTypes.HAPPY_VILLAGER);
            if (TinFoilHat.deflect(entity)) {
                continue;
            }
            float before = entity.getHealth();
            entity.heal(heal);
            TowerAdvancements.onHeal(world, base, entity, entity.getHealth() - before);
            world.spawnParticles(ParticleTypes.HEART, entity.getX(), entity.getEyeY() + 0.5, entity.getZ(), 2, 0.3, 0.2, 0.3, 0);
            world.playSound(null, entity.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.8f, 1.4f);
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
        lines.add(Text.translatable("container.sreversupermod.tower_power.heal", TowerPower.formatNumber(getHeal(range))));
        lines.add(Text.translatable("container.sreversupermod.tower_power.hit_interval", TowerPower.formatNumber(getInterval(range) / 20.0)));
    }

    @Override
    public boolean usesTargets() {
        return true;
    }

    @Override
    public TowerTargetFilter getDefaultTargets() {
        return DEFAULT_TARGETS;
    }
}
