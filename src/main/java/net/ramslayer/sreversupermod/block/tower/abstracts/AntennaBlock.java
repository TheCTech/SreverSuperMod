package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;


public abstract class AntennaBlock extends TowerModuleBlock {
    private final int minHeight;
    private final int rangeBonus;

    public AntennaBlock(Settings settings, ModuleDefinition definition, double[][] shape, int minHeight, int rangeBonus) {
        super(settings, definition, shape);
        this.minHeight = minHeight;
        this.rangeBonus = rangeBonus;
    }

    public int getMinHeight() {
        return minHeight;
    }

    public int getRangeBonus() {
        return rangeBonus;
    }

    @Override
    public int getMaxPerTower() {
        return 4;
    }

    // Antennas below their min height wouldn't do anything, so they can't be placed there
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos base = findBase(ctx.getWorld(), ctx.getBlockPos());
        if (base != null && ctx.getBlockPos().getY() - base.getY() < minHeight) {
            PlayerEntity player = ctx.getPlayer();
            if (player != null && !ctx.getWorld().isClient) {
                player.sendMessage(Text.translatable("message.sreversupermod.tower.antenna_min_height", getName(), minHeight), true);
            }
            return null;
        }
        return super.getPlacementState(ctx);
    }
}
