package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.item.datacard.DataCardItem;
import org.jetbrains.annotations.Nullable;

// The Data Card in a Cartridge Module
public class CartridgeModuleBlockEntity extends BlockEntity {
    private ItemStack card = ItemStack.EMPTY;
    // Game time of this card's next wave
    private long nextWave;

    public CartridgeModuleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARTRIDGE_MODULE, pos, state);
    }

    public ItemStack getCard() {
        return card;
    }

    public void setCard(ItemStack card) {
        this.card = card;
        this.nextWave = 0;
        markDirty();
    }

    public long getNextWave() {
        return nextWave;
    }

    public void setNextWave(long nextWave) {
        this.nextWave = nextWave;
        markDirty();
    }

    @Nullable
    public EntityType<?> getRecordedMob() {
        return card.isEmpty() ? null : DataCardItem.getRecordedMob(card);
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        if (!card.isEmpty()) {
            nbt.put("card", card.encode(registryLookup));
        }
        nbt.putLong("next_wave", nextWave);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        card = ItemStack.fromNbtOrEmpty(registryLookup, nbt.getCompound("card"));
        nextWave = nbt.getLong("next_wave");
    }
}
