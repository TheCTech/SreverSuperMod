package net.ramslayer.sreversupermod.block.redstone;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.block.ModBlockEntities;

public class BlockPlacerBlockEntity extends DispenserBlockEntity {
    public BlockPlacerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BLOCK_PLACER, pos, state);
    }

    @Override
    protected Text getContainerName() {
        return Text.translatable("container.sreversupermod.block_placer");
    }
}
