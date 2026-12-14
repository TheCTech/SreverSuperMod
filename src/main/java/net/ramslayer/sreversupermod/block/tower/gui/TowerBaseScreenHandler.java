package net.ramslayer.sreversupermod.block.tower.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.modules.ProjectorModuleBlock;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.power.TowerAccess;
import net.ramslayer.sreversupermod.screen.ModScreenHandlers;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Slotless menu of the tower base, used to pick which of the available tower powers are active
public class TowerBaseScreenHandler extends ScreenHandler {
    // onButtonClick id of the range outline toggle, power toggles use their index
    public static final int TOGGLE_RANGE_BUTTON = -1;
    // Kill credit switches use -2 - the power's index
    private static final int KILL_CREDIT_BUTTONS = -2;
    // The projector mode button, far below the kill credit ones
    public static final int PROJECTOR_MODE_BUTTON = -1000;
    // Top Antenna range offset, sent as button id RANGE_OFFSET_BUTTONS - the typed value (the tower clamps it)
    private static final int RANGE_OFFSET_BUTTONS = -2000;
    public static final int MAX_SENT_RANGE_OFFSET = 999_999;

    private final BlockPos pos;
    private final ScreenHandlerContext context;
    // Range, height and whether the range outline is shown, kept in sync by the server
    private final PropertyDelegate properties;
    // Copies of the tower's state at the time the menu was opened
    private final List<Identifier> availablePowers;
    private final Set<Identifier> selectedPowers;
    private final Map<Identifier, TowerTargetFilter> targetFilters;
    private final Set<Identifier> unlockedSettings;
    private final Set<Identifier> activeModules;
    private final Set<Identifier> killCreditOff;
    private ProjectorModuleBlock.Mode projectorMode;
    private final List<String> cartridges;

    // Client
    public TowerBaseScreenHandler(int syncId, PlayerInventory inventory, Data data) {
        this(syncId, data, ScreenHandlerContext.EMPTY, new ArrayPropertyDelegate(TowerBaseBlockEntity.PROPERTY_COUNT + data.available().size() + data.cartridges().size()));
    }

    // Server
    public TowerBaseScreenHandler(int syncId, Data data, ScreenHandlerContext context, PropertyDelegate properties) {
        super(ModScreenHandlers.TOWER_BASE, syncId);
        this.pos = data.pos();
        this.context = context;
        this.properties = properties;
        this.availablePowers = List.copyOf(data.available());
        this.selectedPowers = new LinkedHashSet<>(data.selected());
        this.targetFilters = new HashMap<>(data.targetFilters());
        this.unlockedSettings = Set.copyOf(data.unlockedSettings());
        this.activeModules = Set.copyOf(data.activeModules());
        this.killCreditOff = new HashSet<>(data.killCreditOff());
        ProjectorModuleBlock.Mode[] modes = ProjectorModuleBlock.Mode.values();
        this.projectorMode = modes[Math.floorMod(data.projectorMode(), modes.length)];
        this.cartridges = List.copyOf(data.cartridges());
        addProperties(properties);
    }

    public BlockPos getPos() {
        return pos;
    }

    public int getRange() {
        return properties.get(0);
    }

    public int getHeight() {
        return properties.get(1);
    }

    public int getHealth() {
        return properties.get(3);
    }

    public int getMaxHealth() {
        return properties.get(4);
    }

    public int getRangeOffset() {
        return properties.get(5);
    }

    public static int rangeOffsetButton(int offset) {
        return RANGE_OFFSET_BUTTONS - Math.clamp(offset, 0, MAX_SENT_RANGE_OFFSET);
    }

    public boolean isRangeShown() {
        return properties.get(2) != 0;
    }

    // Cooldown left of the power at this index of the list, 0 to 1, or -1 for powers without a cooldown bar
    public float getCooldownLeft(int powerIndex) {
        int value = properties.get(TowerBaseBlockEntity.PROPERTY_COUNT + powerIndex);
        return value < 0 ? -1 : (float) value / TowerBaseBlockEntity.COOLDOWN_BAR_SCALE;
    }

