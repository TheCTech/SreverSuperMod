package net.ramslayer.sreversupermod.block.tower;

import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.power.TowerAccess;

import java.util.*;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.UserCache;
import com.mojang.authlib.GameProfile;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.block.tower.abstracts.AntennaBlock;
import net.ramslayer.sreversupermod.block.tower.antenas.TopAntennaBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.CartridgeModuleBlock;
import net.ramslayer.sreversupermod.block.tower.modules.CartridgeModuleBlockEntity;
import net.ramslayer.sreversupermod.block.tower.modules.ProjectorModuleBlock;
import net.ramslayer.sreversupermod.item.datacard.DataCard;
import net.ramslayer.sreversupermod.item.datacard.DataCardItem;
import net.ramslayer.sreversupermod.item.datacard.HologramTier;
import java.util.Comparator;
import net.ramslayer.sreversupermod.block.tower.gui.TowerBaseScreenHandler;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerAttackers;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.function.Predicate;


public class TowerBaseBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<TowerBaseScreenHandler.Data>, TowerTargetFilter.Context {
    private static final int TICK_INTERVAL = 20;
    private static final int BASE_RANGE = 0;
    private static final double RANGE_VERTICAL_CAP = 32;
    private static final int RESCAN_INTERVAL = 200;

    private int tickCounter;

