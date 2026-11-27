package net.ramslayer.sreversupermod.block.tower.gui;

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
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import net.ramslayer.sreversupermod.power.TowerAccess;
import net.ramslayer.sreversupermod.screen.ModScreenHandlers;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Slotless menu of the tower base, used to pick which of the available tower powers are active
public class TowerBaseScreenHandler extends ScreenHandler {
    private final BlockPos pos;
    private final ScreenHandlerContext context;
    // Range and height, kept in sync by the server
    private final PropertyDelegate properties;
    // Copies of the tower's state at the time the menu was opened
    private final List<Identifier> availablePowers;
    private final Set<Identifier> selectedPowers;
    private final Map<Identifier, TowerTargetFilter> targetFilters;
    private final Set<Identifier> unlockedSettings;
    private final Set<Identifier> activeModules;

    // Client
    public TowerBaseScreenHandler(int syncId, PlayerInventory inventory, Data data) {
        this(syncId, data, ScreenHandlerContext.EMPTY, new ArrayPropertyDelegate(2));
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

    public TowerTargetFilter getTargetFilter(Identifier power) {
        TowerPower towerPower = TowerPowers.get(power);
        TowerTargetFilter defaults = towerPower != null ? towerPower.getDefaultTargets() : TowerTargetFilter.EMPTY;
        if (!TowerSettings.isTargetingUnlocked(this::isSettingUnlocked)) {
            return defaults;
        }
        TowerTargetFilter filter = targetFilters.getOrDefault(power, defaults);
        return filter.onlyAllowed(this::isSettingUnlocked);
    }

    public void setTargetFilterLocally(Identifier power, TowerTargetFilter filter) {
        targetFilters.put(power, filter);
    }

    public void applyTargetFilter(Identifier power, TowerTargetFilter filter) {
        TowerPower towerPower = TowerPowers.get(power);
        if (!availablePowers.contains(power) || towerPower == null || !towerPower.usesTargets() || !filter.isValid()
                || filter.namesAny(towerPower.getAlwaysExcluded())) {
            return;
        }
        context.run((world, blockPos) -> {
            if (world.getBlockEntity(blockPos) instanceof TowerBaseBlockEntity base && TowerSettings.isTargetingUnlocked(base::isSettingUnlocked)
                    && filter.isAllowed(base::isSettingUnlocked)) {
                base.setTargetFilter(power, filter);
                setTargetFilterLocally(power, filter);
            }
        });
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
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

    @Override
    public boolean canUse(PlayerEntity player) {
        return TowerAccess.canUse(player) && canUse(context, player, ModBlocks.TOWER_BASE);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }


    public record Data(BlockPos pos, List<Identifier> available, List<Identifier> selected, Map<Identifier, TowerTargetFilter> targetFilters,
                       List<Identifier> unlockedSettings, List<Identifier> activeModules) {
        public static final PacketCodec<RegistryByteBuf, Data> PACKET_CODEC = PacketCodec.tuple(
                BlockPos.PACKET_CODEC, Data::pos,
                Identifier.PACKET_CODEC.collect(PacketCodecs.toList()), Data::available,
                Identifier.PACKET_CODEC.collect(PacketCodecs.toList()), Data::selected,
                PacketCodecs.map(HashMap::new, Identifier.PACKET_CODEC, TowerTargetFilter.PACKET_CODEC), Data::targetFilters,
                Identifier.PACKET_CODEC.collect(PacketCodecs.toList()), Data::unlockedSettings,
                Identifier.PACKET_CODEC.collect(PacketCodecs.toList()), Data::activeModules,
                Data::new);
    }
}