    // Wave cooldown left of the cartridge at this place in the list, 0 to 1, or -1 if it can't project
    public float getCartridgeCooldownLeft(int cartridgeIndex) {
        int index = TowerBaseBlockEntity.PROPERTY_COUNT + availablePowers.size() + cartridgeIndex;
        if (cartridgeIndex >= cartridges.size()) {
            return -1;
        }
        int value = properties.get(index);
        return value < 0 ? -1 : (float) value / TowerBaseBlockEntity.COOLDOWN_BAR_SCALE;
    }

    public List<Identifier> getAvailablePowers() {
        return availablePowers;
    }

    public Set<Identifier> getSelectedPowers() {
        return Collections.unmodifiableSet(selectedPowers);
    }

    public boolean isSelected(Identifier power) {
        return selectedPowers.contains(power);
    }

    public void setSelectedLocally(Identifier power, boolean selected) {
        if (selected) {
            selectedPowers.add(power);
        } else {
            selectedPowers.remove(power);
        }
    }

    public boolean isSettingUnlocked(Identifier setting) {
        return unlockedSettings.contains(setting);
    }

    public boolean hasModule(Identifier module) {
        return activeModules.contains(module);
    }

    public boolean isKillCreditOn(Identifier power) {
        TowerPower towerPower = TowerPowers.get(power);
        return towerPower != null && towerPower.usesKillCredit() && isSettingUnlocked(TowerSettings.KILL_CREDIT) && !killCreditOff.contains(power);
    }

    public ProjectorModuleBlock.Mode getProjectorMode() {
        return projectorMode;
    }

    public void setProjectorModeLocally(ProjectorModuleBlock.Mode mode) {
        projectorMode = mode;
    }

    // See TowerBaseBlockEntity.getCartridgeList
    public List<String> getCartridges() {
        return cartridges;
    }

    public static int killCreditButton(int powerIndex) {
        return KILL_CREDIT_BUTTONS - powerIndex;
    }

    public TowerTargetFilter getTargetFilter(Identifier power) {
        TowerTargetFilter defaults = TowerPowers.defaultTargets(power);
        TowerTargetFilter filter = targetFilters.get(power);
        if (filter == null || !TowerSettings.isTargetingUnlocked(this::isSettingUnlocked)) {
            return defaults;
        }
        return filter.onlyAllowed(this::isSettingUnlocked, defaults);
    }

    public void setTargetFilterLocally(Identifier power, TowerTargetFilter filter) {
        targetFilters.put(power, filter);
    }