    // Scan results, not saved, the tower is scanned again after loading
    private boolean needsScan = true;
    private int height;
    private int range = BASE_RANGE;
    // A Top Antenna sits on the topmost segment
    private boolean hasTopAntenna;
    // Syncs range and height to the open menu
    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> range;
                case 1 -> height;
                case 2 -> showRange ? 1 : 0;
                case 3 -> Math.max(0, getMaxHealth() - damage);
                case 5 -> rangeOffset;
                default -> getMaxHealth();
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int size() {
            return PROPERTY_COUNT;
        }
    };
    private final Map<BlockPos, TowerModuleBlock> activeModules = new HashMap<>();
    private final Set<Identifier> availablePowers = new HashSet<>();
    private final Set<Identifier> unlockedSettings = new HashSet<>();
    // Modules that are switched off because another module on the tower is incompatible with them
    private final Set<BlockPos> conflictingModules = new HashSet<>();
    // When each power's cooldown ends, not saved (powers are ready after loading)
    private final Map<Identifier, Long> powerReadyAt = new HashMap<>();
    // When a ready power that found nothing to do looks again
    private final Map<Identifier, Long> powerRetryAt = new HashMap<>();
    private static final int POWER_RETRY_INTERVAL = 5;

    // Saved
    private final Set<Identifier> selectedPowers = new LinkedHashSet<>();
    private final Map<Identifier, TowerTargetFilter> targetFilters = new HashMap<>();
    // Powers with kill credit switched off, it is on by default once a module unlocks it
    private final Set<Identifier> killCreditOff = new HashSet<>();
    // Where the Projector Module puts its holograms (a tier without the mode uses Random)
    private ProjectorModuleBlock.Mode projectorMode = ProjectorModuleBlock.Mode.RANDOM;
    // Range outline particles, toggled in the menu
    private boolean showRange = true;
    // How far the Top Antenna moves the range up, kept while the antenna is missing but only used with it
    private int rangeOffset;
    // Highest offset, the menu doesn't say there is one
    public static final int MAX_RANGE_OFFSET = 1024;

    // Breaking: hits from a diamond pickaxe or better add damage, it never heals automatically
    private static final int BASE_HEALTH = 5;
    private static final int SEGMENTS_PER_EXTRA_HIT = 2;
    private static final int COLLAPSE_EXPLOSION_TICKS = 60;
    private static final int COLLAPSE_EXPLOSION_INTERVAL = 6;
    private static final int COLLAPSE_LAYER_INTERVAL = 3;
    private static final int COLLAPSE_MAX_BLOCKS = 1024;
    private static final RegistryKey<LootTable> COLLAPSE_LOOT = RegistryKey.of(RegistryKeys.LOOT_TABLE, SreverSuperMod.id("tower/collapse"));
    // Saved
    private int damage;
    private int collapseTicks = -1;
    // Health bar for players who recently hit the tower, not saved
    private static final int BOSS_BAR_SHOW_TICKS = 1200; // 60s, a single hit can take over 30s with a weak pickaxe
    private static final double BOSS_BAR_MAX_DISTANCE = 16;
    private ServerBossBar bossBar;
    private final Map<UUID, Long> recentAttackers = new HashMap<>();
    // Not saved. Players who hit the tower, for the attacker target entry (TowerAttackers), kept a minute after the last hit
    private final Map<UUID, Integer> targetAttackers = new HashMap<>();
    @Nullable private UUID owner;
    // Saved. On while the owner isn't a Conspiracy Theorist anymore: no powers, no chunk loading, angry particles,
    // and the ex-owner can break it like anyone else. Only checked while the owner is online
    private boolean dormant;
    // Not saved, collected again when the collapse resumes after loading
    private List<List<BlockPos>> collapseLayers;

    public TowerBaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TOWER_BASE, pos, state);
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        markDirty();
        // The client needs the owner to predict the fast dismantle breaking
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }

    @Nullable public UUID getOwner() {
        return owner;
    }

    public boolean isPlayerMade() {
        return owner != null;
    }

    public static void tick(World world, BlockPos pos, BlockState state, TowerBaseBlockEntity base) {
        if (base.needsScan || world.getTime() % RESCAN_INTERVAL == 0) {
            base.scan(world);
        }
        if (world.getTime() % 5 == 0) {
            base.updateBossBar((ServerWorld) world);
        }
        if (base.collapseTicks >= 0) {
            base.collapseTick((ServerWorld) world);
            return;
        }
        if (base.isSmoking() && world.getTime() % 4 == 0) {
            base.spawnSmoke((ServerWorld) world, base.getSmokeLevel());
        }
        if (!base.dormant) {
            base.applyPowers((ServerWorld) world);
        }
        if (++base.tickCounter < TICK_INTERVAL) {
            return;
        }
        base.tickCounter = 0;
        base.towerTick(world);
    }


    // A power fires once its cooldown is over, if it finds nothing to do it stays ready and tries again every few ticks,
    // so it fires as soon as a target shows up, and its cooldown only starts after it did something
    private void applyPowers(ServerWorld world) {
        long now = world.getTime();
        for (Identifier id : selectedPowers) {
            TowerPower power = TowerPowers.get(id);
            if (power == null || !availablePowers.contains(id)) {
                continue;
            }
            if (now < powerReadyAt.getOrDefault(id, 0L) || now < powerRetryAt.getOrDefault(id, 0L)) {
                continue;
            }
            if (power.apply(world, this)) {
                powerReadyAt.put(id, now + power.getInterval(this));
            } else {
                powerRetryAt.put(id, now + POWER_RETRY_INTERVAL);
            }
        }
    }

    private void towerTick(World world) {
        updateDormant((ServerWorld) world);
        if (dormant) {
            spawnDormantParticles((ServerWorld) world);
        }
        for (BlockPos modulePos : conflictingModules) {
            ((ServerWorld) world).spawnParticles(ParticleTypes.ANGRY_VILLAGER,
                    modulePos.getX() + 0.5, modulePos.getY() + 0.8, modulePos.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0);
        }
        if (showRange && !dormant) {
            showRange((ServerWorld) world);
        }
    }

    private static final DustParticleEffect PLAYER_RANGE_PARTICLE = new DustParticleEffect(new Vector3f(0.2f, 0.8f, 1f), 2f);
    private static final DustParticleEffect ROGUE_RANGE_PARTICLE = new DustParticleEffect(new Vector3f(0.8f, 0.2f, 0.2f), 2f);

    private static final double RANGE_PARTICLE_MIN_SPACING = 2;
    private static final int RANGE_RING_MAX_POINTS = 512;
    private static final int RANGE_MERIDIANS = 8;
    private static final double RANGE_VIEW_DISTANCE = 256;

    private void showRange(ServerWorld world) {
        if (range <= 0) {
            return;
        }
        // Only players near enough to see it, so idle loaded towers don't build or send any particles
        List<ServerPlayerEntity> viewers = world.getPlayers(player -> isNearTower(player.getPos(), RANGE_VIEW_DISTANCE)
                || isNearColumn(player.getPos(), getRangeBottom().y, getRangeTop().y, RANGE_VIEW_DISTANCE));
        if (viewers.isEmpty()) {
            return;
        }
        Vec3d bottom = getRangeBottom();
        Vec3d top = getRangeTop();
        double columnHeight = top.y - bottom.y;
        List<Vec3d> points = new ArrayList<>();
        double spacing = Math.max(RANGE_PARTICLE_MIN_SPACING, 2 * Math.PI * range / RANGE_RING_MAX_POINTS);

        int ringPoints = Math.max(8, (int) Math.ceil(2 * Math.PI * range / spacing));
        for (int i = 0; i < ringPoints; i++) {
            double angle = 2 * Math.PI * i / ringPoints;
            double x = Math.cos(angle) * range;
            double z = Math.sin(angle) * range;
            points.add(bottom.add(x, 0, z));
            if (columnHeight > 0) {
                points.add(top.add(x, 0, z));
            }
        }

        int arcPoints = Math.max(4, (int) Math.ceil(Math.PI / 2 * range / spacing));
        int linePoints = (int) Math.floor(columnHeight / spacing);
        for (int m = 0; m < RANGE_MERIDIANS; m++) {
            double angle = 2 * Math.PI * m / RANGE_MERIDIANS;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            for (int i = 1; i <= arcPoints; i++) {
                double polar = Math.PI / 2 * i / arcPoints;
                double horizontal = Math.cos(polar) * range;
                double vertical = Math.sin(polar) * getVerticalRange();
                points.add(top.add(cos * horizontal, vertical, sin * horizontal));
                points.add(bottom.add(cos * horizontal, -vertical, sin * horizontal));
            }
            for (int i = 1; i <= linePoints; i++) {
                points.add(bottom.add(cos * range, i * spacing, sin * range));
            }
        }

        DustParticleEffect RANGE_PARTICLE = isPlayerMade() ? PLAYER_RANGE_PARTICLE : ROGUE_RANGE_PARTICLE;

        for (ServerPlayerEntity player : viewers) {
            for (Vec3d point : points) {
                world.spawnParticles(player, RANGE_PARTICLE, true, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
        }
    }

    public boolean isDormant() {
        return dormant;
    }

    // The owner's origin can only be checked while they're online, an offline owner keeps the last state
    private void updateDormant(ServerWorld world) {
        if (owner == null) {
            return;
        }
        ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(owner);
        if (player == null) {
            return;
        }
        boolean shouldSleep = !TowerAccess.hasPower(player);
        if (shouldSleep == dormant) {
            return;
        }
        dormant = shouldSleep;
        markDirty();
        TowerChunkLoader.setDormant(world, pos, dormant);
        world.playSound(null, pos, dormant ? SoundEvents.BLOCK_BEACON_DEACTIVATE : SoundEvents.BLOCK_BEACON_ACTIVATE,
                SoundCategory.BLOCKS, 2f, dormant ? 0.6f : 1f);
    }

    // Angry villager clouds up and down the tower, one more every 4 segments
    private void spawnDormantParticles(ServerWorld world) {
        int amount = 1 + height / 4;
        for (int i = 0; i < amount; i++) {
            double y = pos.getY() + 0.5 + world.random.nextInt(height + 1);
            world.spawnParticles(ParticleTypes.ANGRY_VILLAGER, pos.getX() + 0.5, y, pos.getZ() + 0.5, 1, 0.5, 0.3, 0.5, 0);
        }
        world.spawnParticles(ParticleTypes.ANGRY_VILLAGER, pos.getX() + 0.5, pos.getY() + height + 1.3, pos.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0);
    }

    public void requestScan() {
        needsScan = true;
    }

    // Scans right away instead of on the next tick, so the menu shows the current powers
    public void scanNow() {
        if (world != null) {
            scan(world);
        }
    }

    private void scan(World world) {
        needsScan = false;
        Map<BlockPos, TowerModuleBlock> found = new LinkedHashMap<>();
        Map<TowerModuleBlock, Integer> counts = new HashMap<>();
        height = 0;
        BlockPos.Mutable current = pos.mutableCopy();
        while (height < TowerSegmentBlock.MAX_SEGMENTS
                && world.getBlockState(current.move(Direction.UP)).getBlock() instanceof TowerSegmentBlock) {
            height++;
            for (Direction direction : Direction.Type.HORIZONTAL) {
                BlockPos side = current.offset(direction);
                BlockState sideState = world.getBlockState(side);
                if (sideState.getBlock() instanceof TowerModuleBlock module && module.isMainPart(sideState)
                        && counts.merge(module, 1, Integer::sum) <= module.getMaxPerTower()) {
                    found.put(side, module);
                }
            }
        }

        // The loop stops on the first block above the top segment (or on the top segment at the height limit)
        hasTopAntenna = height > 0 && world.getBlockState(pos.up(height + 1)).getBlock() instanceof TopAntennaBlock;

        Set<Identifier> foundIds = new HashSet<>();
        for (TowerModuleBlock module : found.values()) {
            foundIds.add(module.getId());
        }

        activeModules.clear();
        availablePowers.clear();
        unlockedSettings.clear();
        range = BASE_RANGE;
        conflictingModules.clear();
        for (Map.Entry<BlockPos, TowerModuleBlock> entry : found.entrySet()) {
            TowerModuleBlock module = entry.getValue();
            if (conflictsWithOther(module, found.values())) {
                conflictingModules.add(entry.getKey());
            }
            if (!isActive(module, entry.getKey(), foundIds, found.values())) {
                continue;
            }
            activeModules.put(entry.getKey(), module);
            availablePowers.addAll(module.getDefinition().unlocks());
            unlockedSettings.addAll(module.getDefinition().unlocksSettings());
            if (module instanceof AntennaBlock antenna) {
                range += antenna.getRangeBonus();
            }
        }
        if (world instanceof ServerWorld serverWorld) {
            TowerAdvancements.onScan(serverWorld, owner, height, range, hasTopAntenna);
        }

        // Without a targeting module the edited lists are dropped, so a new module starts from the defaults
        if (!TowerSettings.isTargetingUnlocked(unlockedSettings::contains) && !targetFilters.isEmpty()) {
            targetFilters.clear();
            markDirty();
        }
        // Without the kill credit module the switches go back to on for the next one
        if (!unlockedSettings.contains(TowerSettings.KILL_CREDIT) && !killCreditOff.isEmpty()) {
            killCreditOff.clear();
            markDirty();
        }
        // Entries whose module is gone (names, tags, mobs, !) are dropped, unless they're the power's defaults
        if (targetFilters.entrySet().stream().anyMatch(entry -> !entry.getValue().isAllowed(unlockedSettings::contains, TowerPowers.defaultTargets(entry.getKey())))) {
            targetFilters.replaceAll((power, filter) -> filter.onlyAllowed(unlockedSettings::contains, TowerPowers.defaultTargets(power)));
            markDirty();
        }
    }


    private static boolean conflictsWithOther(TowerModuleBlock module, Collection<TowerModuleBlock> found) {
        for (TowerModuleBlock other : found) {
            if (other != module && (module.getDefinition().incompatible().contains(other.getId())
                    || other.getDefinition().incompatible().contains(module.getId()))) {
                return true;
            }
        }
        return false;
    }

    private boolean isActive(TowerModuleBlock module, BlockPos modulePos, Set<Identifier> foundIds, Collection<TowerModuleBlock> found) {
        ModuleDefinition definition = module.getDefinition();
        if (!foundIds.containsAll(definition.requires())) {
            return false;
        }
        if (conflictsWithOther(module, found)) {
            return false;
        }
        return !(module instanceof AntennaBlock antenna) || modulePos.getY() - pos.getY() >= antenna.getMinHeight();
    }

    public int getMaxHealth() {
        int health = BASE_HEALTH + height / SEGMENTS_PER_EXTRA_HIT;
        return isPlayerMade() ? health * 2 : health;
    }

    public int getDamage() {
        return damage;
    }

    // 0 = fine, 1 = half health left, 2 = a quarter left, every level doubles the smoke
    public int getSmokeLevel() {
        int max = getMaxHealth();
        if (damage * 4 >= max * 3) {
            return 2;
        }
        return damage * 2 >= max ? 1 : 0;
    }

    public boolean isSmoking() {
        return getSmokeLevel() > 0;
    }

    public boolean isCollapsing() {
        return collapseTicks >= 0;
    }

    public void damage(ServerWorld world, PlayerEntity player, BlockPos hitPos) {
        updateDormant(world);
        // A dormant tower's ex-owner can break it like anyone else
        if (player.getUuid().equals(owner) && !dormant) {
            return;
        }
        if (isCollapsing()) {
            return;
        }
        if (needsScan) {
            scan(world);
        }
        int oldSmokeLevel = getSmokeLevel();
        damage++;
        if (player instanceof ServerPlayerEntity serverPlayer) {
            trackAttacker(world, serverPlayer);
        }
        markDirty();
        Vec3d hit = hitPos.toCenterPos();
        world.playSound(null, hitPos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 0.6f, 0.5f + world.random.nextFloat() * 0.3f);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, hit.x, hit.y, hit.z, 15, 0.4, 0.4, 0.4, 0.3);
        player.sendMessage(Text.translatable("message.sreversupermod.tower.damage", damage, getMaxHealth()), true);
        if (getSmokeLevel() > oldSmokeLevel) {
            world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1f, 0.6f);
        }
        if (damage >= getMaxHealth()) {
            startCollapse(world);
        }
    }

    private ServerBossBar getBossBar() {
        if (bossBar == null) {
            bossBar = new ServerBossBar(Text.translatable("bossbar.sreversupermod.tower"), BossBar.Color.GREEN, BossBar.Style.NOTCHED_10);
        }
        return bossBar;
    }

    // Shows the health bar to a player attacking the tower, from their first punch on
    public void trackAttacker(ServerWorld world, ServerPlayerEntity player) {
        updateDormant(world);
        if ((player.getUuid().equals(owner) && !dormant) || isCollapsing()) {
            return;
        }
        TowerAttackers.record(targetAttackers, player, world.getServer());
        boolean added = recentAttackers.put(player.getUuid(), world.getTime()) == null;
        getBossBar().addPlayer(player);
        if (added) {
            updateBossBar(world);
        }
    }

    @Override
    public boolean isTowerOwner(Entity entity) {
        return owner != null && entity.getUuid().equals(owner);
    }

    // Hit the tower, or its owner, in the last minute
    @Override
    public boolean isTowerAttacker(Entity entity) {
        if (world == null || world.getServer() == null) {
            return false;
        }
        return TowerAttackers.isRecent(targetAttackers, entity, world.getServer())
                || (owner != null && TowerAttackers.hasHit(owner, entity, world.getServer()));
    }

    // Distance to the tower's column, so standing next to the top of a tall tower counts too
    private boolean isNearTower(Vec3d point, double distance) {
        Vec3d bottom = pos.toCenterPos();
        return isNearColumn(point, bottom.y, bottom.y + height, distance);
    }

    private boolean isNearColumn(Vec3d point, double bottomY, double topY, double distance) {
        Vec3d center = pos.toCenterPos();
        Vec3d closest = new Vec3d(center.x, MathHelper.clamp(point.y, bottomY, topY), center.z);
        return point.isInRange(closest, distance);
    }

    private void updateBossBar(ServerWorld world) {
        if (bossBar == null) {
            return;
        }
        long now = world.getTime();
        recentAttackers.entrySet().removeIf(entry -> {
            ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(entry.getKey());
            boolean keep = player != null && player.getWorld() == world && now - entry.getValue() <= BOSS_BAR_SHOW_TICKS
                    && isNearTower(player.getPos(), BOSS_BAR_MAX_DISTANCE);
            if (!keep && player != null) {
                bossBar.removePlayer(player);
            }
            return !keep;
        });
        float health = 1f - Math.min(1f, (float) damage / getMaxHealth());
        bossBar.setPercent(health);
        bossBar.setColor(switch (getSmokeLevel()) {
            case 0 -> BossBar.Color.GREEN;
            case 1 -> BossBar.Color.YELLOW;
            default -> BossBar.Color.RED;
        });
    }

    @Override
    public void markRemoved() {
        super.markRemoved();
        if (bossBar != null) {
            bossBar.clearPlayers();
        }
    }

    // Whether there was anything to repair
    public boolean repair(ServerWorld world, int amount) {
        if (damage <= 0 || isCollapsing()) return false;
        damage = Math.max(0, damage - amount);
        markDirty();

        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 6, 0.3, height / 2.0, 0.3, 0);
        world.playSound(null, pos, SoundEvents.ENTITY_VILLAGER_WORK_WEAPONSMITH, SoundCategory.BLOCKS, 0.6f, 0.5f + world.random.nextFloat() * 0.3f);
        return true;
    }

    // Finishes the tower off right away, for C4 later
    public void startCollapse(ServerWorld world) {
        if (isCollapsing()) {
            return;
        }
        collapseTicks = 0;
        collapseLayers = null;
        markDirty();
        world.playSound(null, pos, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 3f, 0.5f);
    }

    private void spawnSmoke(ServerWorld world, int level) {
        int amount = 1 << (level - 1);
        for (int i = 0; i < amount; i++) {
            double y = pos.getY() + 0.5 + world.random.nextInt(height + 1);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, y, pos.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.01);
        }
        if (world.random.nextInt(3) < amount) {
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + height + 1.2, pos.getZ() + 0.5, 1, 0.1, 0, 0.1, 0.02);
        }
    }

    private void collapseTick(ServerWorld world) {
        collapseTicks++;
        if (collapseTicks <= COLLAPSE_EXPLOSION_TICKS) {
            spawnSmoke(world, 2);
            if (collapseTicks % COLLAPSE_EXPLOSION_INTERVAL == 0) {
                double x = pos.getX() + 0.5 + (world.random.nextDouble() - 0.5) * 2;
                double y = pos.getY() + 0.5 + world.random.nextInt(height + 1);
                double z = pos.getZ() + 0.5 + (world.random.nextDouble() - 0.5) * 2;
                world.spawnParticles(ParticleTypes.EXPLOSION, x, y, z, 1, 0, 0, 0, 0);
                world.spawnParticles(ParticleTypes.LAVA, x, y, z, 4, 0.3, 0.3, 0.3, 0);
                world.playSound(null, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.BLOCKS,
                        1.5f, 0.8f + world.random.nextFloat() * 0.4f);
            }
            return;
        }
        if ((collapseTicks - COLLAPSE_EXPLOSION_TICKS) % COLLAPSE_LAYER_INTERVAL != 0) {
            return;
        }
        if (collapseLayers == null) {
            collapseLayers = collectCollapseLayers(world);
        }
        if (!collapseLayers.isEmpty()) {
            for (BlockPos blockPos : collapseLayers.remove(0)) {
                if (world.getBlockState(blockPos).getBlock() instanceof TowerBlock) {
                    dropCollapseLoot(world, blockPos);
                    world.breakBlock(blockPos, false);
                }
            }
            return;
        }
        // The base goes last, it runs the collapse
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.BLOCKS, 3f, 0.7f);
        dropCollapseLoot(world, pos);
        Block.dropStack(world, pos, new ItemStack(ModItems.POWER_CORE));
        world.breakBlock(pos, false);
    }

    // Every tower block connected to this base except the base itself, top layer first
    private List<List<BlockPos>> collectCollapseLayers(World world) {
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(pos);
        queue.add(pos);
        TreeMap<Integer, List<BlockPos>> layers = new TreeMap<>(Comparator.reverseOrder());
        while (!queue.isEmpty() && visited.size() < COLLAPSE_MAX_BLOCKS) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.offset(direction);
                if (visited.contains(next)) {
                    continue;
                }
                Block block = world.getBlockState(next).getBlock();
                // Stops at other towers' bases so touching towers don't fall together
                if (block instanceof TowerBlock && !(block instanceof TowerBaseBlock)) {
                    visited.add(next);
                    queue.add(next);
                    layers.computeIfAbsent(next.getY(), y -> new ArrayList<>()).add(next);
                }
            }
        }
        return new ArrayList<>(layers.values());
    }

    private void dropCollapseLoot(ServerWorld world, BlockPos blockPos) {
        LootTable table = world.getServer().getReloadableRegistries().getLootTable(COLLAPSE_LOOT);
        LootContextParameterSet params = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, blockPos.toCenterPos())
                .build(LootContextTypes.CHEST);
        for (ItemStack stack : table.generateLoot(params)) {
            Block.dropStack(world, blockPos, stack);
        }
    }

    public int getHeight() {
        return height;
    }

    public int getRange() {
        return range;
    }

    public boolean isInRange(Vec3d point) {
        if (range <= 0) {
            return false;
        }
        Vec3d bottom = getRangeBottom();
        Vec3d top = getRangeTop();
        double dx = point.x - bottom.x;
        double dz = point.z - bottom.z;
        double dy = point.y - MathHelper.clamp(point.y, bottom.y, top.y);
        double vertical = getVerticalRange();
        return (dx * dx + dz * dz) / ((double) range * range) + (dy * dy) / (vertical * vertical) <= 1;
    }

    public double getVerticalRange() {
        return Math.min(range, RANGE_VERTICAL_CAP);
    }

    public Box getRangeBox() {
        Vec3d bottom = getRangeBottom();
        Vec3d top = getRangeTop();
        return new Box(bottom, top).expand(range + 0.5, getVerticalRange() + 0.5, range + 0.5);
    }

    public boolean hasTopAntenna() {
        return hasTopAntenna;
    }

    // Center of the bottom of the range's column, moved up by the Top Antenna's offset
    public Vec3d getRangeBottom() {
        return pos.toCenterPos().add(0, hasTopAntenna ? rangeOffset : 0, 0);
    }

    // Center of the top of the range's column, the Top Antenna raises it
    public Vec3d getRangeTop() {
        return getRangeBottom().add(0, height + (hasTopAntenna ? TopAntennaBlock.RANGE_UP_BONUS : 0), 0);
    }

    public int getRangeOffset() {
        return rangeOffset;
    }

    // Never below 0, the range only moves up
    public void setRangeOffset(int value) {
        int offset = MathHelper.clamp(value, 0, MAX_RANGE_OFFSET);
        if (offset != rangeOffset) {
            rangeOffset = offset;
            markDirty();
        }
    }

    public <T extends Entity> List<T> getEntitiesInRange(World world, Class<T> type, Predicate<? super T> predicate) {
        return world.getEntitiesByClass(type, getRangeBox(), entity -> isInRange(entity.getPos()) && predicate.test(entity));
    }

    public Map<BlockPos, TowerModuleBlock> getActiveModules() {
        return Collections.unmodifiableMap(activeModules);
    }

    public Set<Identifier> getAvailablePowers() {
        return Collections.unmodifiableSet(availablePowers);
    }

    public Set<Identifier> getSelectedPowers() {
        return Collections.unmodifiableSet(selectedPowers);
    }

    public void setPowerSelected(Identifier power, boolean selected) {
        if (selected ? selectedPowers.add(power) : selectedPowers.remove(power)) {
            markDirty();
        }
    }

    public boolean isRangeShown() {
        return showRange;
    }

    public void setRangeShown(boolean shown) {
        if (showRange != shown) {
            showRange = shown;
            markDirty();
        }
    }

    public boolean isSettingUnlocked(Identifier setting) {
        return unlockedSettings.contains(setting);
    }

    // The filter the power should use, its default one until the player edits it with targeting unlocked
    public TowerTargetFilter getTargetFilter(Identifier power) {
        TowerTargetFilter defaults = TowerPowers.defaultTargets(power);
        TowerTargetFilter filter = targetFilters.get(power);
        if (filter == null || !TowerSettings.isTargetingUnlocked(this::isSettingUnlocked)) {
            return defaults;
        }
        return filter.onlyAllowed(this::isSettingUnlocked, defaults);
    }

    public void setTargetFilter(Identifier power, TowerTargetFilter filter) {
        targetFilters.put(power, filter);
        markDirty();
        TowerAdvancements.onFilterSet(world, this, power, filter);
    }

    public boolean isKillCreditOn(Identifier power) {
        TowerPower towerPower = TowerPowers.get(power);
        return towerPower != null && towerPower.usesKillCredit() && isSettingUnlocked(TowerSettings.KILL_CREDIT) && !killCreditOff.contains(power);
    }

    public void setKillCreditOn(Identifier power, boolean on) {
        if (on ? killCreditOff.remove(power) : killCreditOff.add(power)) {
            markDirty();
        }
    }

    // Who gets the power's kills, null if kill credit is off or the tower has no owner (TowerKillCredit skips offline owners)
    @Nullable public UUID getKillCredit(Identifier power) {
        return isKillCreditOn(power) ? owner : null;
    }

    @Override
    public Text getDisplayName() {
        String ownerName = getOwnerName();
        if (ownerName == null) {
            return Text.translatable("container.sreversupermod.tower_base.rogue");
        }
        return Text.translatable("container.sreversupermod.tower_base", ownerName);
    }

    // Online player first, then the server's name cache for offline owners
    @Nullable private String getOwnerName() {
        if (owner == null || world == null || world.getServer() == null) {
            return null;
        }
        MinecraftServer server = world.getServer();
        ServerPlayerEntity online = server.getPlayerManager().getPlayer(owner);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        UserCache cache = server.getUserCache();
        if (cache != null) {
            Optional<GameProfile> profile = cache.getByUuid(owner);
            if (profile.isPresent()) {
                return profile.get().getName();
            }
        }
        return null;
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
        TowerBaseScreenHandler.Data data = getScreenData();
        List<Identifier> powers = List.copyOf(data.available());
        // The tower's properties, then the cooldown bar of each power in the menu's list, then of each cartridge
        PropertyDelegate menuProperties = new PropertyDelegate() {
            @Override
            public int get(int index) {
                if (index < properties.size()) {
                    return properties.get(index);
                }
                index -= properties.size();
                return index < powers.size() ? getCooldownBar(powers.get(index)) : getCartridgeBar(index - powers.size());
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int size() {
                return properties.size() + powers.size() + data.cartridges().size();
            }
        };
        return new TowerBaseScreenHandler(syncId, data, ScreenHandlerContext.create(world, pos), menuProperties);
    }

    public static final int PROPERTY_COUNT = 6;
    public static final int COOLDOWN_BAR_SCALE = 1000;

    // Cooldown left out of COOLDOWN_BAR_SCALE (synced as a short), empty while the power is off, -1 for powers without a bar
    private int getCooldownBar(Identifier power) {
        TowerPower towerPower = TowerPowers.get(power);
        if (towerPower == null || world == null) {
            return -1;
        }
        long now = world.getTime();
        float left = towerPower.getCooldownLeft(this, now);
        if (Float.isNaN(left)) {
            int interval = towerPower.getInterval(this);
            if (interval < TowerPower.MIN_BAR_INTERVAL) {
                return -1;
            }
            // Empty while ready and waiting for a target
            left = Math.max(0, (float) (powerReadyAt.getOrDefault(power, 0L) - now) / interval);
        }
        if (left < 0) {
            return -1;
        }
        if (dormant || !selectedPowers.contains(power) || !availablePowers.contains(power)) {
            return 0;
        }
        return Math.round(MathHelper.clamp(left, 0, 1) * COOLDOWN_BAR_SCALE);
    }

    @Override
    public TowerBaseScreenHandler.Data getScreenOpeningData(ServerPlayerEntity player) {
        return getScreenData();
    }

    public ProjectorModuleBlock.Mode getProjectorMode() {
        return projectorMode;
    }

    // Switches to the next mode the tower's projector has, false if it has none
    public boolean cycleProjectorMode() {
        ProjectorModuleBlock projector = getProjector();
        if (projector == null) {
            return false;
        }
        projectorMode = projector.getTier().nextMode(projectorMode);
        markDirty();
        return true;
    }

    @Nullable
    private ProjectorModuleBlock getProjector() {
        for (TowerModuleBlock module : activeModules.values()) {
            if (module instanceof ProjectorModuleBlock projector) {
                return projector;
            }
        }
        return null;
    }

    // The cartridges for the projector page of the menu, bottom to top: "" empty, the mob id,
    // "?id" for an unfinished card, "!id" for a boss card this projector can't use
    // The tower's cartridges bottom to top, the order the projector menu lists them in
    private List<CartridgeModuleBlockEntity> getSortedCartridges() {
        List<CartridgeModuleBlockEntity> cartridges = new ArrayList<>();
        if (world == null) {
            return cartridges;
        }
        activeModules.entrySet().stream()
                .filter(entry -> entry.getValue() instanceof CartridgeModuleBlock)
                .map(Map.Entry::getKey)
                .sorted(Comparator.comparingInt(BlockPos::getY).thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ))
                .forEach(modulePos -> {
                    if (world.getBlockEntity(modulePos) instanceof CartridgeModuleBlockEntity cartridge) {
                        cartridges.add(cartridge);
                    }
                });
        return cartridges;
    }

    // Wave cooldown left of the cartridge at this place in the menu's list, out of COOLDOWN_BAR_SCALE,
    // -1 if it can't project (empty, unfinished, boss card on a projector without bosses, no projector)
    private int getCartridgeBar(int index) {
        ProjectorModuleBlock projector = getProjector();
        List<CartridgeModuleBlockEntity> cartridges = getSortedCartridges();
        if (projector == null || world == null || index >= cartridges.size()) {
            return -1;
        }
        CartridgeModuleBlockEntity cartridge = cartridges.get(index);
        DataCard card = DataCardItem.getCard(cartridge.getCard());
        if (cartridge.getCard().isEmpty() || card == null || !card.isComplete() || card.tier() == null
                || (card.tier() == HologramTier.BOSS && !projector.getTier().allowsBosses())) {
            return -1;
        }
        int cooldown = Math.max(1, projector.getTier().cooldown(card.tier()));
        float left = MathHelper.clamp((float) (cartridge.getNextWave() - world.getTime()) / cooldown, 0, 1);
        return Math.round(left * COOLDOWN_BAR_SCALE);
    }

    public List<String> getCartridgeList() {
        if (world == null) {
            return List.of();
        }
        ProjectorModuleBlock projector = getProjector();
        List<String> list = new ArrayList<>();
        getSortedCartridges().forEach(cartridge -> {
                    DataCard card = DataCardItem.getCard(cartridge.getCard());
                    if (cartridge.getCard().isEmpty() || card == null) {
                        list.add("");
                    } else if (!card.isComplete()) {
                        list.add("?" + card.mob());
                    } else if (card.tier() == HologramTier.BOSS && (projector == null || !projector.getTier().allowsBosses())) {
                        list.add("!" + card.mob());
                    } else {
                        list.add(card.mob().toString());
                    }
                });
        return list;
    }

    // The Top Antenna isn't a side module, it is added to the list so the menu can show the offset buttons
    private List<Identifier> getActiveModuleIds() {
        List<Identifier> ids = new ArrayList<>(activeModules.values().stream().map(TowerModuleBlock::getId).distinct().toList());
        if (hasTopAntenna) {
            ids.add(Registries.BLOCK.getId(ModBlocks.ANTENNA_TOP));
        }
        return ids;
    }

    private TowerBaseScreenHandler.Data getScreenData() {
        List<Identifier> available = new ArrayList<>(availablePowers);
        available.sort(Identifier::compareTo);
        return new TowerBaseScreenHandler.Data(pos, available, List.copyOf(selectedPowers), Map.copyOf(targetFilters),
                List.copyOf(unlockedSettings), getActiveModuleIds(),
                List.copyOf(killCreditOff), projectorMode.ordinal(), getCartridgeList());
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        NbtList powers = new NbtList();
        for (Identifier power : selectedPowers) {
            powers.add(NbtString.of(power.toString()));
        }
        nbt.put("selected_powers", powers);
        NbtCompound filters = new NbtCompound();
        targetFilters.forEach((power, filter) -> filters.put(power.toString(), filter.toNbt()));
        nbt.put("target_filters", filters);
        NbtList noCredit = new NbtList();
        for (Identifier power : killCreditOff) {
            noCredit.add(NbtString.of(power.toString()));
        }
        nbt.put("kill_credit_off", noCredit);
        nbt.putString("projector_mode", projectorMode.asString());
        nbt.putBoolean("show_range", showRange);
        nbt.putInt("range_offset", rangeOffset);
        nbt.putInt("damage", damage);
        nbt.putInt("collapse_ticks", collapseTicks);
        if (owner != null) nbt.putUuid("owner", owner);
        nbt.putBoolean("dormant", dormant);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        selectedPowers.clear();
        NbtList powers = nbt.getList("selected_powers", NbtElement.STRING_TYPE);
        for (int i = 0; i < powers.size(); i++) {
            Identifier power = Identifier.tryParse(powers.getString(i));
            if (power != null) {
                selectedPowers.add(power);
            }
        }
        killCreditOff.clear();
        NbtList noCredit = nbt.getList("kill_credit_off", NbtElement.STRING_TYPE);
        for (int i = 0; i < noCredit.size(); i++) {
            Identifier power = Identifier.tryParse(noCredit.getString(i));
            if (power != null) {
                killCreditOff.add(power);
            }
        }
        projectorMode = ProjectorModuleBlock.Mode.RANDOM;
        for (ProjectorModuleBlock.Mode mode : ProjectorModuleBlock.Mode.values()) {
            if (mode.asString().equals(nbt.getString("projector_mode"))) {
                projectorMode = mode;
            }
        }
        showRange = !nbt.contains("show_range") || nbt.getBoolean("show_range");
        rangeOffset = MathHelper.clamp(nbt.getInt("range_offset"), 0, MAX_RANGE_OFFSET);
        damage = nbt.getInt("damage");
        collapseTicks = nbt.contains("collapse_ticks") ? nbt.getInt("collapse_ticks") : -1;
        owner = nbt.containsUuid("owner") ? nbt.getUuid("owner") : null;
        dormant = nbt.getBoolean("dormant");
        targetFilters.clear();
        NbtCompound filters = nbt.getCompound("target_filters");
        for (String key : filters.getKeys()) {
            Identifier power = Identifier.tryParse(key);
            if (power != null) {
                targetFilters.put(power, TowerTargetFilter.fromNbt(filters.getCompound(key)));
            }
        }
    }
}