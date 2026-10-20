package net.ramslayer.sreversupermod.block.tower;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.block.tower.abstracts.AntennaBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerModuleBlock;
import net.ramslayer.sreversupermod.block.tower.gui.TowerBaseScreenHandler;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;


public class TowerBaseBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<TowerBaseScreenHandler.Data> {
    private static final int TICK_INTERVAL = 20;
    private static final int BASE_RANGE = 0;
    private static final double RANGE_VERTICAL_CAP = 16;
    private static final int RESCAN_INTERVAL = 200;

    private int tickCounter;

    // Scan results, not saved, the tower is scanned again after loading
    private boolean needsScan = true;
    private int height;
    private int range = BASE_RANGE;
    // Syncs range and height to the open menu
    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return index == 0 ? range : height;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int size() {
            return 2;
        }
    };
    private final Map<BlockPos, TowerModuleBlock> activeModules = new HashMap<>();
    private final Set<Identifier> availablePowers = new HashSet<>();
    private final Set<Identifier> unlockedSettings = new HashSet<>();

    // Saved
    private final Set<Identifier> selectedPowers = new LinkedHashSet<>();
    private final Map<Identifier, TowerTargetFilter> targetFilters = new HashMap<>();

    public TowerBaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TOWER_BASE, pos, state);
    }

    public static void tick(World world, BlockPos pos, BlockState state, TowerBaseBlockEntity base) {
        if (base.needsScan || world.getTime() % RESCAN_INTERVAL == 0) {
            base.scan(world);
        }
        base.applyPowers((ServerWorld) world);
        if (++base.tickCounter < TICK_INTERVAL) {
            return;
        }
        base.tickCounter = 0;
        base.towerTick(world);
    }


    private void applyPowers(ServerWorld world) {
        for (Identifier id : selectedPowers) {
            TowerPower power = TowerPowers.get(id);
            if (power != null && availablePowers.contains(id) && world.getTime() % power.getInterval() == 0) {
                power.apply(world, this);
            }
        }
    }

    private void towerTick(World world) {
        if (DEBUG_SHOW_RANGE) {
            showRange((ServerWorld) world);
        }
    }


    // TODO: Remove, or not?
    private static final boolean DEBUG_SHOW_RANGE = true;
    private static final DustParticleEffect RANGE_PARTICLE = new DustParticleEffect(new Vector3f(0.2f, 0.8f, 1f), 2f);

    private static final double RANGE_PARTICLE_MIN_SPACING = 2;
    private static final int RANGE_RING_MAX_POINTS = 512;
    private static final int RANGE_MERIDIANS = 8;

    private void showRange(ServerWorld world) {
        List<ServerPlayerEntity> viewers = world.getPlayers();
        if (range <= 0 || viewers.isEmpty()) {
            return;
        }
        Vec3d bottom = pos.toCenterPos();
        Vec3d top = bottom.add(0, height, 0);
        List<Vec3d> points = new ArrayList<>();
        double spacing = Math.max(RANGE_PARTICLE_MIN_SPACING, 2 * Math.PI * range / RANGE_RING_MAX_POINTS);

        int ringPoints = Math.max(8, (int) Math.ceil(2 * Math.PI * range / spacing));
        for (int i = 0; i < ringPoints; i++) {
            double angle = 2 * Math.PI * i / ringPoints;
            double x = Math.cos(angle) * range;
            double z = Math.sin(angle) * range;
            points.add(bottom.add(x, 0, z));
            if (height > 0) {
                points.add(top.add(x, 0, z));
            }
        }

        int arcPoints = Math.max(4, (int) Math.ceil(Math.PI / 2 * range / spacing));
        int linePoints = (int) Math.floor(height / spacing);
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

        for (ServerPlayerEntity player : viewers) {
            for (Vec3d point : points) {
                world.spawnParticles(player, RANGE_PARTICLE, true, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
        }
    }

    // TODO: Remove
    public void sendDebugInfo(PlayerEntity player) {
        List<String> modules = new ArrayList<>();
        activeModules.forEach((modulePos, module) -> modules.add(module.getId().getPath() + " " + modulePos.toShortString()));
        Text info = Text.literal("[Tower " + pos.toShortString() + "] height " + height + ", range " + range
                + ", modules " + modules + ", available " + availablePowers + ", selected " + selectedPowers);
        player.sendMessage(info, false);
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

        Set<Identifier> foundIds = new HashSet<>();
        for (TowerModuleBlock module : found.values()) {
            foundIds.add(module.getId());
        }

        activeModules.clear();
        availablePowers.clear();
        unlockedSettings.clear();
        range = BASE_RANGE;
        for (Map.Entry<BlockPos, TowerModuleBlock> entry : found.entrySet()) {
            TowerModuleBlock module = entry.getValue();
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

        // Without a targeting module the edited lists are dropped, so a new module starts from the defaults
        if (!TowerSettings.isTargetingUnlocked(unlockedSettings::contains) && !targetFilters.isEmpty()) {
            targetFilters.clear();
            markDirty();
        }
        // Entries whose module is gone (names, tags, mobs, !) are dropped
        if (targetFilters.values().stream().anyMatch(filter -> !filter.isAllowed(unlockedSettings::contains))) {
            targetFilters.replaceAll((power, filter) -> filter.onlyAllowed(unlockedSettings::contains));
            markDirty();
        }
    }


    private boolean isActive(TowerModuleBlock module, BlockPos modulePos, Set<Identifier> foundIds, Collection<TowerModuleBlock> found) {
        ModuleDefinition definition = module.getDefinition();
        if (!foundIds.containsAll(definition.requires())) {
            return false;
        }
        for (TowerModuleBlock other : found) {
            if (other != module && (definition.incompatible().contains(other.getId())
                    || other.getDefinition().incompatible().contains(module.getId()))) {
                return false;
            }
        }
        return !(module instanceof AntennaBlock antenna) || modulePos.getY() - pos.getY() >= antenna.getMinHeight();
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
        Vec3d bottom = pos.toCenterPos();
        Vec3d top = bottom.add(0, height, 0);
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
        return new Box(pos).stretch(0, height, 0).expand(range, getVerticalRange(), range);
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

    public boolean isSettingUnlocked(Identifier setting) {
        return unlockedSettings.contains(setting);
    }

    // The filter the power should use, its default one until the player edits it with targeting unlocked
    public TowerTargetFilter getTargetFilter(Identifier power) {
        TowerPower towerPower = TowerPowers.get(power);
        TowerTargetFilter defaults = towerPower != null ? towerPower.getDefaultTargets() : TowerTargetFilter.EMPTY;
        if (!TowerSettings.isTargetingUnlocked(this::isSettingUnlocked)) {
            return defaults;
        }
        TowerTargetFilter filter = targetFilters.getOrDefault(power, defaults);
        return filter.onlyAllowed(this::isSettingUnlocked);
    }

    public void setTargetFilter(Identifier power, TowerTargetFilter filter) {
        targetFilters.put(power, filter);
        markDirty();
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("container.sreversupermod.tower_base");
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
        return new TowerBaseScreenHandler(syncId, getScreenData(), ScreenHandlerContext.create(world, pos), properties);
    }

    @Override
    public TowerBaseScreenHandler.Data getScreenOpeningData(ServerPlayerEntity player) {
        return getScreenData();
    }

    private TowerBaseScreenHandler.Data getScreenData() {
        List<Identifier> available = new ArrayList<>(availablePowers);
        available.sort(Identifier::compareTo);
        return new TowerBaseScreenHandler.Data(pos, available, List.copyOf(selectedPowers), Map.copyOf(targetFilters),
                List.copyOf(unlockedSettings), activeModules.values().stream().map(TowerModuleBlock::getId).distinct().toList());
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