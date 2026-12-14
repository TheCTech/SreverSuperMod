package net.ramslayer.sreversupermod.block.tower.antenas;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.ramslayer.sreversupermod.block.ModBlockEntities;


// Holds no data, it is only there so the client can render the spinning dish
public class TopAntennaBlockEntity extends BlockEntity {
    public TopAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ANTENNA_TOP, pos, state);
    }
}