    // key is the power's id, or power/<list> for one of its color lists
    public void applyTargetFilter(Identifier key, TowerTargetFilter filter) {
        Identifier power = TowerPowers.owner(key);
        TowerPower towerPower = TowerPowers.get(power);
        if (!TowerPowers.isListKey(key) || !availablePowers.contains(power) || towerPower == null || !towerPower.usesTargets() || !filter.isValid()
                || filter.namesAny(towerPower.getAlwaysExcluded())) {
            return;
        }
        context.run((world, blockPos) -> {
            if (world.getBlockEntity(blockPos) instanceof TowerBaseBlockEntity base && TowerSettings.isTargetingUnlocked(base::isSettingUnlocked)
                    && filter.isAllowed(base::isSettingUnlocked, TowerPowers.defaultTargets(key))) {
                base.setTargetFilter(key, filter);
                setTargetFilterLocally(key, filter);
            }
        });
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id == TOGGLE_RANGE_BUTTON) {
            context.run((world, blockPos) -> {
                if (world.getBlockEntity(blockPos) instanceof TowerBaseBlockEntity base) {
                    base.setRangeShown(!base.isRangeShown());
                }
            });
            return true;
        }
        if (id == PROJECTOR_MODE_BUTTON) {
            context.run((world, blockPos) -> {
                if (world.getBlockEntity(blockPos) instanceof TowerBaseBlockEntity base && base.cycleProjectorMode()) {
                    setProjectorModeLocally(base.getProjectorMode());
                }
            });
            return true;
        }
        if (id <= RANGE_OFFSET_BUTTONS && id >= RANGE_OFFSET_BUTTONS - MAX_SENT_RANGE_OFFSET) {
            int offset = RANGE_OFFSET_BUTTONS - id;
            context.run((world, blockPos) -> {
                if (world.getBlockEntity(blockPos) instanceof TowerBaseBlockEntity base && base.hasTopAntenna()) {
                    base.setRangeOffset(offset);
                }
            });
            return true;
        }
        if (id <= KILL_CREDIT_BUTTONS) {
            return toggleKillCredit(KILL_CREDIT_BUTTONS - id);
        }
        if (id < 0 || id >= availablePowers.size()) {
            return false;
        }
        Identifier power = availablePowers.get(id);
        boolean selected = !isSelected(power);
        context.run((world, blockPos) -> {
            if (world.getBlockEntity(blockPos) instanceof TowerBaseBlockEntity base
                    && (!selected || base.getAvailablePowers().contains(power))) {
                base.setPowerSelected(power, selected);
                setSelectedLocally(power, selected);
            }
        });
        return true;
    }

    private boolean toggleKillCredit(int index) {
        if (index >= availablePowers.size()) {
            return false;
        }
        Identifier power = availablePowers.get(index);
        TowerPower towerPower = TowerPowers.get(power);
        if (towerPower == null || !towerPower.usesKillCredit()) {
            return false;
        }
        boolean on = !isKillCreditOn(power);
        context.run((world, blockPos) -> {
            if (world.getBlockEntity(blockPos) instanceof TowerBaseBlockEntity base && base.isSettingUnlocked(TowerSettings.KILL_CREDIT)) {
                base.setKillCreditOn(power, on);
                setKillCreditLocally(power, on);
            }
        });
        return true;
    }

    public void setKillCreditLocally(Identifier power, boolean on) {
        if (on) {
            killCreditOff.remove(power);
        } else {
            killCreditOff.add(power);
        }
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return TowerAccess.canUse(player) && canUse(context, player, ModBlocks.TOWER_BASE)
                && context.get((world, pos) -> TowerBlock.canEdit(world, pos, player), true);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }


    public record Data(BlockPos pos, List<Identifier> available, List<Identifier> selected, Map<Identifier, TowerTargetFilter> targetFilters,
                       List<Identifier> unlockedSettings, List<Identifier> activeModules, List<Identifier> killCreditOff,
                       int projectorMode, List<String> cartridges) {
        private static final PacketCodec<ByteBuf, List<String>> STRINGS = PacketCodecs.STRING.collect(PacketCodecs.<ByteBuf, String>toList());
        private static final PacketCodec<ByteBuf, List<Identifier>> IDS = Identifier.PACKET_CODEC.collect(PacketCodecs.<ByteBuf, Identifier>toList());
        private static final PacketCodec<RegistryByteBuf, Map<Identifier, TowerTargetFilter>> FILTERS =
                PacketCodecs.map(HashMap::new, Identifier.PACKET_CODEC, TowerTargetFilter.PACKET_CODEC);
        // Written by hand, PacketCodec.tuple only goes up to 6 fields
        public static final PacketCodec<RegistryByteBuf, Data> PACKET_CODEC = PacketCodec.of((data, buf) -> {
            BlockPos.PACKET_CODEC.encode(buf, data.pos());
            IDS.encode(buf, data.available());
            IDS.encode(buf, data.selected());
            FILTERS.encode(buf, data.targetFilters());
            IDS.encode(buf, data.unlockedSettings());
            IDS.encode(buf, data.activeModules());
            IDS.encode(buf, data.killCreditOff());
            PacketCodecs.VAR_INT.encode(buf, data.projectorMode());
            STRINGS.encode(buf, data.cartridges());
        }, buf -> new Data(BlockPos.PACKET_CODEC.decode(buf), IDS.decode(buf), IDS.decode(buf), FILTERS.decode(buf),
                IDS.decode(buf), IDS.decode(buf), IDS.decode(buf), PacketCodecs.VAR_INT.decode(buf), STRINGS.decode(buf)));
    }
}
