package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.CartridgeModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.CartridgeModuleBlockEntity;
import net.ramslayer.sreversupermod.block.tower.modules.ProjectorModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.ProjectorModuleBlock.Mode;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerEffects;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramEffects;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import net.ramslayer.sreversupermod.item.datacard.DataCard;
import net.ramslayer.sreversupermod.item.datacard.DataCardItem;
import net.ramslayer.sreversupermod.item.datacard.HologramTier;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The Projector Modules' power. Every Cartridge Module on the tower with a finished Data Card spawns
 * waves of holograms of its mob on its own cooldown (HologramTier), always standing on solid ground.
 * The projector's tier scales the waves (Tier) and decides which modes it has. Where they appear:
 * - Random: the top block of a random spot in range
 * - Near Tower: the same, within 16 blocks of the tower
 * - Targeting: the top block 14-16 blocks from a random entity from the target list, so it isn't
 *   jumped right away (tinfoil hats don't help against this one)
 * Flying mobs (FLYING) appear 8-24 blocks above the ground instead.
 * Holograms that leave the range are projected again at a random spot in it (hidden in between).
 */
public class ProjectorPower implements TowerPower {
    public enum Tier {
        SIMPLE(0.5, 2.0, Set.of(Mode.RANDOM), false),
        ADVANCED(1.0, 1.0, Set.of(Mode.RANDOM, Mode.NEAR_TOWER), false),
        SOPHISTICATED(2.0, 0.5, Set.of(Mode.RANDOM, Mode.NEAR_TOWER, Mode.TARGETING), true);

        private final double waveMultiplier;
        private final double timeMultiplier; // cooldown only, the holograms always last their card's full time
        private final Set<Mode> modes;
        private final boolean bosses;

        Tier(double waveMultiplier, double timeMultiplier, Set<Mode> modes, boolean bosses) {
            this.waveMultiplier = waveMultiplier;
            this.timeMultiplier = timeMultiplier;
            this.modes = modes;
            this.bosses = bosses;
        }

        public double getWaveMultiplier() {
            return waveMultiplier;
        }

        public double getTimeMultiplier() {
            return timeMultiplier;
        }

        public boolean hasMode(Mode mode) {
            return modes.contains(mode);
        }

        // The mode the projector really uses, Random if this tier doesn't have the chosen one
        public Mode effectiveMode(Mode chosen) {
            return hasMode(chosen) ? chosen : Mode.RANDOM;
        }

        // The next mode this tier has, for the mode button
        public Mode nextMode(Mode current) {
            Mode[] all = Mode.values();
            Mode from = effectiveMode(current);
            for (int i = 1; i <= all.length; i++) {
                Mode mode = all[(from.ordinal() + i) % all.length];
                if (hasMode(mode)) {
                    return mode;
                }
            }
            return Mode.RANDOM;
        }

        public boolean allowsBosses() {
            return bosses;
        }

        // Bosses are always one at a time, whatever the projector
        public int waveSize(HologramTier card) {
            return card == HologramTier.BOSS ? 1 : Math.max(1, (int) Math.round(card.getWaveSize() * waveMultiplier));
        }

        // Bosses keep their card's cooldown (and so lifetime), only the Sophisticated projector runs them anyway
        public int cooldown(HologramTier card) {
            return card == HologramTier.BOSS ? card.getCooldown() : (int) Math.round(card.getCooldown() * timeMultiplier);
        }

        // Stability doesn't change with the tier: always the card's own
        public int lifetime(HologramTier card) {
            return card.getStability() - HologramTier.WAVE_GAP;
        }

        public int maxAlive(HologramTier card) {
            return waveSize(card) * card.getWaves();
        }
    }

    // Only what attacked the tower or its owner, until changed in the tower menu
    private static final TowerTargetFilter DEFAULT_TARGETS = new TowerTargetFilter(List.of(TowerTargetFilter.ATTACKER));
    private static final int NEAR_TOWER_RADIUS = 16;
    // Flying mobs appear this high above the ground instead of on it
    private static final Set<EntityType<?>> FLYING = Set.of(EntityType.GHAST, EntityType.PHANTOM, EntityType.BLAZE,
            EntityType.BAT, EntityType.VEX, EntityType.ALLAY, EntityType.BEE, EntityType.PARROT, EntityType.WITHER);
    private static final int FLYING_MIN_HEIGHT = 8;
    private static final int FLYING_MAX_HEIGHT = 24;
    private static final int TARGET_MIN_DISTANCE = 14;
    private static final int TARGET_MAX_DISTANCE = 16;
    // How far out of range holograms are still found, to count them and bring them back
    private static final double COUNT_MARGIN = 64;
    // Entities die this far under the world's bottom, holograms falling into the void are found until then
    private static final int VOID_DEPTH = 64;

    private final Identifier id;
    private final Tier tier;

    public ProjectorPower(Identifier id, Tier tier) {
        this.id = id;
        this.tier = tier;
    }

    public Tier getTier() {
        return tier;
    }

    @Override
    public boolean apply(ServerWorld world, TowerBaseBlockEntity base) {
        if (base.getRange() <= 0) {
            return true;
        }
        Mode mode = tier.effectiveMode(base.getProjectorMode());
        Set<BlockPos> cartridges = new HashSet<>();
        for (Map.Entry<BlockPos, TowerModuleBlock> module : base.getActiveModules().entrySet()) {
            if (module.getValue() instanceof CartridgeModuleBlock) {
                cartridges.add(module.getKey());
            }
        }
        for (BlockPos cartridgePos : cartridges) {
            if (world.getBlockEntity(cartridgePos) instanceof CartridgeModuleBlockEntity cartridge) {
                runCartridge(world, base, cartridgePos, cartridge, mode, cartridges);
            }
        }
        // Each card keeps its own cooldown, the power itself has none to start
        return true;
    }

    private void runCartridge(ServerWorld world, TowerBaseBlockEntity base, BlockPos cartridgePos, CartridgeModuleBlockEntity cartridge,
                              Mode mode, Set<BlockPos> towerCartridges) {
        List<MobEntity> holograms = world.getEntitiesByClass(MobEntity.class, searchBox(world, base),
                entity -> HologramMobs.isFrom(entity, cartridgePos));
        for (MobEntity hologram : holograms) {
            if (!base.isInRange(hologram.getPos())) {
                bringBack(world, base, hologram);
            }
        }
        DataCard card = DataCardItem.getCard(cartridge.getCard());
        HologramTier cardTier = card == null ? null : card.tier();
        if (cardTier == null || !card.isComplete() || (cardTier == HologramTier.BOSS && !tier.allowsBosses())
                || world.getTime() < cartridge.getNextWave()) {
            return;
        }
        // Strictly one boss per tower, even with several boss cards (counting one still in its spawn or teleport effect)
        if (cardTier == HologramTier.BOSS) {
            Predicate<Entity> towerBoss = entity -> HologramMobs.isFading(entity) && HologramTier.of(entity.getType()) == HologramTier.BOSS
                    && towerCartridges.contains(entity.getAttached(HologramMobs.SOURCE));
            if (!world.getEntitiesByClass(MobEntity.class, searchBox(world, base), towerBoss::test).isEmpty()
                    || HologramEffects.anyAppearing(towerBoss)) {
                return;
            }
        }
        // With nobody to target the wave is held ready, so it spawns as soon as a target shows up
        @Nullable LivingEntity target = mode == Mode.TARGETING ? pickTarget(world, base) : null;
        if (mode == Mode.TARGETING && target == null) {
            return;
        }
        int alive = holograms.size();
        int count = Math.min(tier.waveSize(cardTier), tier.maxAlive(cardTier) - alive);
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            if (spawn(world, base, card.type(), mode, target, world.getTime() + tier.lifetime(cardTier), cartridgePos)) {
                spawned++;
            }
        }
        // A full card waits for its next wave like normal, one that found nowhere to spawn tries again soon
        if (spawned > 0 || count <= 0) {
            cartridge.setNextWave(world.getTime() + tier.cooldown(cardTier));
        }
    }

    private boolean spawn(ServerWorld world, TowerBaseBlockEntity base, EntityType<?> type, Mode mode,
                          @Nullable LivingEntity target, long fadesAt, BlockPos source) {
        if (!(type.create(world) instanceof MobEntity mob)) {
            return false;
        }
        Vec3d pos = switch (mode) {
            case RANDOM -> findTopSpot(world, base, mob, base.getPos().toCenterPos(), 0, base.getRange());
            case NEAR_TOWER -> findTopSpot(world, base, mob, base.getPos().toCenterPos(), 0, Math.min(NEAR_TOWER_RADIUS, base.getRange()));
            case TARGETING -> target == null ? null
                    : findTopSpot(world, base, mob, target.getPos(), TARGET_MIN_DISTANCE, TARGET_MAX_DISTANCE);
        };
        if (pos == null) {
            mob.discard();
            return false;
        }
        mob.refreshPositionAndAngles(pos.x, pos.y, pos.z, world.getRandom().nextFloat() * 360F, 0F);
        mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
        // Jockeys come with riders, they're projected too
        mob.streamSelfAndPassengers().forEach(entity -> HologramMobs.makeFading(entity, fadesAt, source));
        TowerEffects.drawBeam(world, TowerEffects.beamStart(base), TowerEffects.beamTarget(mob), ParticleTypes.END_ROD);
        // The mob is only there once the effect is done
        HologramEffects.appear(world, pos, mob, () -> world.spawnEntityAndPassengers(mob));
        return true;
    }

    // Where the tower's holograms are looked for: the range plus a margin, and straight down into the void
    // so ones falling off a floating island are still found before the void kills them
    private static Box searchBox(ServerWorld world, TowerBaseBlockEntity base) {
        Box box = base.getRangeBox().expand(COUNT_MARGIN);
        return box.withMinY(Math.min(box.minY, world.getBottomY() - VOID_DEPTH));
    }

    // A hologram that walked (or got knocked, or fell) out of range switches off and is projected again somewhere
    // in range. It's gone in between: saved, removed, and loaded back at the new spot once the effect is done.
    private static void bringBack(ServerWorld world, TowerBaseBlockEntity base, MobEntity hologram) {
        Vec3d pos = findTopSpot(world, base, hologram, base.getPos().toCenterPos(), 0, base.getRange());
        // Random columns can all miss when there's little ground in range (a floating platform over the void)
        if (pos == null) {
            pos = findSpotNearTower(world, base, hologram);
        }
        if (pos == null) {
            return;
        }
        Vec3d spot = pos;
        hologram.stopRiding();
        hologram.removeAllPassengers();
        NbtCompound nbt = new NbtCompound();
        if (!hologram.saveSelfNbt(nbt)) {
            return;
        }
        HologramEffects.disappear(world, hologram);
        hologram.discard();
        TowerEffects.drawBeam(world, TowerEffects.beamStart(base), spot.add(0, hologram.getHeight() / 2, 0), ParticleTypes.END_ROD);
        HologramEffects.appear(world, spot, hologram, () -> {
            Entity copy = EntityType.loadEntityWithPassengers(nbt, world, entity -> {
                entity.refreshPositionAndAngles(spot.x, spot.y, spot.z, entity.getYaw(), entity.getPitch());
                entity.setVelocity(Vec3d.ZERO);
                // The saved fall distance would kill it on landing after a fall into the void
                entity.fallDistance = 0;
                return entity;
            });
            if (copy != null) {
                world.spawnEntityAndPassengers(copy);
            }
        });
    }

    @Nullable
    private LivingEntity pickTarget(ServerWorld world, TowerBaseBlockEntity base) {
        TowerTargetFilter filter = base.getTargetFilter(id);
        List<LivingEntity> targets = base.getEntitiesInRange(world, LivingEntity.class, entity -> !entity.isSpectator()
                && !(entity instanceof PlayerEntity player && player.isCreative()) && !HologramMobs.isHologram(entity)
                && filter.test(entity, base));
        return targets.isEmpty() ? null : targets.get(world.getRandom().nextInt(targets.size()));
    }

    // The top block of a random column minDistance-maxDistance from the center (and in range), null if a few tries find none
    @Nullable
    private static Vec3d findTopSpot(ServerWorld world, TowerBaseBlockEntity base, MobEntity mob, Vec3d center, int minDistance, int maxDistance) {
        for (int i = 0; i < 16; i++) {
            double angle = world.getRandom().nextDouble() * Math.PI * 2;
            // Even over the area of the ring
            double min2 = (double) minDistance * minDistance;
            double max2 = (double) maxDistance * maxDistance;
            double distance = Math.sqrt(min2 + world.getRandom().nextDouble() * (max2 - min2));
            int x = MathHelper.floor(center.x + Math.cos(angle) * distance);
            int z = MathHelper.floor(center.z + Math.sin(angle) * distance);
            if (FLYING.contains(mob.getType())) {
                // 8-24 blocks over whatever is there (water and treetops too)
                int lift = FLYING_MIN_HEIGHT + world.getRandom().nextInt(FLYING_MAX_HEIGHT - FLYING_MIN_HEIGHT + 1);
                BlockPos air = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) + lift, z);
                Vec3d pos = Vec3d.ofBottomCenter(air);
                if (base.isInRange(pos) && world.getFluidState(air).isEmpty()
                        && world.isSpaceEmpty(mob, mob.getType().getDimensions().getBoxAt(pos))) {
                    return pos;
                }
                continue;
            }
            // Leaves don't count, so it's the ground under trees (water and lava do, and those fail the ground check)
            BlockPos feet = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (canStand(world, base, mob, feet)) {
                return Vec3d.ofBottomCenter(feet);
            }
        }
        return null;
    }

    // Fallback when the random tries miss: the standable column closest to the tower, ring by ring outward.
    // Flying mobs go up as usual over the first column in range.
    @Nullable
    private static Vec3d findSpotNearTower(ServerWorld world, TowerBaseBlockEntity base, MobEntity mob) {
        BlockPos center = base.getPos();
        boolean flying = FLYING.contains(mob.getType());
        for (int r = 0; r <= base.getRange(); r++) {
            for (int dx = -r; dx <= r; dx++) {
                // Only the ring's edge: every dz on its sides, just the two ends in between
                int step = Math.abs(dx) == r ? 1 : Math.max(1, 2 * r);
                for (int dz = -r; dz <= r; dz += step) {
                    int x = center.getX() + dx;
                    int z = center.getZ() + dz;
                    if (flying) {
                        int ground = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                        if (ground <= world.getBottomY()) {
                            continue;
                        }
                        BlockPos air = new BlockPos(x, ground + FLYING_MIN_HEIGHT, z);
                        Vec3d pos = Vec3d.ofBottomCenter(air);
                        if (base.isInRange(pos) && world.getFluidState(air).isEmpty()
                                && world.isSpaceEmpty(mob, mob.getType().getDimensions().getBoxAt(pos))) {
                            return pos;
                        }
                        continue;
                    }
                    BlockPos feet = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                    if (canStand(world, base, mob, feet)) {
                        return Vec3d.ofBottomCenter(feet);
                    }
                }
            }
        }
        return null;
    }

    // Solid ground under it, no water or lava, room for the mob, and in the tower's range
    private static boolean canStand(ServerWorld world, TowerBaseBlockEntity base, MobEntity mob, BlockPos feet) {
        BlockPos ground = feet.down();
        Vec3d pos = Vec3d.ofBottomCenter(feet);
        return world.getBlockState(ground).isSideSolidFullSquare(world, ground, Direction.UP)
                && world.getFluidState(feet).isEmpty()
                && base.isInRange(pos)
                && world.isSpaceEmpty(mob, mob.getType().getDimensions().getBoxAt(pos));
    }

    // Each card has its own cooldown, the bar shows the one that's ready soonest (empty once one is ready)
    @Override
    public float getCooldownLeft(TowerBaseBlockEntity base, long time) {
        World world = base.getWorld();
        if (world == null) {
            return 0;
        }
        float soonest = -1;
        for (Map.Entry<BlockPos, TowerModuleBlock> module : base.getActiveModules().entrySet()) {
            if (!(module.getValue() instanceof CartridgeModuleBlock)
                    || !(world.getBlockEntity(module.getKey()) instanceof CartridgeModuleBlockEntity cartridge)) {
                continue;
            }
            DataCard card = DataCardItem.getCard(cartridge.getCard());
            HologramTier cardTier = card == null ? null : card.tier();
            if (cardTier == null || !card.isComplete() || (cardTier == HologramTier.BOSS && !tier.allowsBosses())) {
                continue;
            }
            float left = MathHelper.clamp((float) (cartridge.getNextWave() - time) / Math.max(1, tier.cooldown(cardTier)), 0, 1);
            soonest = soonest < 0 ? left : Math.min(soonest, left);
        }
        return Math.max(0, soonest);
    }

    // How often the cartridges are checked, each card has its own cooldown. Targeting checks more often
    // so a held wave reacts to a new target right away.
    @Override
    public int getInterval(TowerBaseBlockEntity base) {
        return tier.effectiveMode(base.getProjectorMode()) == Mode.TARGETING ? 5 : 20;
    }

    @Override
    public void addStats(int range, List<Text> lines) {
        ProjectorModuleBlock.addTierStats(tier, lines);
    }

    // The target list is only used in targeting mode
    @Override
    public boolean usesTargets() {
        return tier.hasMode(Mode.TARGETING);
    }

    @Override
    public TowerTargetFilter getDefaultTargets() {
        return DEFAULT_TARGETS;
    }
}
