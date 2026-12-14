package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerEffects;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerKillCredit;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

// Shared by all lightning modules: strikes random targets in range with a real lightning bolt on a fixed cooldown,
// the tiers only differ in how many targets they strike
public class LightningPower implements TowerPower {
    // Only what attacked the tower or its owner, until changed in the tower menu
    private static final TowerTargetFilter DEFAULT_TARGETS = new TowerTargetFilter(List.of(TowerTargetFilter.ATTACKER));

    private final Identifier id;
    private final int maxTargets;
    private final int interval; // ticks

    public LightningPower(Identifier id, int maxTargets, int interval) {
        this.id = id;
        this.maxTargets = maxTargets;
        this.interval = interval;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public int getInterval() {
        return interval;
    }

    @Override
    public boolean apply(ServerWorld world, TowerBaseBlockEntity base) {
        TowerTargetFilter filter = base.getTargetFilter(id);
        List<LivingEntity> targets = base.getEntitiesInRange(world, LivingEntity.class, e -> !e.isInCreativeMode() && !e.isSpectator()
                && filter.test(e, base));
        Vec3d start = TowerEffects.beamStart(base);
        UUID killCredit = base.getKillCredit(id);
        int struck = 0;
        Collections.shuffle(targets, new Random(world.getRandom().nextLong()));
        for (LivingEntity entity : targets.subList(0, Math.min(maxTargets, targets.size()))) {
            TowerEffects.drawBeam(world, start, TowerEffects.beamTarget(entity), ParticleTypes.ELECTRIC_SPARK);
            if (TinFoilHat.deflect(entity)) {
                continue;
            }
            LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world);
            if (lightning == null) {
                continue;
            }
            // The bolt hits a tick later, the kill credit lasts long enough to cover it
            TowerKillCredit.give(entity, killCredit);
            lightning.refreshPositionAfterTeleport(entity.getPos());
            world.spawnEntity(lightning);
            struck++;
        }
        TowerAdvancements.onLightningVolley(world, base, struck);
        return !targets.isEmpty();
    }

    @Override
    public int getInterval(TowerBaseBlockEntity base) {
        return interval;
    }

    @Override
    public void addStats(int range, List<Text> lines) {
        lines.add(Text.translatable("container.sreversupermod.tower_power.hit_interval", TowerPower.formatNumber(interval / 20.0)));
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
